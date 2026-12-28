# ReFlow 프론트엔드

React + Vite + TypeScript + Tailwind CSS. 차트는 Recharts를 사용한다.

## 실행

FastAPI(8000)와 Spring Boot(8080)를 먼저 켠 뒤 이 폴더에서 실행한다.

```powershell
npm install
npm run dev
```

브라우저에서 http://127.0.0.1:5173 을 연다. `/api` 요청은 Vite가 Spring Boot로 전달한다.

## 확인

```powershell
npm test        # 화면 계산 함수 테스트
npm run lint    # 코드 검사
npm run build   # 타입 검사와 빌드
```

로그인 기능이 없으므로 로컬에서만 사용한다.
