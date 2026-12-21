package com.reflow.backend.controller;

import com.reflow.backend.dto.ModelInfoResponse;
import com.reflow.backend.service.AiServerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// 모델 정보 조회 API (FR-03)
@RestController
public class ModelInfoController {

    private final AiServerService aiServerService;

    public ModelInfoController(AiServerService aiServerService) {
        this.aiServerService = aiServerService;
    }

    @GetMapping("/api/model/info")
    public ModelInfoResponse modelInfo() {
        return aiServerService.getModelInfo();
    }
}
