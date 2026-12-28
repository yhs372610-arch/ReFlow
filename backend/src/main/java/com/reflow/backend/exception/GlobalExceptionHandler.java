package com.reflow.backend.exception;

import com.reflow.backend.dto.ErrorResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Controller에서 발생한 예외를 JSON 오류 응답으로 바꿔 준다.
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AiServerException.class)
    public ResponseEntity<ErrorResponse> handleAiServerException(AiServerException e) {
        return ResponseEntity
                .status(e.getStatus())
                .body(new ErrorResponse(e.getMessage()));
    }

    // 반입안 비교 입력값 오류
    @ExceptionHandler(InvalidSimulationException.class)
    public ResponseEntity<ErrorResponse> handleInvalidSimulation(InvalidSimulationException e) {
        return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
    }

    // 요청 본문이 비었거나 숫자 자리에 글자가 들어온 경우 등
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableRequest(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new ErrorResponse("요청 형식이 올바르지 않습니다."));
    }
}
