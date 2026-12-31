# 저장된 모델이 현재 데이터로 만든 것인지, 학습과 예측이 같은 입력값을 쓰는지 확인한다.
import numpy as np
import pandas as pd

from prediction import create_next_features, model
from train_model import FEATURES, create_training_data, evaluate, train
from waste_data import load_waste_data

general = load_waste_data()
data = create_training_data(general)

retrained = train(data, FEATURES)

assert np.allclose(retrained.coef_, model.coef_)
assert np.isclose(retrained.intercept_, model.intercept_)

print("[PASS] 저장된 모델과 다시 학습한 모델 일치")

# 마지막 달을 빼고 만든 예측 입력값은, 학습 데이터의 마지막 줄과 같아야 한다.
next_date, next_features = create_next_features(general.iloc[:-1])
last = data.iloc[-1]

assert next_date == last["date"]
assert list(next_features.columns) == FEATURES
assert np.allclose(next_features.iloc[0].astype(float), last[FEATURES].astype(float))

print("[PASS] 학습과 예측의 입력값 일치")

# 윤년 2월은 29일이다.
leap = general[general["date"] <= pd.Timestamp("2024-01-01")]
assert create_next_features(leap)[1]["days_in_month"].iloc[0] == 29

print("[PASS] 윤년 2월의 날 수")

# 평가하는 해 뒤의 실적을 바꿔도 결과가 같아야 한다.
changed = general.copy()
changed.loc[changed["date"].dt.year == 2026, "amount_ton"] = 9999.0
assert evaluate(data, FEATURES, 2025) == evaluate(create_training_data(changed), FEATURES, 2025)

print("[PASS] 평가에 미래 실적이 섞이지 않음")
