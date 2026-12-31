# ReFlow

[![테스트](https://github.com/yhs372610-arch/ReFlow/actions/workflows/test.yml/badge.svg?branch=main)](https://github.com/yhs372610-arch/ReFlow/actions/workflows/test.yml)

구청 청소행정 담당자가 **월별 폐기물 실적 확인 → 다음 달 배출량 예측 → 시설 반입안 비교 → 저장**을 한 화면 흐름에서 할 수 있게 만든 의사결정 지원 웹 서비스입니다. (예측은 부산광역시 영도구 일반쓰레기, 자료 조회는 부산 16개 구·군과 김해시 · 개인 프로젝트 · 2026.12.15 ~ 12.28)

## 핵심 결과

| 항목 | 결과 | 근거 |
|---|---|---|
| 실적 데이터 | 2015-01 ~ 2026-11, 143개월 | [공공데이터포털 영도구 자료](https://www.data.go.kr/data/15053276/fileData.do) |
| 지역 자료 | 부산 16개 구·군과 김해시. 연간 통계 2020 ~ 2024, 월별 자료 1,694행 | [자료 출처](#지역별-자료) |
| 예측 오차(검증 MAE) | 33.09톤. 그 달의 날 수를 입력에 더해 43.54톤에서 줄임 | [학습 코드](ai-server/train_model.py), 2025년 12개월 |
| 예측 오차(테스트 MAE) | 33.47톤. 날 수를 뺀 모델(31.16톤)과 3개월 이동평균(30.84톤)보다 큼 | 같은 코드, 2026-01 ~ 11 |
| 장애·동시성 검증 | 결함 4건 재현 후 수정. 같은 재현 테스트가 5개 실패 → 모두 통과 | [검증 결과](#검증-결과) |
| 동시 요청 | 같은 비교 요청 1,000건(동시 50건)에 모두 200, 응답 본문 1종류 | 로컬 PC 측정 |

## 대표 화면

**운영 대시보드** — 관측값은 실선, 예측값은 점선과 다른 기호로 구분합니다.

![운영 대시보드](docs/images/dashboard.png)

**예측에서 반입안 저장까지** — 예측량에 담당자가 정한 소각 대상 비율을 곱해 요청량을 만들고, 두 안을 비교한 뒤 저장합니다. 85%와 시설 값은 모두 가상입니다.

![예측으로 반입안을 만들어 비교하고 저장하는 과정](docs/images/simulation.gif)

**지역별 자료** — 지역을 고르면 연간 통계와 월별 자료를 보여 줍니다. 월별 일반쓰레기 자료가 없는 지역은 예측할 수 없다고 알립니다.

![김해시의 연간 통계와 월별 음식물 자료](docs/images/regions.png)

**AI 서버 중단과 복구** — AI 서버를 실제로 껐다 켠 화면입니다. Spring Boot를 재시작하지 않아도 다시 조회됩니다.

![AI 서버 중단 후 다시 시도로 복구되는 과정](docs/images/reconnect.gif)

<details>
<summary>모델 정보 화면</summary>

![모델 정보와 비교 모델의 오차, 한계](docs/images/model-info.png)

</details>

## 주요 기능

- **실적 조회**: 기간(6개월·12개월·전체)별 차트와 표. 누락된 달은 0톤으로 바꾸지 않고 선을 끊어 표시합니다.
- **지역별 자료 조회**: 부산 16개 구·군과 김해시의 연간 생활폐기물과 월별 자료를 봅니다. 선택한 지역은 주소에 남아 새로고침해도 유지됩니다.
- **다음 달 예측**: 지난달, 전년 같은 달, 최근 3개월 평균과 예측할 달의 날 수(28~31일)로 한 달 뒤를 예측합니다.
- **데이터 버전 확인**: 실적과 예측에 데이터 파일의 SHA-256을 붙이고, 서로 다르면 예측을 표시하지 않습니다.
- **모델 정보 공개**: 학습 기간, 비교 모델의 오차, 한계를 화면에 그대로 보여 줍니다.
- **예측으로 반입안 만들기**: 일반쓰레기에는 타지 않는 쓰레기도 있어 예측값을 그대로 쓰지 않습니다. 담당자가 소각 대상 비율을 입력하면 요청량을 계산합니다.
- **반입안 비교**: 기존안(시설 A)과 대안(A 다음 B)을 같은 요청량으로 계산하고, 용량 부족·계약 한도 부족·자격 미확인을 구분합니다.
- **반입안 저장과 이력 조회**: 서버가 다시 계산한 결과를 MySQL에 저장하고, 목록과 상세 화면에서 다시 봅니다. 응답을 못 받아 다시 저장해도 한 건만 남습니다.

## 기술 스택

| 영역 | 기술 |
|---|---|
| Backend | Java 21, Spring Boot 4.2.1, Spring MVC(RestClient), Spring Security, Gradle |
| AI Server | Python 3.14, FastAPI, pandas, scikit-learn(Linear Regression) |
| Frontend | React 19, TypeScript, Vite 8, Tailwind CSS 4, Recharts 3 |
| Test | JUnit 5, MockMvc, AssertJ, Node.js test runner, FastAPI TestClient |
| DB | MySQL 8, Spring Data JPA, Flyway |

## 구조와 ERD

```mermaid
flowchart LR
    U[담당자 브라우저] --> R[React 화면]
    R -->|/api| S[Spring Boot]
    S -->|RestClient<br/>연결 3초 · 읽기 5초 제한| F[FastAPI]
    F --> C[(실적 CSV)]
    F --> M[(joblib 모델)]
    S -->|반입안 계산| S
    S -->|반입안 저장·조회<br/>지역 자료 조회| D[(MySQL)]
```

- **Spring Boot**: 입력 검증, 반입안 계산, 보안, AI 서버 오류를 502·503·504로 변환
- **FastAPI**: 실적 조회와 예측. 화면은 이 서버를 직접 호출하지 않습니다.

```mermaid
erDiagram
    simulation ||--|{ simulation_facility : "입력한 시설 A, B"
    simulation_facility ||--|{ simulation_allocation : "안별 배정 결과"
    simulation {
        BIGINT id PK
        CHAR request_key UK "중복 저장 방지"
        VARCHAR title
        DATE target_month
        DECIMAL demand_ton
        DATETIME created_at
    }
    simulation_facility {
        BIGINT id PK
        BIGINT simulation_id FK
        VARCHAR facility_code "A, B"
        DECIMAL remaining_capacity_ton
        DECIMAL contract_remaining_ton
        BOOLEAN eligible
    }
    simulation_allocation {
        BIGINT id PK
        BIGINT facility_id FK
        VARCHAR plan_type "기존안, 대안"
        DECIMAL allocated_ton
        VARCHAR shortage_reason "없으면 NULL"
    }
```

```mermaid
erDiagram
    region ||--o{ annual_waste : "연간 통계"
    region ||--o{ monthly_waste : "월별 자료"
    region {
        CHAR code PK "시군구 행정코드"
        VARCHAR province
        VARCHAR district
    }
    annual_waste {
        BIGINT id PK
        CHAR region_code FK
        INT waste_year
        DECIMAL total_ton
        DECIMAL mixed_ton "혼합배출"
        DECIMAL mixed_burnable_ton
        DECIMAL mixed_nonburnable_ton
        DECIMAL recyclable_ton
        DECIMAL food_ton
        DECIMAL mixed_incinerated_ton
    }
    monthly_waste {
        BIGINT id PK
        CHAR region_code FK
        VARCHAR waste_type "일반, 음식물, 재활용, RFID 음식물"
        DATE waste_month
        DECIMAL amount_ton
    }
```

- 계산 결과도 저장해, 나중에 배정 규칙이 바뀌어도 당시 결과가 유지됩니다.
- 총 배정량과 미배정량은 배정량을 더해 구할 수 있어 저장하지 않습니다.
- 테이블은 [Flyway SQL](backend/src/main/resources/db/migration)로 만들고, 지역 자료도 Flyway가 넣습니다.

대시보드와 예측에 쓰는 영도구 실적은 DB가 아니라 CSV에서 읽습니다.

| 컬럼 | 예시 | 설명 |
|---|---|---|
| province, district | 부산광역시, 영도구 | 지역 |
| date | 2026-11-01 | 월의 첫날 |
| waste_type | 일반쓰레기 | 예측에는 일반쓰레기만 사용 |
| amount_ton | 822.78 | 월 배출량(톤) |

### 지역별 자료

| 자료 | 기간 | 범위 | 출처 |
|---|---|---|---|
| 연간 생활(가정)폐기물 | 2020 ~ 2024 | 17개 지역 | [한국환경공단 전국폐기물통계](https://www.recycling-info.or.kr/sds/ntnProcessIndex.do?menuNo=M130309) |
| 월별 RFID 음식물 | 2017-07 ~ 2024-01 | 17개 지역 | 한국환경공단 [월별](https://www.data.go.kr/data/15065041/fileData.do), [일별](https://www.data.go.kr/data/15127528/fileData.do) |
| 월별 일반·음식물·재활용 | 2014-01 ~ 2026-11(일반은 2015-01부터) | 영도구 | [영도구 자료](https://www.data.go.kr/data/15053276/fileData.do) |

- 2019년 연간 통계는 단위가 톤/일로 달라 넣지 않았습니다.
- RFID 월별 원본은 항목명이 톤이지만 값은 kg이어서, 일별 자료(g)와 대조한 뒤 톤으로 바꿨습니다.
- RFID 자료에 없는 달(2020-02, 2020-08 ~ 12)은 0톤으로 채우지 않습니다.
- 부산 16개 구·군의 합이 원본의 부산 합계와 5년 모두 일치하는지 확인했습니다.
- 자료를 바꿀 때는 [CSV](data/processed/region)를 고치고 `python data/scripts/make_region_sql.py`를 실행합니다. Spring Boot를 다시 시작하면 바뀐 값이 DB에 반영됩니다(CSV에서 지운 행은 DB에 남습니다).

### 예측 모델

선형 회귀에 그 달의 날 수를 더하기 전과 후를, 매달 그 전까지의 실적으로만 다시 학습해 비교했습니다. [`train_model.py`](ai-server/train_model.py)를 실행하면 같은 표가 나옵니다.

| 기간 | 날 수 없음 | 날 수 추가 | 3개월 이동평균 |
|---|---|---|---|
| 2018 ~ 2020 | 59.2톤 | 55.5톤 | 58.4톤 |
| 2021 ~ 2022 | 71.0톤 | 72.6톤 | 68.5톤 |
| 2023 ~ 2026-11 | 45.8톤 | 41.1톤 | 44.9톤 |
| 전체 107개월 | 55.9톤 | **53.0톤** | 54.7톤 |

- 전체 평균은 줄었지만, 날 수를 더한 쪽이 더 정확한 달은 107개월 중 61개월입니다. 차이가 작아 우연일 가능성도 있습니다.
- 실적을 추가하면 `ai-server`에서 `train_model.py`를 다시 실행합니다. 모델과 화면에 보이는 학습 기간·오차가 함께 바뀝니다.

### 지자체 파일 읽기 (만드는 중)

기관마다 모양이 다른 엑셀·CSV를 월별 자료로 바꾸는 기능입니다. 지금은 [파일을 읽고](ai-server/import_table.py) [열 이름 사전으로 역할을 정해](ai-server/import_rules.py) [검사하는](ai-server/import_values.py) 부분까지 있고, API와 화면에는 아직 연결하지 않았습니다. 단위가 없거나 음수, 중복, 아파트별 자료처럼 그대로 저장하면 안 되는 파일은 막습니다.

[시험 파일 30개](ai-server/import_samples)와 정답을 코드보다 먼저 만들었고, 그중 10개는 코드를 고정한 뒤 처음 돌렸습니다.

| 열 이름 사전만 쓴 결과 | 만들면서 쓴 20개 | 마지막 10개 |
|---|---|---|
| 열의 역할을 모두 맞힌 파일 | 19 / 20 | 7 / 10 |
| 월별 값을 끝까지 맞게 읽은 파일 | 12 / 13 | 3 / 5 |
| 막아야 할 파일을 막은 수 | 7 / 7 | 5 / 5 |
| 막지 못하고 읽은 틀린 값 | 0개 | 0개 |
| 막지 않았지만 빠진 값 | 0개 | 24개 |

- 빠진 24개는 `일반폐기물`, `음식폐기물`이 사전에 없어 읽지 않은 값입니다. 읽지 않은 열이 있다는 경고는 나옵니다. 마지막 10개의 결과를 보고 사전을 고치지는 않았습니다.
- 역할을 사람이 바로잡으면 받아도 되는 18개를 모두 정답대로 읽습니다.
- 시험 파일은 직접 만든 것이라 실제 지자체 파일의 정확도를 뜻하지 않습니다.

## 문제 해결

### 1. 서버 오류가 모두 "401 인증 필요"로 바뀜

- **증상**: 본문 형식이 틀리면 415, 서버 내부 오류면 500이어야 하는데 실제 서버는 모두 401을 반환했습니다. MockMvc 테스트는 통과하고 있었습니다.
- **원인**: 톰캣은 오류 응답을 만들 때 요청을 `/error`로 다시 넘깁니다. Spring Security가 이 내부 이동에도 인증을 요구했습니다. MockMvc는 이 과정을 실행하지 않아 찾지 못했습니다.
- **해결**: 내부 오류 이동(`DispatcherType.ERROR`)만 허용했습니다. 밖에서 `/error`를 직접 부르면 여전히 401입니다. 실제 톰캣을 띄우는 테스트를 추가했습니다.
- **결과**: 415·406이 그대로 전달되고, 보호된 경로의 401과 CSRF 403은 유지됩니다.

### 2. 데이터 교체 중 수치와 버전이 어긋남

- **증상**: 데이터 파일을 계속 교체하며 500번 조회하자, 정상 응답 490건 중 4건에서 실적은 이전 파일, 버전 해시는 새 파일의 것이었습니다.
- **원인**: 수치를 읽을 때와 해시를 계산할 때 파일을 따로 두 번 읽었습니다.
- **해결**: 파일을 한 번만 읽고, 그 바이트로 수치와 해시를 모두 만들었습니다.
- **결과**: 같은 시험에서 불일치 0건(정상 응답 490건). 교체 순간을 고정한 테스트도 실패에서 통과로 바뀌었습니다.

### 3. AI 서버가 응답 도중 멈추면 원인을 잘못 알림

- **증상**: 응답이 시작되지 않으면 504(시간 초과)인데, 본문을 보내다 멈추면 502(잘못된 응답)로 표시됐습니다.
- **원인**: 본문을 읽다가 난 시간 초과는 `ResourceAccessException`이 아닌 다른 예외로 감싸여, 시간 초과 검사를 지나쳤습니다.
- **해결**: 예외의 원인을 끝까지 따라가 `SocketTimeoutException`이 있으면 504로 처리했습니다.
- **결과**: 두 경우 모두 504. 연결 거부 503, 전송 중 끊김 502는 그대로 구분됩니다.

### 4. `0e-999999999` 입력으로 서버 내부 오류

- **증상**: 값은 0톤이지만 지수가 매우 큰 숫자를 보내면 500 오류가 났습니다.
- **원인**: 값 검증은 통과했지만 `BigDecimal` 뺄셈이 자릿수를 맞추다 `ArithmeticException`을 냈습니다.
- **해결**: 계산 전에 0은 모두 `BigDecimal.ZERO`로 바꿨습니다.
- **결과**: 200과 올바른 계산 결과(미배정 100톤)를 반환합니다.

## API

| Method | 경로 | 설명 |
|---|---|---|
| GET | `/api/health` | Spring Boot 상태 |
| GET | `/api/waste/history` | 월별 실적과 데이터 버전 |
| GET | `/api/predict/next` | 다음 달 예측 |
| GET | `/api/model/info` | 학습 기간, 비교 모델 오차, 한계 |
| GET | `/api/regions` | 지역 목록 |
| GET | `/api/regions/{code}` | 한 지역의 연간 통계와 월별 자료 |
| POST | `/api/simulations/compare` | 기존안과 대안 비교. CSRF 토큰 필요 |
| POST | `/api/simulations` | 다시 계산해 저장. 새로 저장하면 201, 이미 저장된 같은 요청이면 200. CSRF 토큰 필요 |
| GET | `/api/simulations?page=0&size=20` | 저장한 반입안 목록(최근 순) |
| GET | `/api/simulations/{id}` | 입력 조건과 저장 당시 결과 |

| 상태 | 의미 |
|---|---|
| 400 | 음수, 빈 값, 소수점 셋째 자리 이상 등 잘못된 입력 |
| 401 / 403 | 허용하지 않은 경로 / CSRF 토큰 없음·불일치 |
| 404 / 409 | 저장된 반입안이나 지역 없음 / 같은 요청 키로 다른 내용 저장 |
| 502 / 503 / 504 | AI 서버의 오류 응답 / AI 서버나 DB 연결 실패 / AI 서버 시간 초과 |

<details>
<summary>반입안 비교 요청 예시</summary>

```json
{
  "demand_ton": 100,
  "facility_a": { "remaining_capacity_ton": 80, "contract_remaining_ton": 80, "eligible": true },
  "facility_b": { "remaining_capacity_ton": 30, "contract_remaining_ton": 10, "eligible": true }
}
```

기존안은 80톤 배정·20톤 미배정, 대안은 90톤 배정·10톤 미배정입니다.

저장할 때는 `"request_key": "UUID"`, `"title": "12월 기본안"`, `"target_month": "2026-12"`를 더해 `/api/simulations`로 보냅니다.

</details>

## 실행 방법

준비: JDK 21, Python 3.14, Node.js(26에서 확인), MySQL 8. Windows PowerShell 기준입니다. Windows에서는 경로가 길면 빌드가 실패하므로 `C:\dev`처럼 짧은 폴더에 클론하세요.

```powershell
git clone https://github.com/yhs372610-arch/ReFlow.git
cd ReFlow
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
```

터미널 3개에서 순서대로 실행합니다.

```powershell
# 1) AI 서버
cd ai-server
..\.venv\Scripts\python.exe -m uvicorn main:app --host 127.0.0.1 --port 8000
```

```powershell
# 2) Spring Boot. 처음 실행하면 DB_URL의 DB에 테이블을 만듭니다. 비어 있는 DB를 지정하세요.
cd backend
$env:DB_USERNAME = "계정"
$env:DB_PASSWORD = "비밀번호"
$env:DB_URL = "jdbc:mysql://localhost:3306/reflow_demo?createDatabaseIfNotExist=true&serverTimezone=Asia/Seoul&characterEncoding=UTF-8"
.\gradlew.bat bootRun
```

```powershell
# 3) 화면: http://127.0.0.1:5173
cd frontend
npm ci
npm run dev
```

테스트(DB 테스트는 `TEST_DB_URL`이 있을 때만 실행하며, 테스트 데이터가 남으므로 전용 DB를 지정합니다):

```powershell
$env:TEST_DB_URL = "jdbc:mysql://localhost:3306/reflow_test?createDatabaseIfNotExist=true&serverTimezone=Asia/Seoul&characterEncoding=UTF-8"
cd backend; .\gradlew.bat test
cd ..\frontend; npm test; npm run lint; npm run build
cd ..\ai-server; $env:PYTHONUTF8 = "1"
..\.venv\Scripts\python.exe test_api.py
..\.venv\Scripts\python.exe test_predict_next.py
..\.venv\Scripts\python.exe test_data_version.py
..\.venv\Scripts\python.exe test_train_model.py
..\.venv\Scripts\python.exe test_import.py
```

`TEST_DB_URL`이 없으면 DB 연결 테스트만 건너뛰고 나머지는 실행합니다.

PR을 올리거나 main에 머지하면 [GitHub Actions](.github/workflows/test.yml)가 같은 테스트를 새 MySQL과 함께 실행합니다. 이때는 건너뛴 테스트가 하나라도 있으면 실패합니다.

## 검증 결과

2026-12-31, Windows 10 로컬 PC에서 기존 DB와 분리한 시연용 MySQL로 실행했습니다.

| 검증 | 수정 전 | 수정 후 |
|---|---|---|
| 잘못된 본문 형식(실제 톰캣) | 401 | 415 |
| 지원하지 않는 응답 형식 | 401 | 406 |
| 지수 표기 0톤 입력 | 401(내부에서는 500) | 200 |
| AI 서버가 본문 도중 멈춤 | 502 | 504 |
| 데이터 교체 중 수치·버전 불일치 | 4건 / 490건 | 0건 / 490건 |

| 전체 테스트 | 결과 |
|---|---|
| Backend (JUnit) | 61개 통과(MySQL 연결 테스트 24개 포함) |
| Frontend (Node test) | 20개 통과, lint·build 통과 |
| AI Server (스크립트) | 5개 통과 |

| 추가 확인 | 결과 |
|---|---|
| AI 서버 중단 → 재시작 | 503 표시 후 Spring Boot 재시작 없이 복구 |
| 비교·저장 버튼 더블클릭 | 요청 1번만 전송 |
| 저장 응답 유실 후 화면에서 다시 저장 | 같은 키로 전송, 1건만 저장 |
| 같은 비교 요청 1,000건, 동시 50건 | 모두 200, 본문 1종류, p95 39ms |
| 예측 조회 1,000건, 동시 50건 | 모두 200, p95 385ms |
| 같은 키로 저장 20건 동시 요청 | 1건만 저장(201 1번, 200 19번) |
| 저장 도중 실패 | 반입안과 시설 모두 저장되지 않음 |
| 반입안 목록 조회 | 건수와 관계없이 쿼리 4번 |
| 저장 후 Spring Boot 재시작 | 저장한 내용 유지 |
| MySQL 중단 → 재시작 | 약 5초 뒤 503, 비교 기능은 계속 동작, Spring Boot 재시작 없이 복구 |
| 지역 자료를 일부러 바꾸거나 지운 뒤 다시 넣기 | 원래 값과 행 수로 복구 |
| 17개 지역 화면 | 모두 표시, 콘솔 오류 없음 |
| 화면 너비 390·768·1440px | 가로 넘침 없음 |

응답 시간은 같은 PC에서 한 번 측정한 값이며 운영 성능을 뜻하지 않습니다.

## 한계

- **로그인과 권한이 없습니다.** 누구나 반입안을 저장하고 볼 수 있어 로컬 시연용으로만 사용하며, 인증을 넣기 전에는 배포하지 않습니다.
- **예측은 영도구만 됩니다.** 다른 지역은 월별 일반쓰레기 자료를 찾지 못했습니다.
- **예측 모델의 우위가 크지 않습니다.** 2026년 테스트에서는 3개월 이동평균보다 오차가 2.63톤 컸습니다. 날 수는 2026년까지의 결과를 본 뒤 고른 입력값이라 새로 나오는 달로 더 확인해야 합니다. 날씨·인구·행사 같은 외부 요인도 쓰지 않습니다.
- 반입안 비교는 시설 2곳을 정해진 순서로 채우는 계산이며 최적화가 아닙니다. 시설 값은 모두 가상입니다.
- 저장한 반입안을 수정하거나 삭제하는 기능이 없습니다.
- 예측량과 소각 대상 비율은 기본 제목에만 적히고 DB 컬럼으로는 저장되지 않습니다. 제목을 바꾸면 근거가 남지 않습니다.
- 연간 통계의 2020년 부산 합계는 2021년보다 46% 많은데 이유를 확인하지 못했습니다. 영도구 일반쓰레기 2016-08(1,791.8톤)도 앞뒤 달의 약 두 배이지만 원본 값을 그대로 두었습니다.
- 데이터 연속성은 최근 12개월만 검사합니다. 더 오래된 구간의 중복·음수는 걸러내지 못합니다.
- 실적 데이터는 자동으로 갱신되지 않습니다. Windows에서 조회 중 파일을 교체하면 파일 잠금으로 조회가 실패할 수 있습니다.
- AI 서버가 본문 도중 멈추면 504 응답까지 약 7초가 걸렸습니다(읽기 제한은 5초). 원인은 아직 확정하지 못했습니다.
- 실제 담당자의 사용성 평가나 업무 시간 절감 효과는 측정하지 않았습니다.
