package com.reflow.backend.repository;

import com.reflow.backend.entity.Simulation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SimulationRepository extends JpaRepository<Simulation, Long> {

    Optional<Simulation> findByRequestKey(String requestKey);
}
