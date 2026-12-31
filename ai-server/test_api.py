from fastapi.testclient import TestClient
from unittest.mock import patch

from main import app, load_waste_data

client = TestClient(app)

response = client.get("/")

assert response.status_code == 200
assert response.json()["status"] == "running"

print("[PASS] 서버 상태 확인")

request_data = {
    "pred_naive": 822.78,
    "pred_seasonal": 875.22,
    "pred_ma3": 825.5533333333,
    "days_in_month": 31
}

response = client.post(
    "/predict",
    json=request_data
)

assert response.status_code == 200

manual_prediction = response.json()

assert manual_prediction["predict_amount_ton"] == 856.81

print("[PASS] 수동 예측 API")

invalid_data = {
    "pred_naive": -100,
    "pred_seasonal": 753.55,
    "pred_ma3": 817.19,
    "days_in_month": 31
}

response = client.post(
    "/predict",
    json=invalid_data
)

assert response.status_code == 422

print("[PASS] 음수 입력 검증")

for days in [27, 32, 30.5]:
    response = client.post(
        "/predict",
        json={**request_data, "days_in_month": days}
    )
    assert response.status_code == 422

print("[PASS] 날 수 입력 검증")

response = client.get("/predict/next")

assert response.status_code == 200

forecast = response.json()

assert forecast["observed_through"] == "2026-11"
assert forecast["forecast_month"] == "2026-12"
assert forecast["predict_amount_ton"] == 856.81
assert forecast["unit"] == "ton"
assert len(forecast["data_version"]) == 64

assert (
    forecast["predict_amount_ton"]
    == manual_prediction["predict_amount_ton"]
)

print("[PASS] 자동 예측 API")

response = client.get("/waste/history")

assert response.status_code == 200

history = response.json()

assert history["observed_from"] == "2015-01"
assert history["observed_through"] == "2026-11"
assert history["count"] == 143

assert len(history["records"]) == 143

assert history["records"][-1]["date"] == "2026-11"
assert history["records"][-1]["amount_ton"] == 822.78

assert history["unit"] == forecast["unit"]

assert (
    history["data_version"]
    == forecast["data_version"]
)

print("[PASS] 과거 배출량 조회 API")

response = client.get("/model/info")

assert response.status_code == 200

info = response.json()

assert info["model"] == "Linear Regression"
assert info["model_version"] == "0.2.0"

assert info["training"]["sample_count"] == 131
assert info["training"]["end_month"] == history["observed_through"]
assert type(info["training"]["sample_count"]) is int

assert info["features"] == [
    "pred_naive",
    "pred_seasonal",
    "pred_ma3",
    "days_in_month"
]

assert info["evaluation"]["comparison"][0]["validation_mae"] == 33.09
assert info["evaluation"]["comparison"][0]["test_mae"] == 33.47

assert len(info["limitations"]) == 6

print("[PASS] 모델 정보 조회 API")

general = load_waste_data()

missing_data = general[
    general["date"] != "2026-09-01"
].copy()

with patch(
    "main.load_waste_data",
    return_value=missing_data
):
    response = client.get("/predict/next")

assert response.status_code == 500

assert response.json()["detail"] == (
    "최근 12개월 데이터가 연속적이지 않습니다."
)

print("[PASS] 누락 월 오류 처리")

print("-----------------------------")
print("ReFlow 전체 API 테스트 통과!")