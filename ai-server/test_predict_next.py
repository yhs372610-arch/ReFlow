from fastapi.testclient import TestClient
from unittest.mock import patch

from main import app, load_waste_data

client = TestClient(app)

#1. 정상 데이터 불러오기
general = load_waste_data()

#2. 테스트를 위한 26년도 9월 데이터 제외
missing_data = general[ general["date"] != "2026-09-01" ].copy()

#3. 테스트 중에만 누락 데이터를 반환하도록 설정
with patch(
    "main.load_waste_data",
    return_value = missing_data
):  response = client.get("/predict/next") #4. 자동 예측 API 호출


#5. 실행 결과 확인
print("상태 코드:", response.status_code)
print("응답 데이터:", response.json())

#6 테스트 결과 검증

assert response.status_code == 500

print("누락 월 테스트 통과")
