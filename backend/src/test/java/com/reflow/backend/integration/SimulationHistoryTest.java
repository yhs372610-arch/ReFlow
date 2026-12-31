package com.reflow.backend.integration;

import com.reflow.backend.dto.SimulationDetailResponse;
import com.reflow.backend.entity.PlanType;
import com.reflow.backend.entity.Simulation;
import com.reflow.backend.repository.SimulationRepository;
import com.reflow.backend.service.SimulationHistoryService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataIntegrityViolationException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 실제 톰캣과 MySQL로 저장·조회를 확인한다.
// 업무용 DB에 테스트 데이터가 들어가지 않도록 TEST_DB_URL로 지정한 DB만 사용하고, 없으면 건너뛴다.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=${TEST_DB_URL}",
        "spring.jpa.properties.hibernate.generate_statistics=true"})
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = ".+")
class SimulationHistoryTest {

    private static final String URL = "/api/simulations";

    private final HttpClient client = HttpClient.newHttpClient();
    private final JsonMapper jsonMapper = new JsonMapper();

    @LocalServerPort
    private int port;

    @Autowired
    private SimulationRepository simulationRepository;

    @Autowired
    private SimulationHistoryService simulationHistoryService;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private String token;
    private String key;

    @BeforeEach
    void 토큰과_새_요청_키를_준비한다() throws Exception {
        String cookie = get("/api/health").headers().firstValue("Set-Cookie").orElseThrow();
        token = cookie.substring("XSRF-TOKEN=".length(), cookie.indexOf(';'));
        key = UUID.randomUUID().toString();
    }

    @Test
    void 저장한_뒤_다시_조회하면_비교_결과와_같다() throws Exception {
        HttpResponse<String> saved = post(URL, body(key, "12월 기본안"));
        assertThat(saved.statusCode()).isEqualTo(201);

        JsonNode detail = json(get(URL + "/" + json(saved).get("id").asLong()));
        assertThat(detail.get("title").asString()).isEqualTo("12월 기본안");
        assertThat(detail.get("target_month").asString()).isEqualTo("2026-12");
        assertThat(detail.get("facility_b").get("contract_remaining_ton").asDouble()).isEqualTo(10);

        JsonNode compared = json(post(URL + "/compare", body(key, "12월 기본안")));
        assertSamePlan(detail.get("result").get("baseline"), compared.get("baseline"));
        assertSamePlan(detail.get("result").get("alternative"), compared.get("alternative"));
    }

    @Test
    void 화면이_보낸_계산_결과는_저장하지_않는다() throws Exception {
        String body = body(key, "조작").replaceFirst("\\{",
                "{\"result\": {\"alternative\": {\"total_allocated_ton\": 100, \"unallocated_ton\": 0}},");

        JsonNode saved = json(post(URL, body));

        assertThat(saved.get("result").get("alternative").get("unallocated_ton").asDouble()).isEqualTo(10);
    }

    @Test
    void 배정_규칙과_다른_결과가_저장되어_있어도_다시_계산하지_않는다() {
        Simulation simulation = newSimulation(new BigDecimal("80.00"));
        simulation.getFacility("A").addAllocation(PlanType.BASELINE, new BigDecimal("12.34"), null);
        simulation.addFacility("B", BigDecimal.ONE, BigDecimal.ONE, true);
        Long id = simulationRepository.save(simulation).getId();

        SimulationDetailResponse detail = simulationHistoryService.getDetail(id);

        assertThat(detail.getResult().getBaseline().getTotalAllocatedTon()).isEqualByComparingTo("12.34");
        assertThat(detail.getResult().getBaseline().getUnallocatedTon()).isEqualByComparingTo("87.66");
    }

    @Test
    void 같은_요청을_다시_보내면_200과_기존_건을_돌려준다() throws Exception {
        long id = json(post(URL, body(key, "재전송"))).get("id").asLong();

        // 100과 100.00은 같은 값이고, UUID의 대소문자도 구분하지 않는다.
        HttpResponse<String> again = post(URL, body(key.toUpperCase(), "재전송")
                .replace("\"demand_ton\": 100", "\"demand_ton\": 100.00"));

        assertThat(again.statusCode()).isEqualTo(200);
        assertThat(json(again).get("id").asLong()).isEqualTo(id);
    }

    @Test
    void 같은_키로_다른_내용을_보내면_409이고_기존_건은_그대로다() throws Exception {
        long id = json(post(URL, body(key, "원본"))).get("id").asLong();

        assertThat(post(URL, body(key, "다른 제목")).statusCode()).isEqualTo(409);
        assertThat(post(URL, body(key, "원본").replace("\"contract_remaining_ton\": 10",
                "\"contract_remaining_ton\": 11")).statusCode()).isEqualTo(409);
        assertThat(json(get(URL + "/" + id)).get("title").asString()).isEqualTo("원본");
    }

    @Test
    void 같은_키로_20건이_동시에_와도_한_건만_저장된다() throws Exception {
        long before = simulationRepository.count();
        CountDownLatch start = new CountDownLatch(1);
        List<Future<HttpResponse<String>>> futures = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(20)) {
            for (int i = 0; i < 20; i++) {
                futures.add(executor.submit(() -> {
                    start.await();
                    return post(URL, body(key, "동시 저장"));
                }));
            }
            start.countDown();
        }

