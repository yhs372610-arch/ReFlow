# ReFlow 개발 작업 목록

기준: PRD v0.4 초안(2026-12-28 FR-08 추가) / 최종 갱신 2026-12-28. T0~T3a 완료, 다음 단계는 D1이며 각 단계는 별도 승인 후 진행한다.

| ID | 단계 | 상태 및 완료 조건 |
|---|---|---|
| T0 | 기존 데이터 및 AI 서버 | 데이터·모델 및 주요 API 구현 확인, GitHub Push 확인. 현재 스냅샷 보호 |
| T1 | FastAPI 전체 회귀 테스트 | 완료(2026-12-21 실행 확인). Python 3.14.3 .venv에서 test_api.py 7개 항목 및 test_predict_next.py 모두 통과(종료 코드 0). 정상 200·음수 422·누락 월 500·예측 828.53톤·142개월·해시 일치·모델 정보 및 정수 타입 확인. requirements.txt에 누락된 httpx2·httpcore2·truststore 추가 후 새 가상환경 설치·재실행도 통과 |
| T2 | Spring Boot 초기화 및 AI 연동 | 완료(2026-12-21 실행 확인). JDK 21, Spring Boot 4.2.1, Gradle 9.9.4 Wrapper(Groovy), webmvc·Lombok. 사용자 결정으로 MySQL·JPA·Security는 의존성+최소 설정만 포함(DB 접속은 환경변수, ddl-auto=none, Entity 없음, /api/health·/api/predict/next만 허용·나머지 401, CSRF 유지, 기본 임시 계정 비활성화). RestClient로 FastAPI 호출. gradlew test 11개 통과(DB 연결 contextLoads 포함). 실제 실행: /api/health 200, /api/predict/next 200·828.53톤·FastAPI와 필드·값 동일, FastAPI 중지 시 503. 오류 매핑 AI 오류 응답 502·타임아웃 504는 Mock 테스트로만 확인. 회원·로그인·React는 미구현 |
| T3a | 실적·모델 정보 Java 연동 | 완료(2026-12-22 실행 확인). /api/waste/history, /api/model/info 구현(WasteHistoryResponse·ModelInfoResponse DTO, 공통 오류 처리 callAiServer). gradlew test 18개 통과. 실제 실행: 세 API 모두 Spring 응답과 FastAPI 응답의 전체 JSON(중첩 구조·값·정수 타입) 동일, 142개월·828.81톤, history와 predict의 data_version·observed_through 일치, FastAPI 중지 시 두 API 503. 미완료: 서버 측 해시 불일치 감지 로직은 없음(PRD 보완 항목) |
| D1 | 프론트엔드 설계 승인 관문 | BENCHMARK.md 1차 11개 참고 사례에서 출발, 15~20개 목표 추가 조사·공개 화면 근거 수집, DESIGN.md 토큰·와이어프레임 검토 및 사용자 승인. T3b 전 필수 |
| T3b | React 실적·예측 핵심 화면 | D1 승인 이후 로컬 연결. 실제/예측 구분, 로딩·오류 상태, 반응형·접근성·브라우저 검수 |
| T4 | 가상 반입안 비교 | PRD의 100톤 A/B 네 가지 수락 테스트 및 미배정 사유. 로컬 핵심 MVP 완료 |
| R1 | RAG 설계 및 문서 수집 (FR-08) | 미착수. T4 이후. 대상 문서 목록·출처·이용 조건 확인, LLM·임베딩·저장 방식 비교와 비용 확인, 평가 질문 세트 및 합격 기준 작성, 사용자 승인 |
| R2 | RAG 문서 검색 | 미착수. R1 승인 이후. 문서 분할·색인·검색 구현, 평가 질문으로 검색 적중 여부 확인. LLM 없이 검증 |
| R3 | RAG 답변 생성 및 Java 연동 | 미착수. R2 이후. 출처가 포함된 답변, 근거 없음 안내, LLM 오류·시간 초과 처리, Spring Boot API 연동. 기존 API 회귀 테스트 통과 |
| R4 | RAG 화면 및 평가 | 미착수. R3 이후. 질문·답변·출처 화면(디자인 승인 필요), 평가 세트 전체 결과와 한계 기록 |
| T5 | MySQL/JPA 및 계정·기관 설계 | 보안 요구 승인 후. 기관·회원 테이블, 계정 상태 및 역할, 기존 AI 계약 유지 |
| T6 | Spring Security 및 승인제 | 보안 요구 승인 후. 세션, 가입 신청, 관리자 승인, 역할·기관 검사, CSRF, 만료·정지·로그아웃 테스트 |
| T7 | 인증 및 관리자 화면 연결 | 로그인·신청·승인 UI, 실제 업무 API 보호 테스트. 브라우저 우회 접근도 차단 |
| T8 | 통합 검증 및 배포 | README, 실행 재현, 데이터·모델 한계, 데모 시나리오, 보안 및 배포 점검. 인증 미완성 시 공개하지 않음 |

T3a~T7 순서는 일정과 사용자 승인에 따라 재검토할 수 있으나 핵심 데모를 미루지 않고 공개 배포 전 보안을 완료한다. D1은 모든 제품 UI 구현 전에 통과한다. 디자인 조사·승인은 T1과 병행 검토할 수 있으나 Claude Code는 별도 승인 없이는 다음 작업을 실행하지 않는다. T1 전체 통과는 2026-12-21 기존 .venv에서 실제 실행으로 확인했다. 이전 정상 Swagger 결과나 파일 존재만으로 이후 테스트 통과를 주장하지 않는다.

## T1 실행 지침

ReFlow 최상위 폴더에서 기존 가상환경과 requirements.txt를 확인하고 `ai-server`로 이동한다. Windows의 예:

```powershell
cd ai-server
..\.venv\Scripts\python.exe test_api.py
..\.venv\Scripts\python.exe test_predict_next.py
```

가상환경이 없다면 먼저 같은 Python 버전으로 구성한다. 라이브러리 누락 및 인코딩 문제가 있으면 원인과 필요한 조치를 보고한다. 데이터·모델·API 계약의 변경은 금지한다. 이번 단계에서는 파일 수정 없이 검증 및 개선 계획만 보고한다.
