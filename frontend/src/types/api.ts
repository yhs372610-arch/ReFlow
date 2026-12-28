// Spring Boot 응답 형식. 기존 API의 필드명(snake_case)을 그대로 사용한다.

export interface WasteRecord {
  date: string // "2026-10"
  amount_ton: number | null
}

export interface WasteHistory {
  province: string
  district: string
  waste_type: string
  unit: string
  data_version: string
  observed_from: string
  observed_through: string
  count: number
  records: WasteRecord[]
}

export interface PredictNext {
  province: string
  district: string
  waste_type: string
  observed_through: string
  forecast_month: string
  model: string
  predict_amount_ton: number
  unit: string
  data_version: string
}

export interface Period {
  start: string
  end: string
}

export interface ModelComparison {
  model: string
  validation_mae: number
  test_mae: number
}

export interface ModelInfo {
  model: string
  model_version: string
  training: { start_month: string; end_month: string; sample_count: number }
  features: string[]
  evaluation: {
    validation_period: Period
    test_period: Period
    comparison: ModelComparison[]
  }
  limitations: string[]
}
