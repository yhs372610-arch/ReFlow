package com.reflow.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

// 저장 당시의 시설별 배정 결과
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SimulationAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private SimulationFacility facility;

    // Hibernate는 MySQL에서 enum을 ENUM 타입으로 보므로, 테이블과 같은 VARCHAR로 지정한다.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private PlanType planType;

    @Column(precision = 9, scale = 2)
    private BigDecimal allocatedTon;

    // 미배정 물량이 없으면 null
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private ShortageReason shortageReason;

    SimulationAllocation(SimulationFacility facility, PlanType planType,
                         BigDecimal allocatedTon, ShortageReason shortageReason) {
        this.facility = facility;
        this.planType = planType;
        this.allocatedTon = allocatedTon;
        this.shortageReason = shortageReason;
    }
}
