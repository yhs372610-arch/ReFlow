package com.reflow.backend.repository;

import com.reflow.backend.entity.MonthlyWaste;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MonthlyWasteRepository extends JpaRepository<MonthlyWaste, Long> {

    List<MonthlyWaste> findByRegionCodeOrderByWasteMonth(String regionCode);
}
