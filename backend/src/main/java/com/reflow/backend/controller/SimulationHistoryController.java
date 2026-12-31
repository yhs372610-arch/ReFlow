package com.reflow.backend.controller;

import com.reflow.backend.dto.SimulationDetailResponse;
import com.reflow.backend.dto.SimulationListResponse;
import com.reflow.backend.dto.SimulationSaveRequest;
import com.reflow.backend.service.SimulationHistoryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// 반입안 저장과 이력 조회 API
@RestController
@RequestMapping("/api/simulations")
public class SimulationHistoryController {

    private final SimulationHistoryService simulationHistoryService;

    public SimulationHistoryController(SimulationHistoryService simulationHistoryService) {
        this.simulationHistoryService = simulationHistoryService;
    }

    // 새로 저장하면 201, 같은 요청이 이미 저장되어 있으면 200
    @PostMapping
    public ResponseEntity<SimulationDetailResponse> save(@RequestBody SimulationSaveRequest request) {
        SimulationHistoryService.SaveResult result = simulationHistoryService.save(request);
        return ResponseEntity
                .status(result.isCreated() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(result.getSimulation());
    }

    @GetMapping
    public SimulationListResponse getList(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        return simulationHistoryService.getList(page, size);
    }

    @GetMapping("/{id}")
    public SimulationDetailResponse getDetail(@PathVariable Long id) {
        return simulationHistoryService.getDetail(id);
    }
}
