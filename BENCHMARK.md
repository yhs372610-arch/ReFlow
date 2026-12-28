# ReFlow — 디자인 벤치마킹 기록

- 버전: v0.4 초안 / 확인일: 1차 2026-12-15, 추가 2026-12-28
- 상태: 1차 11개 + 추가 8개, 총 19개 조사. 추가 사례 중 4개는 공개 화면을 직접 관찰했다. 1차 11개의 화면 재관찰, 로그인 후 화면 사용, 독립적인 UX 성과 검증은 하지 않았다. 2026-12-28 사용자 승인(D1).
- 목표: 프론트엔드 착수 전 15~20개 사례 조사 및 화면별 근거 검토(D1). 숫자를 채우기 위한 무관한 서비스 추가는 금지하며, 목표 변경은 사용자 승인 필요.

## 1. 조사 원칙

성공한 실제 서비스와 검증된 공개 디자인 가이드를 우선한다. 고객 도입/상업 성과, 공개 기능 문서, 실제 UI 화면, 독립적 사용성 검증은 서로 다른 증거다. 제품의 성공만으로 UI 효과를 단정하지 않는다. 고객 사례의 성과는 공급사 보고인 경우 이를 명시한다. 검증되지 않은 성공 지표나 내부 화면은 지어내지 않는다.

## 2. 1차 참고 사례

