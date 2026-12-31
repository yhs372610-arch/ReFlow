package com.reflow.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

// 지역 선택 목록의 한 항목
@Getter
@AllArgsConstructor
public class RegionResponse {

    private String code;

    private String province;

    private String district;
}
