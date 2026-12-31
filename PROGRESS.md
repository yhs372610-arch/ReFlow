# ReFlow 작업 진행 기록

- 최종 갱신: 2026-12-28
- 기준 문서: PRD.md(v0.4 초안), CLAUDE.md, TASKS.md, BENCHMARK.md, DESIGN.md
- 단계별 공식 상태는 TASKS.md에 기록하고, 이 파일에는 작업 경과·결정 사항·다음 할 일을 정리한다.
- 아래 "확인"은 모두 실제 실행으로 확인한 것이다. 실행하지 않은 항목은 "미확인"으로 적는다.

## 1. 현재 진행 상황 요약

| 단계 | 상태 | 비고 |
|---|---|---|
| T0 기존 데이터·AI 서버 | 완료(기존) | 데이터·모델·FastAPI 5개 API, GitHub 최초 Push |
| T1 FastAPI 전체 회귀 테스트 | 완료 (2026-12-21) | test_api.py 7개 항목 + test_predict_next.py 통과 |
| T2 Spring Boot 초기화 및 AI 연동 | 완료 (2026-12-21) | /api/health, /api/predict/next |
| T3a 실적·모델 정보 Java 연동 | 완료 (2026-12-22) | /api/waste/history, /api/model/info |
| D1 디자인 승인 관문 | 완료 (2026-12-28 승인) | 조사 19개, 색상·대시보드·반입안 비교 와이어프레임 확정 |
| T3b React 실적·예측 화면 | 완료 (2026-12-28) | frontend/ 대시보드, 실제 브라우저 검수 |
| T4 가상 반입안 비교 | 완료 (2026-12-28) | 비교 API와 화면. FR-01~04 로컬 핵심 MVP 동작 |
| T5 ~ T8 | 미착수 | 각 단계 별도 승인 필요 |
| M1 ~ M4 데이터 갱신·모델 교체 자동화 | 미착수 | 2026-12-28 추가(PRD FR-09). T4 이후, 별도 승인 필요 |
| R1 ~ R4 RAG 문서 질의응답 | 미착수 | 2026-12-28 추가(PRD FR-08). M1~M4 이후, 별도 승인 필요 |

**Git 상태:** T1~T3a 작업은 `feature/t1-t3a-backend` 브랜치에서 PR #1로 main에 병합됨(2026-12-28, 11a048a). D1은 PR #2로 main에 병합됨. T3b는 `feature/t3b-dashboard` 브랜치(PR #3), T4는 여기서 이어진 `feature/t4-simulation` 브랜치에서 진행.

## 2. 단계별 작업 내용

### T1 — FastAPI 회귀 테스트
- 기존 .venv(Python 3.14.3)에서 두 테스트 스크립트 통과(종료 코드 0).
- 확인: 정상 200, 음수 422, 누락 월 500 및 메시지, 예측 2026-11 828.53톤, 142개월, 마지막 실적 828.81톤, 실적·예측 해시 일치, 모델 정보 및 sample_count 정수 타입.
- `requirements.txt`에 누락된 `httpcore2`, `httpx2`, `truststore` 추가(테스트 도구 TestClient가 httpx2를 사용). 새 가상환경에 설치 후 재실행해도 통과.

### T2 — Spring Boot 초기화 및 AI 연동
- JDK 21(Temurin), Spring Boot 4.2.1, Gradle 9.9.4 Wrapper(Groovy), 패키지 `com.reflow.backend`.
- 의존성: webmvc, Lombok, data-jpa, security, mysql-connector-j.
- **사용자 결정**: MySQL·JPA·Security는 의존성 + 최소 설정만 포함. 회원·로그인 기능은 T5·T6.
  - DB 접속 정보는 환경변수(`DB_USERNAME`, `DB_PASSWORD`, 선택 `DB_URL`). 기본 DB `reflow`(없으면 자동 생성).
  - `ddl-auto=none`, Entity 없음.
  - Security: 허용한 GET API 외에는 401, CSRF 보호 유지, 기본 임시 계정·비밀번호 로그 비활성화.
- FastAPI 호출: RestClient(연결 3초, 응답 5초 제한).
- 오류 변환: AI 서버 오류 응답 → 502, 연결 실패 → 503, 대기 시간 초과 → 504.

