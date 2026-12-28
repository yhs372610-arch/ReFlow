package com.reflow.backend.controller;

import com.reflow.backend.dto.WasteHistoryResponse;
import com.reflow.backend.service.AiServerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// 월별 실제 배출량 조회 API (FR-01)
@RestController
public class WasteController {

    private final AiServerService aiServerService;

    public WasteController(AiServerService aiServerService) {
        this.aiServerService = aiServerService;
    }

    @GetMapping("/api/waste/history")
    public WasteHistoryResponse wasteHistory() {
        return aiServerService.getWasteHistory();
    }
}
