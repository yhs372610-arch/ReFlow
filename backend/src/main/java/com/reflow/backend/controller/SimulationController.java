package com.reflow.backend.controller;

import com.reflow.backend.dto.SimulationRequest;
import com.reflow.backend.dto.SimulationResponse;
import com.reflow.backend.service.SimulationService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// 가상 반입안 비교 API. 계산만 하고 저장하지 않는다.
@RestController
public class SimulationController {

    private final SimulationService simulationService;

    public SimulationController(SimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @PostMapping("/api/simulations/compare")
    public SimulationResponse compare(@RequestBody SimulationRequest request) {
        return simulationService.compare(request);
    }
}