### T3a — 실적·모델 정보 Java 연동
- `WasteHistoryResponse`, `ModelInfoResponse` DTO 추가. 기존 FastAPI JSON 필드명(snake_case)과 중첩 구조 보존.
- 세 API가 공통 메서드 `callAiServer`로 오류를 처리.
- 실제 실행 비교: 세 API 모두 Spring 응답과 FastAPI 응답의 전체 JSON이 동일. FastAPI 중지 시 503.

### D1 — 디자인 조사 및 와이어프레임 (2026-12-28 승인)
- BENCHMARK.md: 참고 사례 11개 → 19개. 추가 8개 중 4개는 공개 화면을 직접 관찰, 나머지는 문서로만 확인.
- DESIGN.md: 색상 대비 계산과 보정 2건, 대시보드·반입안 비교 와이어프레임, 화면 상태, RAG 화면 초안 추가.
- 인증·관리자 화면은 FR-05~07 승인 전이라 제외. 제품 코드는 작성하지 않음.

### T3b — React 실적·예측 화면
- 호출 흐름: DashboardPage → useApi → getJson → Vite 프록시(/api) → Spring Boot → FastAPI.
- 파일 역할: `pages/`(화면), `components/`(카드·차트·표·오류), `hooks/useApi.ts`(로딩·성공·실패 상태), `api/`(호출·오류 문구), `utils/dashboard.ts`(표시용 계산), `types/api.ts`(응답 형식).
- Recharts(MIT) 사용. 글꼴은 별도 설치 없이 시스템 한글 글꼴 사용(Pretendard 미도입).
- 개발 서버는 로컬(127.0.0.1)에서만 접속 가능.
- 빌드 시 JS 파일이 500KB를 넘는다는 경고가 있음(641KB, 압축 188KB). 동작에는 영향 없으며 T8에서 검토.

### T4 — 가상 반입안 비교
- 호출 흐름: SimulationPage → postJson(CSRF 토큰 첨부) → SimulationController → SimulationService(검증·배정 계산) → JSON 응답. DB와 AI 서버는 사용하지 않음.
- 소수 계산이 정확하도록 톤 값은 `BigDecimal` 사용. 입력은 0~1,000,000톤, 소수점 둘째 자리까지.
- 미배정 사유는 관련 시설을 모두 표시. 잔여용량과 계약 잔여가 같으면 두 사유를 함께 표시(와이어프레임 예시는 한 가지만 표시했음).
- CSRF: `csrf.spa()`로 토큰을 쿠키로 전달. Spring 내장 403 처리기는 `sendError()` 때문에 실제 서버에서 401로 바뀌어, 상태만 직접 지정하도록 수정.
- 화면 이동에 react-router(MIT) 추가. 비교 API는 로그인 도입(T6) 전까지 임시 허용.

### 테스트 현황
- 2026-12-28: `gradlew test` 30개 통과(DB 연결 contextLoads 1, Controller·보안 10, Service 19), 화면 테스트 13개 통과. FastAPI 테스트 스크립트 2개는 오타 수정 직후 통과(이후 AI 서버 변경 없음). FastAPI·Spring Boot·React를 함께 띄워 실제 브라우저에서 확인.
- Mock 테스트로만 확인: AI 서버 오류 응답 502, 대기 시간 초과 504(실제 서버 상황으로는 미재현).

## 3. 백엔드 구조 (`backend/src/main/java/com/reflow/backend/`)

```
config/      AiServerConfig(RestClient), SecurityConfig(최소 보안 설정)
controller/  HealthController, PredictController, WasteController, ModelInfoController, SimulationController
service/     AiServerService(FastAPI 호출 + 오류 변환), SimulationService(반입안 비교 계산)
dto/         PredictNextResponse, WasteHistoryResponse, ModelInfoResponse, SimulationRequest, SimulationResponse, ErrorResponse
exception/   AiServerException, InvalidSimulationException, GlobalExceptionHandler
```

호출 흐름: 클라이언트 → Controller → AiServerService → RestClient → FastAPI → DTO → JSON 응답

## 4. 실행 방법 (재현 명령어)

사전 준비: Windows 사용자 환경변수에 `DB_USERNAME`, `DB_PASSWORD` 설정(설정 완료). MySQL80 서비스 실행.
IntelliJ에서는 `backend` 폴더를 열고, 환경변수를 새로 설정했다면 IntelliJ를 다시 시작한다.

