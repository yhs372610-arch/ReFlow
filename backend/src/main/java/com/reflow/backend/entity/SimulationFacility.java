package com.reflow.backend.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// 비교할 때 입력한 시설 조건
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SimulationFacility {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Simulation simulation;

    private String facilityCode;

    @Column(precision = 9, scale = 2)
    private BigDecimal remainingCapacityTon;

    @Column(precision = 9, scale = 2)
    private BigDecimal contractRemainingTon;

    private boolean eligible;

    @OneToMany(mappedBy = "facility", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<SimulationAllocation> allocations = new ArrayList<>();

    SimulationFacility(Simulation simulation, String facilityCode, BigDecimal remainingCapacityTon,
                       BigDecimal contractRemainingTon, boolean eligible) {
        this.simulation = simulation;
        this.facilityCode = facilityCode;
        this.remainingCapacityTon = remainingCapacityTon;
        this.contractRemainingTon = contractRemainingTon;
        this.eligible = eligible;
    }

    public void addAllocation(PlanType planType, BigDecimal allocatedTon, ShortageReason shortageReason) {
        allocations.add(new SimulationAllocation(this, planType, allocatedTon, shortageReason));
    }
}
