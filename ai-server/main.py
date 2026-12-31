from schemas import (
    PredictRequest,
    PredictResponse,
    PredictNextResponse
)

from prediction import (
    model,
    trained_info,
    create_next_features,
    predict_amount
)

from waste_data import (
    load_waste_data,
    validate_waste_data
)

from fastapi import FastAPI

import pandas as pd

app = FastAPI(
    title = "ReFlow AI Server",
    version = "0.1.0",
)

@app.get("/")
def home():
    return {
        "service" : "ReFlow AI Server",
        "status" : "running"
    }

@app.post("/predict", response_model=PredictResponse)
def predict(request: PredictRequest):

    input_data = pd.DataFrame([{
        "pred_naive": request.pred_naive,
        "pred_seasonal": request.pred_seasonal,
        "pred_ma3": request.pred_ma3,
        "days_in_month": request.days_in_month
    }])

    prediction = predict_amount(input_data)

    return {
        "model": "Linear Regression",
        "predict_amount_ton": prediction
    }

@app.get(
    "/predict/next",
    response_model=PredictNextResponse
)
def predict_next():

    general = load_waste_data()

    validate_waste_data(general)

    next_date, input_data = create_next_features(general)

    prediction = predict_amount(input_data)

    return {
        "province": "부산광역시",
        "district": "영도구",
        "waste_type": "일반쓰레기",
        "observed_through": general["date"].max().strftime("%Y-%m"),
        "forecast_month": next_date.strftime("%Y-%m"),
        "model": "Linear Regression",
        "predict_amount_ton": prediction,
        "unit": "ton",
        "data_version": general.attrs["data_version"]
    }

# 과거 배출량 조회
@app.get("/waste/history")
def waste_history():
    general = load_waste_data()

    validate_waste_data(general)

    history = general[["date","amount_ton"]].copy()

    history["date"] = history["date"].dt.strftime("%Y-%m")

    records = history.to_dict(orient="records")

    return{
        "province": "부산광역시",
        "district": "영도구",
        "waste_type": "일반쓰레기",
        "unit": "ton",
        "data_version": general.attrs["data_version"],
        "observed_from": history["date"].min(),
        "observed_through": history["date"].max(),
        "count": len(records),
        "records": records
    }

    # 모델 정보 조회
@app.get("/model/info")
def model_info():
    return{
        "model" : "Linear Regression",
        "model_version" : "0.2.0",
        "province" : "부산광역시",
        "district" : "영도구",
        "waste_type" : "일반쓰레기",
        "unit" : "ton",

        "training": trained_info["training"],

        "features": model.feature_names_in_.tolist(),

        "evaluation": trained_info["evaluation"],

        "limitations":[
            "직전 월 실적이 확보되었다고 가정한 1개월 앞 예측",
            "2026년 테스트에서는 날 수를 뺀 모델과 3개월 이동평균보다 오차가 큼",
            "날 수는 2026년까지의 결과를 본 뒤 고른 입력값이라, 새로 나오는 달로 더 확인해야 함",
            "평가 지표는 운영 모델 재학습 이전의 실험 결과",
            "MAE는 미래 예측의 오차 범위를 보장하지 않음",
            "날씨, 인구, 지역 행사 등 외부 변수 미반영"
        ]
    }