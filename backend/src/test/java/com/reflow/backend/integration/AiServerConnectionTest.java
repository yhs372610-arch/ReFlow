package com.reflow.backend.integration;

import com.reflow.backend.config.AiServerConfig;
import com.reflow.backend.exception.AiServerException;
import com.reflow.backend.service.AiServerService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// AI 서버 자리에 실제 소켓 서버를 띄워 지연·단절·재연결을 확인한다. (응답 대기 제한 300ms)
class AiServerConnectionTest {

    private static final byte[] BODY = "{\"predict_amount_ton\":828.53}".getBytes();

    private final ExecutorService executor = Executors.newCachedThreadPool();
    private HttpServer server;

    @AfterEach
    void 서버를_끈다() {
        if (server != null) server.stop(0);
        executor.shutdownNow();
    }

    @Test
    void 응답이_시작되지_않으면_504() throws IOException {
        AiServerService service = connect(startServer(0, exchange -> {
            pause();
            respond(exchange);
        }));

        assertStatus(service, HttpStatus.GATEWAY_TIMEOUT);
    }

    @Test
    void 본문_도중에_멈춰도_504() throws IOException {
        AiServerService service = connect(startServer(0, exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, BODY.length);
            exchange.getResponseBody().write(BODY, 0, 10);
            exchange.getResponseBody().flush();
            pause();
            exchange.close();
        }));

        assertStatus(service, HttpStatus.GATEWAY_TIMEOUT);
    }

    @Test
    void 끊겼다가_다시_켜지면_재시작_없이_복구된다() throws IOException {
        int port = startServer(0, this::respond);
        AiServerService service = connect(port);
        assertThat(service.getNextPrediction().getPredictAmountTon()).isEqualTo(828.53);

        server.stop(0);
        assertStatus(service, HttpStatus.SERVICE_UNAVAILABLE);

        startServer(port, this::respond);
        assertThat(service.getNextPrediction().getPredictAmountTon()).isEqualTo(828.53);
    }

    private interface Handler {
        void handle(HttpExchange exchange) throws IOException;
    }

    private int startServer(int port, Handler handler) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.setExecutor(executor);
        server.createContext("/predict/next", handler::handle);
        server.start();
        return server.getAddress().getPort();
    }

    private AiServerService connect(int port) {
        return new AiServerService(new AiServerConfig().aiServerRestClient("http://127.0.0.1:" + port, 300, 300));
    }

    private void respond(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, BODY.length);
        exchange.getResponseBody().write(BODY);
        exchange.close();
    }

    private void pause() {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void assertStatus(AiServerService service, HttpStatus expected) {
        assertThatThrownBy(service::getNextPrediction)
                .isInstanceOf(AiServerException.class)
                .extracting(e -> ((AiServerException) e).getStatus())
                .isEqualTo(expected);
    }
}
