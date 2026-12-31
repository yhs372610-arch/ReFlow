-- 저장한 반입안 비교 1건
CREATE TABLE simulation (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    request_key  CHAR(36)      NOT NULL,              -- 저장 버튼 중복 클릭 방지용 UUID
    title        VARCHAR(100)  NOT NULL,
    target_month DATE          NOT NULL,              -- 계획 대상 월(항상 1일)
    demand_ton   DECIMAL(9, 2) NOT NULL,
    created_at   DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_simulation_request_key UNIQUE (request_key),
    CONSTRAINT ck_simulation_demand CHECK (demand_ton BETWEEN 0 AND 1000000),
    CONSTRAINT ck_simulation_month CHECK (DAY(target_month) = 1)
) DEFAULT CHARSET = utf8mb4;

-- 비교할 때 입력한 시설 조건
CREATE TABLE simulation_facility (
    id                     BIGINT        NOT NULL AUTO_INCREMENT,
    simulation_id          BIGINT        NOT NULL,
    facility_code          VARCHAR(10)   NOT NULL,    -- A, B
    remaining_capacity_ton DECIMAL(9, 2) NOT NULL,
    contract_remaining_ton DECIMAL(9, 2) NOT NULL,
    eligible               BOOLEAN       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_facility_simulation_code UNIQUE (simulation_id, facility_code),
    CONSTRAINT fk_facility_simulation FOREIGN KEY (simulation_id) REFERENCES simulation (id),
    CONSTRAINT ck_facility_capacity CHECK (remaining_capacity_ton BETWEEN 0 AND 1000000),
    CONSTRAINT ck_facility_contract CHECK (contract_remaining_ton BETWEEN 0 AND 1000000)
) DEFAULT CHARSET = utf8mb4;

-- 저장 당시의 계산 결과. 기존안은 A 1행, 대안은 A와 B 2행
CREATE TABLE simulation_allocation (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    facility_id     BIGINT        NOT NULL,
    plan_type       VARCHAR(20)   NOT NULL,           -- BASELINE, ALTERNATIVE
    allocated_ton   DECIMAL(9, 2) NOT NULL,
    shortage_reason VARCHAR(40)   NULL,               -- 미배정이 없으면 NULL
    PRIMARY KEY (id),
    CONSTRAINT uk_allocation_facility_plan UNIQUE (facility_id, plan_type),
    CONSTRAINT fk_allocation_facility FOREIGN KEY (facility_id) REFERENCES simulation_facility (id),
    CONSTRAINT ck_allocation_plan CHECK (plan_type IN ('BASELINE', 'ALTERNATIVE')),
    CONSTRAINT ck_allocation_ton CHECK (allocated_ton BETWEEN 0 AND 1000000),
    CONSTRAINT ck_allocation_reason CHECK (shortage_reason IN
        ('NOT_ELIGIBLE', 'CAPACITY_SHORTAGE', 'CONTRACT_SHORTAGE', 'CAPACITY_AND_CONTRACT_SHORTAGE'))
) DEFAULT CHARSET = utf8mb4;
