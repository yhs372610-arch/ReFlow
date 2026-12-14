from pathlib import Path

import pandas as pd
import joblib


# 1. 머신러닝 모델 경로 설정
BASE_DIR = Path(__file__).resolve().parent

MODEL_PATH = (
    BASE_DIR / "models" / "yeongdo_general_model.joblib"
)


# 2. 학습된 모델 불러오기
model = joblib.load(MODEL_PATH)


# 3. 다음 달 예측용 Feature 생성
def create_next_features(general):

    last_date = general["date"].max()

    next_date = last_date + pd.DateOffset(months=1)

    last_month = general["amount_ton"].iloc[-1]

    last_year = general["amount_ton"].iloc[-12]

    ma3 = general["amount_ton"].tail(3).mean()

    input_data = pd.DataFrame([{
        "pred_naive": last_month,
        "pred_seasonal": last_year,
        "pred_ma3": ma3
    }])

    return next_date, input_data


# 4. 머신러닝 예측 실행
def predict_amount(input_data):

    prediction = model.predict(input_data)[0]

    return round(float(prediction), 2)