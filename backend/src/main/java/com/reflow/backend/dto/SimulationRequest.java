package com.reflow.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

// 가상 반입안 비교 요청. 모든 값은 사용자가 입력한 가상 값이다.
// 80.1 + 19.9 같은 소수 계산이 정확하도록 double 대신 BigDecimal을 쓴다.
@Getter
@Setter
@NoArgsConstructor
public class SimulationRequest {

    // 월간 소각 대상량
    @JsonProperty("demand_ton")
    private BigDecimal demandTon;

    @JsonProperty("facility_a")
    private Facility facilityA;

    @JsonProperty("facility_b")
    private Facility facilityB;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class Facility {

        // 물리적 잔여용량
        @JsonProperty("remaining_capacity_ton")
        private BigDecimal remainingCapacityTon;

        // 계약·할당 잔여량
        @JsonProperty("contract_remaining_ton")
        private BigDecimal contractRemainingTon;

        // 반입 자격 확인 여부
        private Boolean eligible;
    }
}
