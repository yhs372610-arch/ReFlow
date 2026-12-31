package com.reflow.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.reflow.backend.entity.ShortageReason;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

// 가상 반입안 비교 결과. 기존안(A만 사용)과 대안(A 다음 B)을 같은 요청량으로 계산한다.
@Getter
@AllArgsConstructor
public class SimulationResponse {

    @JsonProperty("demand_ton")
    private BigDecimal demandTon;

    private String unit;

    // 기존안
    private Plan baseline;

    // 대안
    private Plan alternative;

    @Getter
    @AllArgsConstructor
    public static class Plan {

        private List<Allocation> allocations;

        @JsonProperty("total_allocated_ton")
        private BigDecimal totalAllocatedTon;

        @JsonProperty("unallocated_ton")
        private BigDecimal unallocatedTon;

        @JsonProperty("unallocated_reasons")
        private List<Reason> unallocatedReasons;
    }

    // 시설별 배정량. 계획에 포함되지 않은 시설은 목록에 없다.
    @Getter
    @AllArgsConstructor
    public static class Allocation {

        private String facility;

        @JsonProperty("allocated_ton")
        private BigDecimal allocatedTon;
    }

    // 미배정 사유. code는 프로그램이, message는 사람이 읽는다.
    @Getter
    @AllArgsConstructor
    public static class Reason {

        private String facility;

        private String code;

        private String message;

        public static Reason of(String facility, ShortageReason reason) {
            return new Reason(facility, reason.name(), reason.getMessage());
        }
    }
}
