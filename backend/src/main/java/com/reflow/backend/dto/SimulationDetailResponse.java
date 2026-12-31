package com.reflow.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// 저장된 반입안 1건: 입력한 시설 조건과 저장 당시의 계산 결과
@Getter
@AllArgsConstructor
public class SimulationDetailResponse {

    private Long id;

    private String title;

    @JsonProperty("target_month")
    private String targetMonth;

    // 한국 시각
    @JsonProperty("created_at")
    private LocalDateTime createdAt;

    @JsonProperty("facility_a")
    private Facility facilityA;

    @JsonProperty("facility_b")
    private Facility facilityB;

    // 비교 API와 같은 형식
    private SimulationResponse result;

    @Getter
    @AllArgsConstructor
    public static class Facility {

        @JsonProperty("remaining_capacity_ton")
        private BigDecimal remainingCapacityTon;

        @JsonProperty("contract_remaining_ton")
        private BigDecimal contractRemainingTon;

        private boolean eligible;
    }
}
