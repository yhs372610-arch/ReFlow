package com.reflow.backend.controller;

import com.reflow.backend.dto.RegionDetailResponse;
import com.reflow.backend.dto.RegionResponse;
import com.reflow.backend.service.RegionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 지역별 폐기물 자료 조회 API
@RestController
@RequestMapping("/api/regions")
public class RegionController {

    private final RegionService regionService;

    public RegionController(RegionService regionService) {
        this.regionService = regionService;
    }

    @GetMapping
    public List<RegionResponse> getRegions() {
        return regionService.getRegions();
    }

    @GetMapping("/{code}")
    public RegionDetailResponse getDetail(@PathVariable String code) {
        return regionService.getDetail(code);
    }
}
