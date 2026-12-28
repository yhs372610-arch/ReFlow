package com.reflow.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// FastAPI GET /predict/next 응답을 그대로 받아 그대로 돌려주는 DTO.
// 기존 JSON 필드명(snake_case)을 보존하기 위해 @JsonProperty로 이름을 고정한다.
@Getter
@Setter
@NoArgsConstructor
public class PredictNextResponse {

    private String province;

    private String district;

    @JsonProperty("waste_type")
    private String wasteType;

    @JsonProperty("observed_through")
    private String observedThrough;

    @JsonProperty("forecast_month")
    private String forecastMonth;

    private String model;

    @JsonProperty("predict_amount_ton")
    private Double predictAmountTon;

    private String unit;

    @JsonProperty("data_version")
    private String dataVersion;
}
