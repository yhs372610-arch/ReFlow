package com.reflow.backend.exception;

// 이미 쓴 request_key로 다른 내용을 저장하려 할 때 발생하는 예외. 409 응답으로 바뀐다.
public class DuplicateRequestKeyException extends RuntimeException {

    public DuplicateRequestKeyException() {
        super("같은 요청 키로 다른 내용이 이미 저장되어 있습니다.");
    }
}