        List<Integer> statuses = new ArrayList<>();
        List<Long> ids = new ArrayList<>();
        for (Future<HttpResponse<String>> future : futures) {
            statuses.add(future.get().statusCode());
            ids.add(json(future.get()).get("id").asLong());
        }
        assertThat(statuses).containsOnly(200, 201).containsOnlyOnce(201);
        assertThat(ids).containsOnly(ids.get(0));
        assertThat(simulationRepository.count()).isEqualTo(before + 1);
    }

    @Test
    void 시설_저장이_실패하면_반입안도_저장되지_않는다() {
        // Java 검증을 거치지 않고 음수를 넣어 DB의 CHECK 제약에 걸리게 한다.
        Simulation simulation = newSimulation(new BigDecimal("-1.00"));

        assertThatThrownBy(() -> simulationRepository.save(simulation))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(simulationRepository.findByRequestKey(key)).isEmpty();
    }

    @Test
    void 목록은_최근_저장_순이고_건수가_늘어도_쿼리는_4번이다() throws Exception {
        for (int i = 1; i <= 5; i++) {
            post(URL, body(UUID.randomUUID().toString(), "목록 " + i));
        }

        JsonNode list = json(get(URL + "?page=0&size=2"));
        assertThat(list.get("items").size()).isEqualTo(2);
        assertThat(list.get("total_count").asLong()).isGreaterThanOrEqualTo(5);
        assertThat(list.get("items").get(0).get("title").asString()).isEqualTo("목록 5");
        assertThat(list.get("items").get(0).get("baseline_unallocated_ton").asDouble()).isEqualTo(20);
        assertThat(list.get("items").get(0).get("alternative_unallocated_ton").asDouble()).isEqualTo(10);
        assertThat(json(get(URL + "?page=1&size=2")).get("items").get(0).get("title").asString()).isEqualTo("목록 3");

        // 반입안, 전체 건수, 시설, 배정 결과를 한 번씩 조회한다.
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        simulationHistoryService.getList(0, 5 - 1);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(4);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '\0', textBlock = """
            "title": "검증"          | "title": "   "
            "target_month": "2026-12" | "target_month": "2026-13"
            "target_month": "2026-12" | "target_month": "2026-12-01"
            "request_key": "          | "request_key": "x
            "demand_ton": 100         | "demand_ton": -1
            "demand_ton": 100         | "demand_ton": 1.001
            "eligible": true          | "eligible": null
            """)
    void 잘못된_입력은_400이고_저장하지_않는다(String from, String to) throws Exception {
        long before = simulationRepository.count();
        String valid = body(key, "검증");
        assertThat(valid).contains(from);

        HttpResponse<String> response = post(URL, valid.replace(from, to));

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(json(response).get("message").asString()).isNotBlank();
        assertThat(simulationRepository.count()).isEqualTo(before);
    }

    @Test
    void 제목은_100자까지_저장한다() throws Exception {
        assertThat(post(URL, body(key, "가".repeat(101))).statusCode()).isEqualTo(400);
        assertThat(post(URL, body(key, "♻️".repeat(50))).statusCode()).isEqualTo(201);
    }

    @Test
    void 지수가_큰_0톤과_최댓값도_저장한다() throws Exception {
        assertThat(post(URL, body(key, "0톤").replace("\"demand_ton\": 100", "\"demand_ton\": 0e-999999999"))
                .statusCode()).isEqualTo(201);
        assertThat(post(URL, body(UUID.randomUUID().toString(), "최대")
                .replace("\"demand_ton\": 100", "\"demand_ton\": 1e6")).statusCode()).isEqualTo(201);
    }

    @Test
    void 없는_건은_404_잘못된_주소_값은_400_토큰이_없으면_403() throws Exception {
        assertThat(get(URL + "/999999999").statusCode()).isEqualTo(404);
        assertThat(get(URL + "/abc").statusCode()).isEqualTo(400);
        assertThat(get(URL + "?page=-1").statusCode()).isEqualTo(400);
        assertThat(get(URL + "?size=101").statusCode()).isEqualTo(400);
        assertThat(send(HttpRequest.newBuilder(uri(URL)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body(key, "토큰 없음")))).statusCode()).isEqualTo(403);
    }

    private void assertSamePlan(JsonNode saved, JsonNode compared) {
        for (String field : List.of("total_allocated_ton", "unallocated_ton")) {
            assertThat(saved.get(field).asDouble()).isEqualTo(compared.get(field).asDouble());
        }
        assertThat(saved.get("allocations").size()).isEqualTo(compared.get("allocations").size());
        assertThat(saved.get("unallocated_reasons")).isEqualTo(compared.get("unallocated_reasons"));
    }

    private Simulation newSimulation(BigDecimal capacityA) {
        Simulation simulation = new Simulation(key, "직접 저장", LocalDate.of(2026, 12, 1),
                new BigDecimal("100.00"), LocalDateTime.of(2026, 12, 31, 12, 0));
        simulation.addFacility("A", capacityA, new BigDecimal("80.00"), true);
        return simulation;
    }

    // 시설 A는 용량과 계약 한도가 같아 두 사유가 모두 나온다.
    private String body(String requestKey, String title) {
        return """
                {"request_key": "%s", "title": "%s", "target_month": "2026-12", "demand_ton": 100,
                 "facility_a": {"remaining_capacity_ton": 80, "contract_remaining_ton": 80, "eligible": true},
                 "facility_b": {"remaining_capacity_ton": 30, "contract_remaining_ton": 10, "eligible": true}}
                """.formatted(requestKey, title);
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        return send(HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .header("Cookie", "XSRF-TOKEN=" + token)
                .header("X-XSRF-TOKEN", token)
                .POST(HttpRequest.BodyPublishers.ofString(body)));
    }

    private HttpResponse<String> get(String path) throws Exception {
        return send(HttpRequest.newBuilder(uri(path)).GET());
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode json(HttpResponse<String> response) {
        return jsonMapper.readTree(response.body());
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }
}
