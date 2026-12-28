package com.reflow.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

// 오류 응답 형식: {"message": "..."}
@Getter
@AllArgsConstructor
public class ErrorResponse {

    private String message;
}
