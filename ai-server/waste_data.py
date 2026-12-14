from pathlib import Path
from fastapi import HTTPException

import pandas as pd
import numpy as np
import hashlib

BASE_DIR = Path(__file__).resolve().parent

DATA_PATH = (
    BASE_DIR.parent / "data" / "processed" / "yeongdo_waste_processed.csv"
)

def load_waste_data():
    df = pd.read_csv(
        DATA_PATH,
        encoding="utf-8-sig",
        parse_dates=["date"]
    )

    general = df[
        df["waste_type"] == "일반쓰레기"
    ].copy()

    general = general.sort_values(
        "date"
    ).reset_index(drop=True)

    return general

# 데이터 검증 함수
def validate_waste_data(general):

    if len(general) < 12:
        raise HTTPException(
            status_code=500,
            detail="예측에 필요한 과거 데이터가 부족합니다."
        )

    recent = general.tail(12)

    expected_dates = pd.date_range(
        end=general["date"].max(),
        periods=12,
        freq="MS"
    )

    if not pd.DatetimeIndex(recent["date"]).equals(
        expected_dates
    ):
        raise HTTPException(
            status_code=500,
            detail="최근 12개월 데이터가 연속적이지 않습니다."
        )

    amounts = recent["amount_ton"].to_numpy()

    if not np.isfinite(amounts).all() or (amounts < 0).any():
        raise HTTPException(
            status_code=500,
            detail="유효하지 않은 배출량 데이터가 존재합니다."
        )

def get_data_version():
    file_data = DATA_PATH.read_bytes()
    data_hash = hashlib.sha256(file_data).hexdigest()

    return data_hash