"""영도구 일반쓰레기 예측 모델을 평가하고, 전체 데이터로 학습해 models 폴더에 저장한다.

실행: ai-server 폴더에서 python train_model.py
데이터에 새 달을 추가한 뒤 다시 실행한다.
"""
import json
from pathlib import Path

import joblib
import pandas as pd
from sklearn.linear_model import LinearRegression

from waste_data import load_waste_data

MODEL_DIR = Path(__file__).resolve().parent / "models"

BASE_FEATURES = ["pred_naive", "pred_seasonal", "pred_ma3"]
FEATURES = BASE_FEATURES + ["days_in_month"]


# 예측하는 달보다 앞선 실적과, 달력으로 미리 알 수 있는 날 수만 사용한다.
def create_training_data(general):
    data = general[["date", "amount_ton"]].copy()
    data["pred_naive"] = data["amount_ton"].shift(1)
    data["pred_seasonal"] = data["amount_ton"].shift(12)
    data["pred_ma3"] = data["amount_ton"].shift(1).rolling(3).mean()
    data["days_in_month"] = data["date"].dt.days_in_month
    return data.dropna().reset_index(drop=True)


def train(data, features):
    return LinearRegression().fit(data[features], data["amount_ton"])


def get_mae(actual, predicted):
    return round(float((actual - predicted).abs().mean()), 2)


# 평가하는 해보다 앞선 데이터로만 학습하고, 그 해의 평균 오차를 구한다.
def evaluate(data, features, year):
    model = train(data[data["date"].dt.year < year], features)
    target = data[data["date"].dt.year == year]
    return get_mae(target["amount_ton"], model.predict(target[features]))


def evaluate_moving_average(data, year):
    target = data[data["date"].dt.year == year]
    return get_mae(target["amount_ton"], target["pred_ma3"])


# 2018년부터 매달, 그 전까지의 데이터로 다시 학습해 다음 달을 맞힌 오차를 기간별로 비교한다.
def compare_every_month(data):
    start = data.index[data["date"] == "2018-01-01"][0]
    errors = pd.DataFrame(index=data.index[start:])
    for name, features in [("날 수 없음", BASE_FEATURES), ("날 수 추가", FEATURES)]:
        for i in errors.index:
            predicted = train(data[:i], features).predict(data.loc[[i], features])[0]
            errors.loc[i, name] = abs(data.loc[i, "amount_ton"] - predicted)
    errors["3개월 이동평균"] = (data["amount_ton"] - data["pred_ma3"]).abs()

    year = data["date"].dt.year[start:]
    for first, last in [(2018, 2020), (2021, 2022), (2023, 2026), (2018, 2026)]:
        selected = errors[year.between(first, last)]
        better = (selected["날 수 추가"] < selected["날 수 없음"]).sum()
        print(f"{first}~{last}", selected.mean().round(1).to_dict(), f"날 수 추가가 나은 달 {better}/{len(selected)}")


def main():
    data = create_training_data(load_waste_data())
    months = data["date"].dt.strftime("%Y-%m")

    info = {
        "training": {
            "start_month": months.iloc[0],
            "end_month": months.iloc[-1],
            "sample_count": len(data)
        },
        "evaluation": {
            "validation_period": {"start": "2025-01", "end": "2025-12"},
            "test_period": {"start": "2026-01", "end": months.iloc[-1]},
            "comparison": [
                {
                    "model": "Linear Regression",
                    "validation_mae": evaluate(data, FEATURES, 2025),
                    "test_mae": evaluate(data, FEATURES, 2026)
                },
                {
                    "model": "Linear Regression (날 수 제외)",
                    "validation_mae": evaluate(data, BASE_FEATURES, 2025),
                    "test_mae": evaluate(data, BASE_FEATURES, 2026)
                },
                {
                    "model": "Moving Average",
                    "validation_mae": evaluate_moving_average(data, 2025),
                    "test_mae": evaluate_moving_average(data, 2026)
                }
            ]
        }
    }

    # 운영 모델은 평가가 끝난 뒤 모든 달로 다시 학습한다.
    joblib.dump(train(data, FEATURES), MODEL_DIR / "yeongdo_general_model.joblib")
    (MODEL_DIR / "model_info.json").write_text(
        json.dumps(info, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n"
    )
    print(json.dumps(info, ensure_ascii=False, indent=2))
    compare_every_month(data)


if __name__ == "__main__":
    main()
