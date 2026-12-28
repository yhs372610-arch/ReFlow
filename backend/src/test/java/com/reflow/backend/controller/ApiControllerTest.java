package com.reflow.backend.controller;

import com.reflow.backend.config.SecurityConfig;
import com.reflow.backend.dto.ModelInfoResponse;
import com.reflow.backend.dto.PredictNextResponse;
import com.reflow.backend.dto.WasteHistoryResponse;
import com.reflow.backend.exception.AiServerException;
import com.reflow.backend.service.AiServerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Controller + 보안 설정 + 예외 처리를 함께 검증한다. (DB·Python 서버 없이 실행)
@WebMvcTest(controllers = {HealthController.class, PredictController.class,
        WasteController.class, ModelInfoController.class})
@Import(SecurityConfig.class)
class ApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // 서비스는 가짜 객체로 바꿔서 Controller 동작만 확인한다.
    @MockitoBean
    private AiServerService aiServerService;

    @Test
    void health는_로그인_없이_200() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void 예측_응답은_기존_FastAPI_필드명을_유지한다() throws Exception {
        PredictNextResponse response = new PredictNextResponse();
        response.setProvince("부산광역시");
        response.setDistrict("영도구");
        response.setWasteType("일반쓰레기");
        response.setObservedThrough("2026-10");
        response.setForecastMonth("2026-11");
        response.setModel("Linear Regression");
        response.setPredictAmountTon(828.53);
        response.setUnit("ton");
        response.setDataVersion("abc");
        given(aiServerService.getNextPrediction()).willReturn(response);

        mockMvc.perform(get("/api/predict/next"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.predict_amount_ton").value(828.53))
                .andExpect(jsonPath("$.waste_type").value("일반쓰레기"))
                .andExpect(jsonPath("$.observed_through").value("2026-10"))
                .andExpect(jsonPath("$.forecast_month").value("2026-11"))
                .andExpect(jsonPath("$.data_version").value("abc"))
                // Java 필드명(camelCase)이 응답에 섞여 나오지 않아야 한다.
                .andExpect(jsonPath("$.predictAmountTon").doesNotExist());
    }

    @Test
    void 실적_응답은_기존_필드명을_유지한다() throws Exception {
        WasteHistoryResponse.WasteRecord record = new WasteHistoryResponse.WasteRecord();
        record.setDate("2026-10");
        record.setAmountTon(828.81);

        WasteHistoryResponse response = new WasteHistoryResponse();
        response.setWasteType("일반쓰레기");
        response.setDataVersion("abc");
        response.setObservedFrom("2015-01");
        response.setObservedThrough("2026-10");
        response.setCount(1);
        response.setRecords(List.of(record));
        given(aiServerService.getWasteHistory()).willReturn(response);

        mockMvc.perform(get("/api/waste/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.observed_from").value("2015-01"))
                .andExpect(jsonPath("$.observed_through").value("2026-10"))
                .andExpect(jsonPath("$.data_version").value("abc"))
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.records[0].date").value("2026-10"))
                .andExpect(jsonPath("$.records[0].amount_ton").value(828.81))
                .andExpect(jsonPath("$.records[0].amountTon").doesNotExist());
    }

    @Test
    void 모델정보_응답은_중첩_필드명을_유지한다() throws Exception {
        ModelInfoResponse.Training training = new ModelInfoResponse.Training();
        training.setStartMonth("2016-01");
        training.setSampleCount(130);

        ModelInfoResponse.Period testPeriod = new ModelInfoResponse.Period();
        testPeriod.setStart("2026-01");

        ModelInfoResponse.Comparison comparison = new ModelInfoResponse.Comparison();
        comparison.setValidationMae(43.54);
        comparison.setTestMae(33.49);

        ModelInfoResponse.Evaluation evaluation = new ModelInfoResponse.Evaluation();
        evaluation.setTestPeriod(testPeriod);
        evaluation.setComparison(List.of(comparison));

        ModelInfoResponse response = new ModelInfoResponse();
        response.setModel("Linear Regression");
        response.setModelVersion("0.1.0");
        response.setTraining(training);
        response.setEvaluation(evaluation);
        given(aiServerService.getModelInfo()).willReturn(response);

        mockMvc.perform(get("/api/model/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.model_version").value("0.1.0"))
                .andExpect(jsonPath("$.training.start_month").value("2016-01"))
                .andExpect(jsonPath("$.training.sample_count").value(130))
                .andExpect(jsonPath("$.evaluation.test_period.start").value("2026-01"))
                .andExpect(jsonPath("$.evaluation.comparison[0].validation_mae").value(43.54))
                .andExpect(jsonPath("$.evaluation.comparison[0].test_mae").value(33.49));
    }

    @Test
    void AI_서버_연결_실패는_503과_메시지() throws Exception {
        given(aiServerService.getNextPrediction()).willThrow(
                new AiServerException(HttpStatus.SERVICE_UNAVAILABLE, "AI 서버에 연결할 수 없습니다."));

        mockMvc.perform(get("/api/predict/next"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("AI 서버에 연결할 수 없습니다."));
    }

    @Test
    void 허용되지_않은_경로는_인증_없으면_401() throws Exception {
        mockMvc.perform(get("/api/other"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void CSRF_토큰_없는_POST는_403() throws Exception {
        // CSRF 보호가 꺼지지 않았는지 확인한다.
        mockMvc.perform(post("/api/health"))
                .andExpect(status().isForbidden());
    }
}
