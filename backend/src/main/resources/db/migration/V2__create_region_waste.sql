-- 부산 16개 구·군과 김해시
CREATE TABLE region (
    code     CHAR(5)     NOT NULL,                    -- 시군구 행정코드
    province VARCHAR(20) NOT NULL,
    district VARCHAR(20) NOT NULL,
    PRIMARY KEY (code)
) DEFAULT CHARSET = utf8mb4;

-- 전국폐기물통계의 연간 생활(가정)폐기물 발생량(톤/년)
CREATE TABLE annual_waste (
    id                    BIGINT         NOT NULL AUTO_INCREMENT,
    region_code           CHAR(5)        NOT NULL,
    waste_year            INT            NOT NULL,
    total_ton             DECIMAL(10, 1) NOT NULL,    -- 혼합배출 + 재활용 + 음식물
    mixed_ton             DECIMAL(10, 1) NOT NULL,    -- 종량제봉투 등 혼합배출
    mixed_burnable_ton    DECIMAL(10, 1) NOT NULL,
    mixed_nonburnable_ton DECIMAL(10, 1) NOT NULL,
    recyclable_ton        DECIMAL(10, 1) NOT NULL,
    food_ton              DECIMAL(10, 1) NOT NULL,
    mixed_incinerated_ton DECIMAL(10, 1) NOT NULL,    -- 혼합배출 가운데 소각한 양
    PRIMARY KEY (id),
    CONSTRAINT uk_annual_region_year UNIQUE (region_code, waste_year),
    CONSTRAINT fk_annual_region FOREIGN KEY (region_code) REFERENCES region (code)
) DEFAULT CHARSET = utf8mb4;

-- 월별 배출량. 자료가 없는 달은 0톤이 아니라 행을 만들지 않는다.
CREATE TABLE monthly_waste (
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    region_code CHAR(5)        NOT NULL,
    waste_type  VARCHAR(20)    NOT NULL,              -- FOOD_RFID는 전체 음식물이 아니라 RFID 종량기로 잰 양
    waste_month DATE           NOT NULL,              -- 항상 1일
    amount_ton  DECIMAL(10, 3) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_monthly_region_type_month UNIQUE (region_code, waste_type, waste_month),
    CONSTRAINT fk_monthly_region FOREIGN KEY (region_code) REFERENCES region (code),
    CONSTRAINT ck_monthly_type CHECK (waste_type IN ('GENERAL', 'FOOD', 'RECYCLABLE', 'FOOD_RFID')),
    CONSTRAINT ck_monthly_month CHECK (DAY(waste_month) = 1),
    CONSTRAINT ck_monthly_amount CHECK (amount_ton >= 0)
) DEFAULT CHARSET = utf8mb4;
