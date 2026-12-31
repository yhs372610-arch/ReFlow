package com.reflow.backend.repository;

import com.reflow.backend.entity.AnnualWaste;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnnualWasteRepository extends JpaRepository<AnnualWaste, Long> {

    List<AnnualWaste> findByRegionCodeOrderByWasteYear(String regionCode);
}