```powershell
# 1) FastAPI 회귀 테스트 (ReFlow 최상위 폴더 기준)
cd ai-server
..\.venv\Scripts\python.exe test_api.py
..\.venv\Scripts\python.exe test_predict_next.py

# 2) FastAPI 서버 실행 (Spring보다 먼저)
..\.venv\Scripts\python.exe -m uvicorn main:app --host 127.0.0.1 --port 8000

# 3) Spring Boot 테스트 / 실행 (새 터미널, backend 폴더)
cd backend
.\gradlew.bat test
.\gradlew.bat bootRun
```

```powershell
# 4) React 화면 (새 터미널, frontend 폴더). 처음 한 번은 npm install 먼저
cd frontend
npm run dev      # http://127.0.0.1:5173
npm test
```

확인 주소(Spring, 8080): `/api/health`, `/api/predict/next`, `/api/waste/history`, `/api/model/info`

## 5. 알려진 문제 및 보완 후보 (수정은 별도 승인 필요)

- ~~FastAPI `/model/info` 한계 문구 오타 "비만영"~~ — "미반영"으로 수정(2026-12-28 사용자 승인). 필드명과 수치는 그대로.
- FastAPI `main.py`: 중복·미사용 import, 주석 들여쓰기 어긋남, history·model info에 response_model 없음.
- 실적 검증이 최근 12개월만 대상. 전체 기간 품질 검증과 데이터-해시 동시성은 PRD 보완 항목.
- 서버 측 실적·예측 해시 불일치 감지 로직 없음(테스트로 일치만 확인).
- 비교 모델명: PRD "Moving Average (3개월)" / 코드 "Moving Average".
- `requirements.txt`에 서버용과 노트북용 패키지가 섞여 있음(분리 검토).
- FastAPI 테스트가 스크립트 형식이라 첫 실패 이후 항목이 실행되지 않음(pytest 전환 검토).
- Spring 응답 필드 순서가 알파벳순(Jackson 3 기본 동작). 필드명·값은 동일하여 계약 영향 없음.
- README 없음(핵심 데모 완료 조건).

## 6. 앞으로의 작업 계획

각 단계는 시작 전에 범위·변경 파일·테스트 계획을 보고하고 승인 후 진행한다.

1. ~~main 병합~~ — 완료(PR #1, 2026-12-28).
2. ~~D1 디자인 승인 관문~~ — 완료(2026-12-28 사용자 승인).
3. ~~T3b React 실적·예측 화면~~ — 완료(2026-12-28).
4. ~~T4 가상 반입안 비교~~ — 완료(2026-12-28).
5. **M1~M4 데이터 갱신·모델 교체 자동화** — 신규 실적이 3개월치 쌓이면 갱신·비교, MAE가 5% 이상 낮아지면 교체(사용자 결정). 공공데이터포털 API 인증키 발급은 M1을 시작할 때 진행. 전처리·학습 코드는 사용자가 작성.
6. **R1~R4 RAG 문서 질의응답** — 설계·문서 수집, 검색, 답변 생성·Java 연동, 화면·평가 순서. LLM·임베딩 모델·저장 방식·비용 한도는 R1에서 비교 후 승인.
7. **T5 MySQL/JPA 계정·기관 설계** — 기관·회원 테이블, 계정 상태(PENDING/ACTIVE 등)와 역할.
8. **T6 Spring Security 승인제** — 세션 로그인, 가입 신청, 관리자 승인, 현재 임시 허용 중인 업무 API를 인증 사용자 전용으로 변경(SecurityConfig의 TODO), CSRF·만료·정지·로그아웃 테스트.
9. **T7 인증·관리자 화면** — 로그인·신청·승인 UI, 우회 접근 차단 테스트.
10. **T8 통합 검증 및 배포** — README, 실행 재현, 데이터·모델 한계, 보안 점검. 인증 미완성 시 공개 배포 금지.

## 7. 다음 작업 시작 시 체크리스트

- [ ] `git status`로 미commit 변경 확인
- [ ] MySQL80 서비스 실행 확인
- [ ] `.\gradlew.bat test` 및 FastAPI 테스트 재실행으로 현재 상태 확인
- [ ] 다음 단계(M1 또는 R1) 범위·변경 파일·테스트 계획 보고 후 승인받고 시작
