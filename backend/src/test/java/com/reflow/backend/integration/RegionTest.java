package com.reflow.backend.integration;

import com.reflow.backend.repository.AnnualWasteRepository;
import com.reflow.backend.repository.MonthlyWasteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// Flyway로 넣은 지역 자료를 실제 톰캣과 MySQL로 조회한다. TEST_DB_URL이 없으면 건너뛴다.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=${TEST_DB_URL}")
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = ".+")
class RegionTest {

    private static final String URL = "/api/regions";

    private final HttpClient client = HttpClient.newHttpClient();
    private final JsonMapper jsonMapper = new JsonMapper();

    @LocalServerPort
    private int port;

    @Autowired
    private AnnualWasteRepository annualWasteRepository;

    @Autowired
    private MonthlyWasteRepository monthlyWasteRepository;

    @Test
    void 부산_16개_구군과_김해시를_돌려준다() throws Exception {
        JsonNode regions = json(get(URL));

        assertThat(regions.size()).isEqualTo(17);
        assertThat(regions.get(0).get("district").asString()).isEqualTo("중구");
        assertThat(regions.get(16).get("province").asString()).isEqualTo("경상남도");
        assertThat(regions.get(16).get("district").asString()).isEqualTo("김해시");
    }

    @Test
    void 원본_자료가_빠짐없이_들어_있다() {
        assertThat(annualWasteRepository.count()).isEqualTo(17 * 5);
        // 영도구 453행 + RFID 음식물 17개 지역 × 73개월
        assertThat(monthlyWasteRepository.count()).isEqualTo(453 + 17 * 73);
    }

    @Test
    void 영도구는_연간_통계와_월별_자료_네_종류가_있다() throws Exception {
        JsonNode detail = json(get(URL + "/26200"));

        JsonNode annual = detail.get("annual");
        assertThat(annual.size()).isEqualTo(5);
        JsonNode latest = annual.get(4);
        assertThat(latest.get("year").asInt()).isEqualTo(2024);
        assertThat(latest.get("total_ton").asDouble()).isEqualTo(29007.3);
        assertThat(latest.get("burnable_percent").asDouble()).isEqualTo(60.9);

        assertThat(typesOf(detail)).containsExactly("GENERAL", "FOOD", "RECYCLABLE", "FOOD_RFID");
        JsonNode general = detail.get("monthly").get(0).get("records");
        assertThat(general.get(0).get("date").asString()).isEqualTo("2015-01");
        assertThat(general.get(general.size() - 1).get("date").asString()).isEqualTo("2026-11");
        assertThat(general.get(general.size() - 1).get("amount_ton").asDouble()).isEqualTo(822.78);
    }

    @Test
    void 다른_지역은_RFID_음식물만_있고_빠진_달을_0으로_채우지_않는다() throws Exception {
        JsonNode detail = json(get(URL + "/48250"));

        assertThat(typesOf(detail)).containsExactly("FOOD_RFID");
        List<String> months = new ArrayList<>();
        for (JsonNode amount : detail.get("monthly").get(0).get("records")) {
            months.add(amount.get("date").asString());
        }
        assertThat(months).contains("2020-07", "2021-01").doesNotContain("2020-02", "2020-08", "2020-12");
    }

    @Test
    void 없는_지역은_404이다() throws Exception {
        HttpResponse<String> response = get(URL + "/99999");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(json(response).get("message").asString()).isNotBlank();
    }

    private List<String> typesOf(JsonNode detail) {
        List<String> types = new ArrayList<>();
        for (JsonNode monthly : detail.get("monthly")) {
            types.add(monthly.get("waste_type").asString());
        }
        return types;
    }

    private HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode json(HttpResponse<String> response) {
        return jsonMapper.readTree(response.body());
    }
}
