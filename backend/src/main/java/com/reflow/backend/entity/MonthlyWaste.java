package com.reflow.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;

// 월별 배출량(톤). 자료가 없는 달은 행이 없다.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MonthlyWaste {

    @Id
    private Long id;

    @JdbcTypeCode(SqlTypes.CHAR)
    private String regionCode;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private WasteType wasteType;

    // 항상 1일
    private LocalDate wasteMonth;

    @Column(precision = 10, scale = 3)
    private BigDecimal amountTon;
}