| 사례 | 확인한 근거와 범위 | ReFlow 적용 | 제외 요소 |
|---|---|---|---|
| AMCS | [흐로닝언 지자체 도입 사례](https://www.amcsgroup.com/success-stories/municipality-groningen/) — 공급사 고객 사례, 운영 통합 및 분석 | 실적·시설 제약의 업무 중심 구성 | 실제 계근·계약·배차 기능 복제 |
| Routeware | [덴턴시 고객 사례](https://routeware.com/resources/customer-story/city-of-denton-texas/) — 공급사 고객 사례, 중앙 대시보드로 보고서 통합 | 반입안 비교, 미배정 예외 표시 | 실시간 차량 관제 |
| Samsara | [Reporting & Alerts](https://www.samsara.com/products/platform/reporting-and-alerts), [고객 사례](https://www.samsara.com/resources/customers) — 공식 기능 설명과 도입 사례 | 핵심 KPI, 예외 요약 | 센서·지도·실시간 경고를 가장하는 UI |
| 업박스 | [고객용 앱](https://play.google.com/store/apps/details?hl=ko&id=com.recokr.upbox2.customer), [더플라자 도입 보도](https://www.mt.co.kr/amp/industry/2023/03/23/2023032312424656745) — 공개 앱 설명과 도입 보도 | 월별 배출량, 친숙한 국내 업무 용어 | 수거 신청·청구·신고 자동화 |
| 이큐브랩 CCN | [공식 폐기물 분석 플랫폼](https://www.ecubelabs.com/ko/waste-analytics-platform/) — 공개 기능 소개 | 시설 상태와 예외 모니터링 패턴 후보 | 실제 IoT 정보가 있는 것처럼 표현 |
| Linear | [2026 UI 개선 설명](https://linear.app/now/behind-the-latest-design-refresh) — 공식 디자인 설명 및 비교 화면 | 정보 계층, 사이드바와 여백 | 이슈 추적 UI나 브랜드 복제 |
| Stripe | [대시보드 차트 가이드](https://support.stripe.com/questions/dashboard-home-page-charts-for-business-insights?locale=en-GB) — 공식 제품 문서 | 기간·집계 정의, 핵심 수치 및 추세 | 결제·매출 전용 지표 |
| Power BI | [대시보드 디자인 팁](https://learn.microsoft.com/ko-kr/power-bi/create-reports/service-dashboards-design-tips) — 공식 UX 가이드 | 중요한 정보 우선, 차트와 필터 | 과도한 차트 수와 복잡한 분석 툴바 |
| IBM Carbon | [데이터 테이블 가이드](https://www.carbondesignsystem.com/building-blocks/core/components/data-table/guidelines) — 공개 디자인 시스템 | 테이블 정렬, 상태, 명확한 행 액션 | 전체 UI 라이브러리 무조건 설치 |
| GitHub | [조직 회원 관리](https://docs.github.com/en/organizations/managing-membership-in-your-organization), [조직 역할](https://docs.github.com/en/organizations/managing-peoples-access-to-your-organization-with-roles/roles-in-an-organization) — 공식 기능 문서 | 회원·역할·관리자 UI | GitHub 수준의 복잡한 권한 설정 |
| KRDS | [디지털 정부 디자인 시스템](https://www.krds.go.kr/), [행정안전부 UI/UX 혁신](https://www.mois.go.kr/frt/sub/a06/b04/uixInnovation/screen.do) — 정부 공식 가이드 | 한글 가독성, 폼, 오류, 접근성 | 정부기관 로고 사용, 공식 정부 서비스인 것처럼 표기 |

### 2.1 D1 추가 조사 (확인일: 2026-12-28)

"화면 관찰"은 공개 페이지를 브라우저로 캡처해 직접 본 것이고, "문서"는 글로만 확인한 것이다. 캡처는 검토용으로만 쓰고 저장소에 넣지 않았다.

| 사례 | 확인한 근거와 범위 | 관찰한 패턴 | ReFlow 적용 (기능 ID) | 제외 요소와 한계 |
|---|---|---|---|---|
| EIA 단기 에너지 전망 | [공식 페이지](https://www.eia.gov/outlooks/steo/) — 정부 통계, 화면 관찰 | 과거는 실선, 예측은 같은 색 점선. 표의 예측값은 기울임. 제목 아래 발표일·예측 완료일·다음 발표일 표시 | 예측 점선, 기준 월을 제목 바로 아래 표시 (FR-01, 02) | 한 화면에 많은 지표를 넣는 구성은 제외 |
| e-나라지표 폐기물 현황 | [지표 페이지](https://www.index.go.kr/unity/potal/main/EachDtlPageDetail.do?idx_cd=1477) — 정부 통계, 화면 관찰 | 그래프 다음에 통계표, 기간 선택, 표 오른쪽 위 단위, 표 아래 출처·주석 | 차트 아래 같은 데이터의 표, 단위와 출처 위치 (FR-01) | 많은 도구 버튼 제외. 캡처에서 그래프 본체는 표시되지 않아 미확인 |
| 자원순환마루 | [첫 화면](https://www.recycling-info.or.kr) — 정부 시스템, 화면 관찰 | 큰 수치 바로 아래에 이름, 기준 연도, 출처 통계명 | KPI마다 기준 월과 의미 표시 (FR-01, 02) | 팝업, 배경 사진, 움직이는 화면 제외. 통계 조회 화면은 미확인 |
| Smartsheet 시나리오 비교 | [공식 도움말](https://help.smartsheet.com/articles/2483701-scenario-planning-compare-scenarios) — 제품 문서, 도움말 속 화면 관찰 | 기준안을 맨 왼쪽에 고정, 행은 지표·열은 안, 달라진 값에만 차이 배지 | 기존안 왼쪽 고정, 대안에 차이 표시 (FR-04) | 적용 버튼 제외(실제 승인으로 오해). 상위 요금제 전용 기능 |
| Adobe Workfront 시나리오 | [공식 도움말](https://experienceleague.adobe.com/en/docs/workfront/using/scenario-planner/create-and-compare-scenarios-for-a-plan) — 제품 문서, 일부만 읽음 | 최초안이 항상 첫 번째이고 수정 불가. 달라진 값은 화살표, 충돌 건수 표시 | 기준안 고정 원칙의 보조 근거 (FR-04) | 비용·순가치 지표 제외. 화면은 직접 보지 못함 |
| 영국 정부 분석국 | [차트 지침](https://analysisfunction.civilservice.gov.uk/policy-store/data-visualisation-charts), [대시보드 점검 지침](https://analysisfunction.civilservice.gov.uk/policy-store/data-visualisation-testing-dashboards-for-design-and-accessibility) — 공식 지침, 문서 | 색만으로 구분하지 않기, 가능하면 선에 직접 이름 표시, 표나 설명문 제공, 막대는 0에서 시작, 키보드와 확대 점검 | 차트·접근성 규칙과 QA 항목 (FR-01~04) | 영국 기준이며 국내 접근성 인증 근거가 아님 |
| NotebookLM(현 Gemini Notebook) | [공식 도움말](https://support.google.com/notebooklm/answer/16179559?hl=en) — 제품 문서 | 답변 속 인용에 마우스를 올리면 원문, 선택하면 원문 위치로 이동 | 답변의 번호 인용과 근거 패널 (FR-08) | 음성·이미지 생성 등 제외. 화면은 직접 보지 못함 |
| 법제처 생성형 AI 법령검색 | [보도자료](https://m.korea.kr/briefing/pressReleaseView.do?newsId=156768354), [MCP 개방 보도](https://biz.sbs.co.kr/amp/article/20000349754) — 정부 발표와 언론 보도, 문서 | 현행 법령에 근거해 답하는 RAG 방식. 2027년 7월 개통 예정 | 현행 법령 기준 답변 원칙 (FR-08). 2026-11-30 개방된 법령 데이터는 R1에서 수집 방법 후보로 검토 | 개통 전이라 참고할 화면 없음. 이용 조건과 비용 미확인 |

조사했으나 제외한 후보: Rubicon(휴스턴시 사례). 업체 임원이 쓴 글이고 화면 설명이 없어 디자인 근거로 쓰지 않는다.

위 사례의 증거는 종류가 서로 다르다. 모든 사례의 상업 성과나 UI 효과를 독립적으로 검증한 것은 아니다. 이 목록은 자료 조사 기록이지 전체 제품 화면 감사를 완료했다는 의미가 아니다.

## 3. 화면별 패턴 결합

| 화면 | 기본 참고 | 보조 참고 | 구현에 반영할 규칙 |
|---|---|---|---|
| 앱 셸 | Linear | KRDS | 일관된 메뉴, 현재 위치, 명료한 한글 제목 |
| 실적·예측 | EIA, e-나라지표, 자원순환마루 | AMCS, 업박스, Stripe, Power BI, 영국 정부 분석국 | 기준 월을 제목 아래 표시, 관측 실선·예측 점선, 차트 아래 표, 단위와 출처 |
| 반입안 비교 | Smartsheet, Workfront | Routeware, AMCS, Carbon | 기존안 왼쪽 고정, 같은 행에서 비교, 대안에 차이 표시, 미배정 사유, 용량·계약·자격 분리 |
| 문서 질의응답(초안) | NotebookLM | 법제처 | 번호 인용, 근거 원문 확인, 현행 기준일, 근거 없음 안내 |
| 로그인·신청 | KRDS | Carbon | 라벨, 입력 오류, 승인 상태 안내 |
| 관리자 | GitHub | Carbon, KRDS | 신청 목록, 소속, 역할, 상태, 확인이 필요한 액션 |

### 3.1 여러 사례에서 반복된 패턴

1. **기준 시점과 출처를 수치 옆에 둔다.** EIA, e-나라지표, 자원순환마루에서 공통으로 관찰.
2. **예측은 색이 아닌 선 모양으로도 구분한다.** EIA 화면과 영국 정부 분석국 지침이 같은 방향.
3. **차트와 표를 함께 제공한다.** e-나라지표 화면, 영국 정부 분석국 지침.
4. **기준안을 고정하고 차이를 표시한다.** Smartsheet, Workfront.
5. **답변에서 근거 원문으로 바로 갈 수 있다.** NotebookLM.

반복된다는 사실은 널리 쓰인다는 뜻이며, ReFlow 사용자에게 효과가 있다는 검증은 아니다.

## 4. 조사 기준 및 남은 항목

- 남은 항목: 1차 11개 사례의 화면 재관찰, 폐기물 전문 서비스의 실제 업무 화면(대부분 로그인 필요), 실제 사용자 테스트.
- 아래는 D1 조사에 적용한 기준이며 이후 추가 조사에도 사용한다.

- 관련 분야 4~9개를 추가 조사한다. 후보: 폐기물 운영 SaaS, 공공 데이터 포털, 산업 분석 제품, 접근성 검증 사례. 실제 업무 흐름과 연관성이 높은 대상만 포함한다.
- 주요 화면마다 공개 제품 화면/공식 데모 URL을 확보한다. 접근 가능한 실제 화면만 관찰하며 로그인 제한을 우회하지 않는다. 공개 화면 캡처는 참고용으로만 사용하고 재배포 권한을 확인한다.
- 각 후보별 출처, 확인일, 증거 종류, 도입 근거(있는 경우), 관찰한 UI 패턴, 적용·제외 근거, 한계, 연결된 PRD 기능 ID를 기록한다.
- 비교 기준: 업무 적합성, 정보 탐색, 데이터 오해 방지, 접근성, 구현·유지보수 난이도. 평가 점수는 근거 있는 내부 설계 판단으로 표시하고 실측 사용자 데이터와 구분한다.
- 반복되는 패턴을 찾아 DESIGN.md와 연결하고, 화면별 와이어프레임을 만든다. 사용자 승인 이후에만 구현한다.
- 자료가 부족하면 부족한 부분을 명시한다. 존재하지 않는 화면·성과·측정값을 생성하지 않는다.
