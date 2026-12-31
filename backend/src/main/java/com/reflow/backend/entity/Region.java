package com.reflow.backend.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// 시·군·구. 자료는 Flyway(R__region_data.sql)로만 넣고 코드에서는 조회만 한다.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Region {

    // 시군구 행정코드. 예: 영도구 26200
    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    private String code;

    private String province;

    private String district;
}
