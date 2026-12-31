package com.reflow.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

// 전국폐기물통계의 연간 생활(가정)폐기물 발생량(톤/년)
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AnnualWaste {

    @Id
    private Long id;

    @JdbcTypeCode(SqlTypes.CHAR)
    private String regionCode;

    private int wasteYear;

    @Column(precision = 10, scale = 1)
    private BigDecimal totalTon;

    @Column(precision = 10, scale = 1)
    private BigDecimal mixedTon;

    @Column(precision = 10, scale = 1)
    private BigDecimal mixedBurnableTon;

    @Column(precision = 10, scale = 1)
    private BigDecimal mixedNonburnableTon;

    @Column(precision = 10, scale = 1)
    private BigDecimal recyclableTon;

    @Column(precision = 10, scale = 1)
    private BigDecimal foodTon;

    @Column(precision = 10, scale = 1)
    private BigDecimal mixedIncineratedTon;
}
