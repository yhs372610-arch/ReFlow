package com.reflow.backend.integration;

import com.reflow.backend.service.RegionService;
import com.reflow.backend.service.SimulationHistoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

// 실제 톰캣을 띄워 오류 상태 코드를 확인한다.
// MockMvc는 /error로 다시 넘기는 과정을 실행하지 않아 이 문제를 찾지 못한다. DB는 사용하지 않는다.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties =
        "spring.autoconfigure.exclude="
                + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
                + "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration")
class ErrorStatusTest {

    private static final String BODY = """
            {"demand_ton": 100,
             "facility_a": {"remaining_capacity_ton": 80, "contract_remaining_ton": 80, "eligible": true},
             "facility_b": {"remaining_capacity_ton": 30, "contract_remaining_ton": 10, "eligible": true}}
            """;

    private final HttpClient client = HttpClient.newHttpClient();

    // DB를 끄고 실행하므로 DB를 쓰는 서비스는 가짜로 바꾼다.
    @MockitoBean
    private SimulationHistoryService simulationHistoryService;

    @MockitoBean
    private RegionService regionService;

    @LocalServerPort
    private int port;

    private String token;

    @BeforeEach
    void 토큰을_받는다() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/api/health")).GET());
        String cookie = response.headers().firstValue("Set-Cookie").orElseThrow();
        token = cookie.substring("XSRF-TOKEN=".length(), cookie.indexOf(';'));
    }

    @Test
    void 정상_요청은_200() throws Exception {
        assertThat(compare("application/json", BODY).statusCode()).isEqualTo(200);
    }

    @Test
    void 지원하지_않는_본문_형식은_401이_아니라_415() throws Exception {
        assertThat(compare("text/plain", BODY).statusCode()).isEqualTo(415);
    }

    @Test
    void 지원하지_않는_응답_형식은_401이_아니라_406() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/api/health"))
                .header("Accept", "application/xml").GET());

        assertThat(response.statusCode()).isEqualTo(406);
    }

    @Test
    void 지수로_쓴_0톤도_0톤으로_계산한다() throws Exception {
        HttpResponse<String> response = compare("application/json",
                BODY.replace("\"remaining_capacity_ton\": 80", "\"remaining_capacity_ton\": 0e-999999999"));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"unallocated_ton\":100");
    }

    @Test
    void 보호된_경로와_오류_경로는_인증_없이_열리지_않는다() throws Exception {
        assertThat(send(HttpRequest.newBuilder(uri("/api/other")).GET()).statusCode()).isEqualTo(401);
        assertThat(send(HttpRequest.newBuilder(uri("/error")).GET()).statusCode()).isEqualTo(401);
    }

    private HttpResponse<String> compare(String contentType, String body) throws Exception {
        return send(HttpRequest.newBuilder(uri("/api/simulations/compare"))
                .header("Content-Type", contentType)
                .header("Cookie", "XSRF-TOKEN=" + token)
                .header("X-XSRF-TOKEN", token)
                .POST(HttpRequest.BodyPublishers.ofString(body)));
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }
}
