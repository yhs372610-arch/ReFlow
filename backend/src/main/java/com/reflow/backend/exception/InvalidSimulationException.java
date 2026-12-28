package com.reflow.backend.exception;

// 반입안 비교 입력값이 잘못되었을 때 발생하는 예외. 400 응답으로 바뀐다.
public class InvalidSimulationException extends RuntimeException {

    public InvalidSimulationException(String message) {
        super(message);
    }
}
