from pydantic import BaseModel, Field


class PredictRequest(BaseModel):

    pred_naive: float = Field(ge=0, allow_inf_nan=False)
    pred_seasonal: float = Field(ge=0, allow_inf_nan=False)
    pred_ma3: float = Field(ge=0, allow_inf_nan=False)
    days_in_month: int = Field(ge=28, le=31)

class PredictResponse(BaseModel):

    model: str
    predict_amount_ton: float

class PredictNextResponse(BaseModel):

    province: str
    district: str
    waste_type: str
    observed_through: str
    forecast_month: str
    model: str
    predict_amount_ton: float
    unit: str
    data_version: str