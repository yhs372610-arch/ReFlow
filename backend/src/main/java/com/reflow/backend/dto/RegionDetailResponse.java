package com.reflow.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.reflow.backend.entity.WasteType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

// 한 지역의 연간 통계와 월별 자료
@Getter
@AllArgsConstructor
public class RegionDetailResponse {

    private RegionResponse region;

    private List<Annual> annual;

    // 자료가 있는 종류만 들어간다.
    private List<Monthly> monthly;

    @Getter
    @AllArgsConstructor
    public static class Annual {

        private int year;

        @JsonProperty("total_ton")
        private BigDecimal totalTon;

        @JsonProperty("mixed_ton")
        private BigDecimal mixedTon;

        // 혼합배출 가운데 가연성의 비율(%). 혼합배출이 0톤이면 null
        @JsonProperty("burnable_percent")
        private BigDecimal burnablePercent;

        @JsonProperty("recyclable_ton")
        private BigDecimal recyclableTon;

        @JsonProperty("food_ton")
        private BigDecimal foodTon;
    }

    @Getter
    @AllArgsConstructor
    public static class Monthly {

        @JsonProperty("waste_type")
        private WasteType wasteType;

        private List<Amount> records;
    }

    @Getter
    @AllArgsConstructor
    public static class Amount {

        private String date;

        @JsonProperty("amount_ton")
        private BigDecimal amountTon;
    }
}
