package com.reflow.backend.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// 저장한 반입안 비교 1건. 저장한 뒤에는 바꾸지 않으므로 Setter를 두지 않는다.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Simulation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 저장 버튼을 두 번 눌러도 한 건만 저장되도록 화면이 만들어 보내는 UUID
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36)
    private String requestKey;

    private String title;

    // 계획 대상 월(항상 1일)
    private LocalDate targetMonth;

    @Column(precision = 9, scale = 2)
    private BigDecimal demandTon;

    // 한국 시각
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "simulation", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<SimulationFacility> facilities = new ArrayList<>();

    public Simulation(String requestKey, String title, LocalDate targetMonth,
                      BigDecimal demandTon, LocalDateTime createdAt) {
        this.requestKey = requestKey;
        this.title = title;
        this.targetMonth = targetMonth;
        this.demandTon = demandTon;
        this.createdAt = createdAt;
    }

    public SimulationFacility addFacility(String code, BigDecimal remainingCapacityTon,
                                          BigDecimal contractRemainingTon, boolean eligible) {
        SimulationFacility facility = new SimulationFacility(
                this, code, remainingCapacityTon, contractRemainingTon, eligible);
        facilities.add(facility);
        return facility;
    }

    public SimulationFacility getFacility(String code) {
        return facilities.stream()
                .filter(facility -> facility.getFacilityCode().equals(code))
                .findFirst()
                .orElseThrow();
    }
}
