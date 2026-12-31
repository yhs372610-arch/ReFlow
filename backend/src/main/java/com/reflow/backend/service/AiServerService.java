package com.reflow.backend.service;

import com.reflow.backend.dto.ModelInfoResponse;
import com.reflow.backend.dto.PredictNextResponse;
import com.reflow.backend.dto.WasteHistoryResponse;
import com.reflow.backend.exception.AiServerException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;

// Python AI 서버(FastAPI)를 호출하는 업무 로직.
@Slf4j
@Service
public class AiServerService {

    private final RestClient aiServerRestClient;

    // 생성자 주입: AiServerConfig에서 만든 RestClient Bean을 받는다.
    public AiServerService(RestClient aiServerRestClient) {
        this.aiServerRestClient = aiServerRestClient;
    }

    // 다음 달 예측
    public PredictNextResponse getNextPrediction() {
        PredictNextResponse response = callAiServer("/predict/next", PredictNextResponse.class);

        // 응답 본문이 비어 있거나 핵심 값이 없으면 정상 결과로 취급하지 않는다.
        if (response == null || response.getPredictAmountTon() == null) {
            throw new AiServerException(HttpStatus.BAD_GATEWAY, "AI 서버 응답에 예측값이 없습니다.");
        }
        return response;
    }

    // 월별 실적
    public WasteHistoryResponse getWasteHistory() {
        WasteHistoryResponse response = callAiServer("/waste/history", WasteHistoryResponse.class);

        if (response == null || response.getRecords() == null || response.getDataVersion() == null) {
            throw new AiServerException(HttpStatus.BAD_GATEWAY, "AI 서버 응답에 실적 데이터가 없습니다.");
        }
        return response;
    }

    // 모델 정보
    public ModelInfoResponse getModelInfo() {
        ModelInfoResponse response = callAiServer("/model/info", ModelInfoResponse.class);

        if (response == null || response.getModel() == null) {
            throw new AiServerException(HttpStatus.BAD_GATEWAY, "AI 서버 응답에 모델 정보가 없습니다.");
        }
        return response;
    }

    // 세 API가 함께 쓰는 GET 호출 + 오류 변환.
    // <T>는 "응답을 어떤 DTO 클래스로 받을지"를 호출하는 쪽에서 정한다는 뜻이다.
    private <T> T callAiServer(String uri, Class<T> responseType) {
        try {
            return aiServerRestClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(responseType);

        } catch (RestClientResponseException e) {
            // AI 서버가 4xx/5xx 응답을 보냄 (예: 최근 12개월 데이터 누락 시 500)
            log.warn("AI 서버 오류 응답: uri={}, status={}", uri, e.getStatusCode().value());
            throw new AiServerException(HttpStatus.BAD_GATEWAY, "AI 서버가 오류를 반환했습니다.");

        } catch (ResourceAccessException e) {
            // 네트워크 문제: 대기 시간 초과(504)와 그 밖의 연결 실패(503)를 구분한다.
            if (isTimeout(e)) {
                throw timeoutException(uri);
            }
            log.warn("AI 서버 연결 실패: uri={}, {}", uri, e.getMessage());
            throw new AiServerException(HttpStatus.SERVICE_UNAVAILABLE, "AI 서버에 연결할 수 없습니다.");

        } catch (RestClientException e) {
            // 본문을 받다가 멈춘 경우는 ResourceAccessException이 아니라 이쪽으로 온다.
            if (isTimeout(e)) {
                throw timeoutException(uri);
            }
            // 응답 JSON을 읽을 수 없는 경우 등
            log.warn("AI 서버 응답 처리 실패: uri={}, {}", uri, e.getMessage());
            throw new AiServerException(HttpStatus.BAD_GATEWAY, "AI 서버 응답을 처리할 수 없습니다.");
        }
    }

    // 시간 초과가 여러 겹의 예외로 감싸여 올 수 있어 원인을 끝까지 따라간다.
    private boolean isTimeout(Throwable e) {
        for (Throwable cause = e; cause != null; cause = cause.getCause()) {
            if (cause instanceof SocketTimeoutException) {
                return true;
            }
        }
        return false;
    }

    private AiServerException timeoutException(String uri) {
        log.warn("AI 서버 대기 시간 초과: uri={}", uri);
        return new AiServerException(HttpStatus.GATEWAY_TIMEOUT, "AI 서버 응답 시간이 초과되었습니다.");
    }
}
