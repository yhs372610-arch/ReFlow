package com.reflow.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

// FastAPI GET /waste/history 응답. 기존 JSON 필드명(snake_case)을 그대로 보존한다.
@Getter
@Setter
@NoArgsConstructor
public class WasteHistoryResponse {

    private String province;

    private String district;

    @JsonProperty("waste_type")
    private String wasteType;

    private String unit;

    @JsonProperty("data_version")
    private String dataVersion;

    @JsonProperty("observed_from")
    private String observedFrom;

    @JsonProperty("observed_through")
    private String observedThrough;

    private Integer count;

    private List<WasteRecord> records;

    // 월별 실적 한 건: {"date": "2026-10", "amount_ton": 828.81}
    @Getter
    @Setter
    @NoArgsConstructor
    public static class WasteRecord {

        private String date;

        @JsonProperty("amount_ton")
        private Double amountTon;
    }
}
