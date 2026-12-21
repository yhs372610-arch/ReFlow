package com.reflow.backend.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

// AI 서버 호출 실패를 나타내는 예외. 클라이언트에 돌려줄 HTTP 상태를 함께 담는다.
@Getter
public class AiServerException extends RuntimeException {

    private final HttpStatus status;

    public AiServerException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
