package com.reflow.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 반입안 저장 요청. 비교 입력값에 저장할 때 필요한 값을 더한다.
// 화면이 계산한 결과는 받지 않고 서버가 다시 계산한다.
@Getter
@Setter
@NoArgsConstructor
public class SimulationSaveRequest extends SimulationRequest {

    // 저장할 내용마다 화면이 하나씩 만드는 UUID
    @JsonProperty("request_key")
    private String requestKey;

    private String title;

    // 예: 2026-12
    @JsonProperty("target_month")
    private String targetMonth;
}
