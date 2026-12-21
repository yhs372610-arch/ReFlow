package com.reflow.backend.controller;

import com.reflow.backend.dto.PredictNextResponse;
import com.reflow.backend.service.AiServerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// 다음 달 예측 API. 실제 계산은 AI 서버가 하고, 여기서는 결과를 전달한다.
@RestController
public class PredictController {

    private final AiServerService aiServerService;

    public PredictController(AiServerService aiServerService) {
        this.aiServerService = aiServerService;
    }

    @GetMapping("/api/predict/next")
    public PredictNextResponse predictNext() {
        return aiServerService.getNextPrediction();
    }
}
