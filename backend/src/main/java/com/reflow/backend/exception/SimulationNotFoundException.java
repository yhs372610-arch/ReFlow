package com.reflow.backend.exception;

// 요청한 반입안이 없을 때 발생하는 예외. 404 응답으로 바뀐다.
public class SimulationNotFoundException extends RuntimeException {

    public SimulationNotFoundException() {
        super("저장된 반입안을 찾을 수 없습니다.");
    }
}
