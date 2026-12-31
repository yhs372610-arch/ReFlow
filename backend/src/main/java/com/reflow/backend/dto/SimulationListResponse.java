package com.reflow.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

// 저장된 반입안 목록. 최근에 저장한 것부터 보여 준다.
@Getter
@AllArgsConstructor
public class SimulationListResponse {

    private List<Item> items;

    private int page;

    private int size;

    @JsonProperty("total_count")
    private long totalCount;

    @Getter
    @AllArgsConstructor
    public static class Item {

        private Long id;

        private String title;

        @JsonProperty("target_month")
        private String targetMonth;

        @JsonProperty("demand_ton")
        private BigDecimal demandTon;

        @JsonProperty("baseline_unallocated_ton")
        private BigDecimal baselineUnallocatedTon;

        @JsonProperty("alternative_unallocated_ton")
        private BigDecimal alternativeUnallocatedTon;

        @JsonProperty("created_at")
        private LocalDateTime createdAt;
    }
}
