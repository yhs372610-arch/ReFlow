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

// 가상 반입안 비교 (POST /api/simulations/compare)
export interface SimulationFacility {
  remaining_capacity_ton: number
  contract_remaining_ton: number
  eligible: boolean
}

export interface SimulationRequest {
  demand_ton: number
  facility_a: SimulationFacility
  facility_b: SimulationFacility
}

export interface SimulationPlan {
  allocations: { facility: string; allocated_ton: number }[]
  total_allocated_ton: number
  unallocated_ton: number
  unallocated_reasons: { facility: string; code: string; message: string }[]
}

export interface SimulationResult {
  demand_ton: number
  unit: string
  baseline: SimulationPlan
  alternative: SimulationPlan
}

// 저장한 반입안 1건 (POST /api/simulations, GET /api/simulations/{id})
export interface SavedSimulation {
  id: number
  title: string
  target_month: string
  created_at: string
  facility_a: SimulationFacility
  facility_b: SimulationFacility
  result: SimulationResult
}

// 저장한 반입안 목록 (GET /api/simulations)
export interface SavedSimulationList {
  items: {
    id: number
    title: string
    target_month: string
    demand_ton: number
    baseline_unallocated_ton: number
    alternative_unallocated_ton: number
    created_at: string
  }[]
  page: number
  size: number
  total_count: number
}

// 지역 선택 목록 (GET /api/regions)
export interface Region {
  code: string
  province: string
  district: string
}

export type WasteType = 'GENERAL' | 'FOOD' | 'RECYCLABLE' | 'FOOD_RFID'

export interface AnnualWaste {
  year: number
  total_ton: number
  mixed_ton: number
  burnable_percent: number | null
  recyclable_ton: number
  food_ton: number
}

// 한 지역의 자료 (GET /api/regions/{code}). monthly에는 자료가 있는 종류만 들어 있다.
export interface RegionDetail {
  region: Region
  annual: AnnualWaste[]
  monthly: { waste_type: WasteType; records: WasteRecord[] }[]
}
