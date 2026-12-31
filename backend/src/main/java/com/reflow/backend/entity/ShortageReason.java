package com.reflow.backend.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 시설이 물량을 더 받지 못한 이유
@Getter
@RequiredArgsConstructor
public enum ShortageReason {
    NOT_ELIGIBLE("반입 자격 미확인"),
    CAPACITY_SHORTAGE("잔여용량 부족"),
    CONTRACT_SHORTAGE("계약 한도 부족"),
    // DB에 한 값으로 저장할 때만 쓴다. API에서는 위의 두 사유로 나눠 보여 준다.
    CAPACITY_AND_CONTRACT_SHORTAGE("잔여용량과 계약 한도 부족");

    private final String message;
}
