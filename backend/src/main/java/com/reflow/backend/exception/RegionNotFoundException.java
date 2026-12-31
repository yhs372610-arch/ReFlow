package com.reflow.backend.exception;

// 요청한 지역이 없을 때 발생하는 예외. 404 응답으로 바뀐다.
public class RegionNotFoundException extends RuntimeException {

    public RegionNotFoundException() {
        super("자료가 없는 지역입니다.");
    }
}
