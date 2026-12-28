package com.reflow.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

// FastAPI GET /model/info 응답. 중첩된 JSON 구조를 static 내부 클래스로 그대로 옮긴다.
@Getter
@Setter
@NoArgsConstructor
public class ModelInfoResponse {

    private String model;

    @JsonProperty("model_version")
    private String modelVersion;

    private String province;

    private String district;

    @JsonProperty("waste_type")
    private String wasteType;

    private String unit;

    private Training training;

    private List<String> features;

    private Evaluation evaluation;

    private List<String> limitations;

    // 학습 기간: {"start_month", "end_month", "sample_count"}
    @Getter
    @Setter
    @NoArgsConstructor
    public static class Training {

        @JsonProperty("start_month")
        private String startMonth;

        @JsonProperty("end_month")
        private String endMonth;

        // 정수 타입 유지 (T1 테스트에서 int 확인)
        @JsonProperty("sample_count")
        private Integer sampleCount;
    }

    // 평가 정보: 검증·테스트 기간과 모델별 MAE 비교
    @Getter
    @Setter
    @NoArgsConstructor
    public static class Evaluation {

        @JsonProperty("validation_period")
        private Period validationPeriod;

        @JsonProperty("test_period")
        private Period testPeriod;

        private List<Comparison> comparison;
    }

    // 기간: {"start": "2025-01", "end": "2025-12"}
    @Getter
    @Setter
    @NoArgsConstructor
    public static class Period {

        private String start;

        private String end;
    }

    // 모델별 MAE: {"model", "validation_mae", "test_mae"}
    @Getter
    @Setter
    @NoArgsConstructor
    public static class Comparison {

        private String model;

        @JsonProperty("validation_mae")
        private Double validationMae;

        @JsonProperty("test_mae")
        private Double testMae;
    }
}
