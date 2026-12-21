package com.reflow.backend.exception;

import com.reflow.backend.dto.ErrorResponse;
import org.springframework.http.ResponseEntity;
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
}
