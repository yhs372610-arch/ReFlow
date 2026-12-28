from schemas import (
    PredictRequest,
    PredictResponse,
    PredictNextResponse
)

from schemas import PredictRequest

from prediction import (
    model,
    create_next_features,
    predict_amount
)

from waste_data import (
    load_waste_data,
    validate_waste_data,
    get_data_version
)

from fastapi import FastAPI, HTTPException
from pathlib import Path

import pandas as pd
import joblib

app = FastAPI(
    title = "ReFlow AI Server",
    version = "0.1.0",
)

BASE_DIR = Path(__file__).resolve().parent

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
        "pred_ma3": request.pred_ma3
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
        "data_version": get_data_version()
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
        "data_version": get_data_version(),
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
        "model_version" : "0.1.0",
        "province" : "부산광역시",
        "district" : "영도구",
        "waste_type" : "일반쓰레기",
        "unit" : "ton",

        "training": {
            "start_month" : "2016-01",
            "end_month" : "2026-10",
            "sample_count" : 130
        },

        "features": model.feature_names_in_.tolist(),

        "evaluation": {
            "validation_period": {
                "start": "2025-01",
                "end": "2025-12"
            },
            "test_period": {
                "start": "2026-01",
                "end": "2026-10"
            },
            "comparison":[
                {
                    "model" : "Linear Regression",
                    "validation_mae" : 43.54,
                    "test_mae" : 33.49
                },
                {
                    "model" : "Moving Average",
                    "validation_mae" : 44.87,
                    "test_mae" : 33.37
                }
            ]
        },
        "limitations":[
            "직전 월 실적이 확보되었다고 가정한 1개월 앞 예측",
            "평가 지표는 운영 모델 재학습 이전의 실험 결과",
            "MAE는 미래 예측의 오차 범위를 보장하지 않음",
            "날씨, 인구, 지역 행사 등 외부 변수 미반영"
        ]
    }