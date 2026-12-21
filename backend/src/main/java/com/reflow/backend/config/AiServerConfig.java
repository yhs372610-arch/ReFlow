package com.reflow.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

// FastAPI 서버를 호출할 RestClient를 한 번 만들어 Bean으로 등록한다.
@Configuration
public class AiServerConfig {

    @Bean
    public RestClient aiServerRestClient(
            @Value("${ai.server.base-url}") String baseUrl,
            @Value("${ai.server.connect-timeout-ms}") int connectTimeoutMs,
            @Value("${ai.server.read-timeout-ms}") int readTimeoutMs) {

        // 연결이 안 되거나 응답이 늦을 때 무한정 기다리지 않도록 대기 시간을 지정한다.
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeoutMs);
        requestFactory.setReadTimeout(readTimeoutMs);

        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }
}
