# ReFlow — 디자인 벤치마킹 기록

- 버전: v0.4 초안 / 확인일: 2026-12-15
- 상태: 11개 1차 참고 사례의 공개 문서·고객 사례 조사. 로그인 후 실제 화면의 직접 사용, 독립적인 UX 성과 검증, 화면 캡처 수집은 미완료.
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

위 사례의 증거는 종류가 서로 다르다. 모든 사례의 상업 성과나 UI 효과를 독립적으로 검증한 것은 아니다. 이 목록은 자료 조사 기록이지 전체 제품 화면 감사를 완료했다는 의미가 아니다.

## 3. 화면별 패턴 결합

| 화면 | 기본 참고 | 보조 참고 | 구현에 반영할 규칙 |
|---|---|---|---|
| 앱 셸 | Linear | KRDS | 일관된 메뉴, 현재 위치, 명료한 한글 제목 |
| 실적·예측 | AMCS, 업박스 | Stripe, Power BI | 관측 기준, 기간 선택, 핵심 수치와 추세 |
| 반입안 비교 | Routeware, AMCS | Carbon | 두 안의 동일 조건 비교, 미배정 사유, 용량·계약·자격 분리 |
| 로그인·신청 | KRDS | Carbon | 라벨, 입력 오류, 승인 상태 안내 |
| 관리자 | GitHub | Carbon, KRDS | 신청 목록, 소속, 역할, 상태, 확인이 필요한 액션 |

## 4. D1 이전에 완료할 조사

- 관련 분야 4~9개를 추가 조사한다. 후보: 폐기물 운영 SaaS, 공공 데이터 포털, 산업 분석 제품, 접근성 검증 사례. 실제 업무 흐름과 연관성이 높은 대상만 포함한다.
- 주요 화면마다 공개 제품 화면/공식 데모 URL을 확보한다. 접근 가능한 실제 화면만 관찰하며 로그인 제한을 우회하지 않는다. 공개 화면 캡처는 참고용으로만 사용하고 재배포 권한을 확인한다.
- 각 후보별 출처, 확인일, 증거 종류, 도입 근거(있는 경우), 관찰한 UI 패턴, 적용·제외 근거, 한계, 연결된 PRD 기능 ID를 기록한다.
- 비교 기준: 업무 적합성, 정보 탐색, 데이터 오해 방지, 접근성, 구현·유지보수 난이도. 평가 점수는 근거 있는 내부 설계 판단으로 표시하고 실측 사용자 데이터와 구분한다.
- 반복되는 패턴을 찾아 DESIGN.md와 연결하고, 화면별 와이어프레임을 만든다. 사용자 승인 이후에만 구현한다.
- 자료가 부족하면 부족한 부분을 명시한다. 존재하지 않는 화면·성과·측정값을 생성하지 않는다.
