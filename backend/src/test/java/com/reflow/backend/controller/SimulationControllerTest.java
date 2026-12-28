package com.reflow.backend.controller;

import com.reflow.backend.config.SecurityConfig;
import com.reflow.backend.service.SimulationService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 실제 화면처럼 GET으로 받은 토큰 쿠키를 헤더에 담아 보내는 흐름까지 확인한다.
@WebMvcTest(controllers = {HealthController.class, SimulationController.class})
@Import({SecurityConfig.class, SimulationService.class})
class SimulationControllerTest {

    private static final String URL = "/api/simulations/compare";

    private static final String BODY = """
            {"demand_ton": 100,
             "facility_a": {"remaining_capacity_ton": 80, "contract_remaining_ton": 100, "eligible": true},
             "facility_b": {"remaining_capacity_ton": 30, "contract_remaining_ton": 10, "eligible": true}}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void 토큰을_보내면_비교_결과를_돌려준다() throws Exception {
        Cookie token = getTokenCookie();

        mockMvc.perform(post(URL).cookie(token).header("X-XSRF-TOKEN", token.getValue())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demand_ton").value(100))
                .andExpect(jsonPath("$.baseline.total_allocated_ton").value(80))
                .andExpect(jsonPath("$.baseline.unallocated_ton").value(20))
                .andExpect(jsonPath("$.alternative.total_allocated_ton").value(90))
                .andExpect(jsonPath("$.alternative.allocations[1].facility").value("B"))
                .andExpect(jsonPath("$.alternative.allocations[1].allocated_ton").value(10))
                .andExpect(jsonPath("$.alternative.unallocated_reasons[1].code").value("CONTRACT_SHORTAGE"));
    }

    @Test
    void 토큰이_없거나_틀리면_403() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden())
                // sendError()를 쓰면 사유가 남고, 실제 서버에서는 /error를 거치며 401로 바뀐다.
                .andExpect(status().reason(nullValue()));

        mockMvc.perform(post(URL).cookie(getTokenCookie()).header("X-XSRF-TOKEN", "wrong")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void 잘못된_입력은_400과_메시지() throws Exception {
        checkBadRequest(BODY.replace("100,\n", "-1,\n"), "월간 소각 대상량 값은 0 이상이어야 합니다.");
        checkBadRequest("{}", "월간 소각 대상량 값을 입력해 주세요.");
        checkBadRequest("{\"demand_ton\": \"abc\"}", "요청 형식이 올바르지 않습니다.");
        checkBadRequest("", "요청 형식이 올바르지 않습니다.");
    }

    private void checkBadRequest(String body, String message) throws Exception {
        Cookie token = getTokenCookie();
        mockMvc.perform(post(URL).cookie(token).header("X-XSRF-TOKEN", token.getValue())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(message));
    }

    private Cookie getTokenCookie() throws Exception {
        return mockMvc.perform(get("/api/health")).andReturn().getResponse().getCookie("XSRF-TOKEN");
    }
}
