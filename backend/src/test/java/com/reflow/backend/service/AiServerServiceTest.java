package com.reflow.backend.service;

import com.reflow.backend.dto.ModelInfoResponse;
import com.reflow.backend.dto.PredictNextResponse;
import com.reflow.backend.dto.WasteHistoryResponse;
import com.reflow.backend.exception.AiServerException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.ConnectException;
import java.net.SocketTimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

// 실제 Python 서버 없이 AI 서버의 응답(정상·오류·연결 실패·시간 초과)을 흉내 내서 검증한다.
class AiServerServiceTest {

    private static final String BASE_URL = "http://ai-server.test";

    private MockRestServiceServer mockServer;
    private AiServerService aiServerService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        mockServer = MockRestServiceServer.bindTo(builder).build();
        aiServerService = new AiServerService(builder.build());
    }

    @Test
    void 정상_응답이면_예측값을_그대로_반환한다() {
        String json = """
                {"province":"부산광역시","district":"영도구","waste_type":"일반쓰레기",
                 "observed_through":"2026-10","forecast_month":"2026-11",
                 "model":"Linear Regression","predict_amount_ton":828.53,
                 "unit":"ton","data_version":"abc"}
                """;
        mockServer.expect(requestTo(BASE_URL + "/predict/next"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        PredictNextResponse response = aiServerService.getNextPrediction();

        assertThat(response.getPredictAmountTon()).isEqualTo(828.53);
        assertThat(response.getForecastMonth()).isEqualTo("2026-11");
        assertThat(response.getWasteType()).isEqualTo("일반쓰레기");
        mockServer.verify();
    }

    @Test
    void AI_서버가_500을_보내면_502로_바꾼다() {
        mockServer.expect(requestTo(BASE_URL + "/predict/next"))
                .andRespond(withServerError());

        assertStatus(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void 연결에_실패하면_503으로_바꾼다() {
        mockServer.expect(requestTo(BASE_URL + "/predict/next"))
                .andRespond(withException(new ConnectException("Connection refused")));

        assertStatus(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void 대기_시간이_초과되면_504로_바꾼다() {
        mockServer.expect(requestTo(BASE_URL + "/predict/next"))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));

        assertStatus(HttpStatus.GATEWAY_TIMEOUT);
    }

    @Test
    void 예측값이_없는_응답이면_502로_바꾼다() {
        mockServer.expect(requestTo(BASE_URL + "/predict/next"))
                .andRespond(withSuccess("{\"model\":\"Linear Regression\"}", MediaType.APPLICATION_JSON));

        assertStatus(HttpStatus.BAD_GATEWAY);
    }

    // ===== T3a: 실적 조회 =====

    @Test
    void 실적_정상_응답을_그대로_읽는다() {
        String json = """
                {"province":"부산광역시","district":"영도구","waste_type":"일반쓰레기",
                 "unit":"ton","data_version":"abc","observed_from":"2015-01",
                 "observed_through":"2026-10","count":2,
                 "records":[{"date":"2026-09","amount_ton":800.0},{"date":"2026-10","amount_ton":828.81}]}
                """;
        mockServer.expect(requestTo(BASE_URL + "/waste/history"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        WasteHistoryResponse response = aiServerService.getWasteHistory();

        assertThat(response.getCount()).isEqualTo(2);
        assertThat(response.getObservedFrom()).isEqualTo("2015-01");
        assertThat(response.getRecords()).hasSize(2);
        assertThat(response.getRecords().get(1).getAmountTon()).isEqualTo(828.81);
        mockServer.verify();
    }

    @Test
    void 실적_records가_없으면_502() {
        mockServer.expect(requestTo(BASE_URL + "/waste/history"))
                .andRespond(withSuccess("{\"data_version\":\"abc\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> aiServerService.getWasteHistory())
                .isInstanceOf(AiServerException.class)
                .extracting(e -> ((AiServerException) e).getStatus())
                .isEqualTo(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void 실적_AI_서버_500은_502() {
        mockServer.expect(requestTo(BASE_URL + "/waste/history"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> aiServerService.getWasteHistory())
                .isInstanceOf(AiServerException.class)
                .extracting(e -> ((AiServerException) e).getStatus())
                .isEqualTo(HttpStatus.BAD_GATEWAY);
    }

    // ===== T3a: 모델 정보 =====

    @Test
    void 모델정보_중첩_구조를_그대로_읽는다() {
        String json = """
                {"model":"Linear Regression","model_version":"0.1.0",
                 "training":{"start_month":"2016-01","end_month":"2026-10","sample_count":130},
                 "features":["pred_naive","pred_seasonal","pred_ma3"],
                 "evaluation":{"validation_period":{"start":"2025-01","end":"2025-12"},
                               "test_period":{"start":"2026-01","end":"2026-10"},
                               "comparison":[{"model":"Linear Regression","validation_mae":43.54,"test_mae":33.49}]},
                 "limitations":["a","b"]}
                """;
        mockServer.expect(requestTo(BASE_URL + "/model/info"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        ModelInfoResponse response = aiServerService.getModelInfo();

        assertThat(response.getTraining().getSampleCount()).isEqualTo(130);
        assertThat(response.getFeatures()).containsExactly("pred_naive", "pred_seasonal", "pred_ma3");
        assertThat(response.getEvaluation().getTestPeriod().getEnd()).isEqualTo("2026-10");
        assertThat(response.getEvaluation().getComparison().get(0).getTestMae()).isEqualTo(33.49);
        mockServer.verify();
    }

    @Test
    void 모델정보_연결_실패는_503() {
        mockServer.expect(requestTo(BASE_URL + "/model/info"))
                .andRespond(withException(new ConnectException("Connection refused")));

        assertThatThrownBy(() -> aiServerService.getModelInfo())
                .isInstanceOf(AiServerException.class)
                .extracting(e -> ((AiServerException) e).getStatus())
                .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    private void assertStatus(HttpStatus expected) {
        assertThatThrownBy(() -> aiServerService.getNextPrediction())
                .isInstanceOf(AiServerException.class)
                .extracting(e -> ((AiServerException) e).getStatus())
                .isEqualTo(expected);
    }
}
