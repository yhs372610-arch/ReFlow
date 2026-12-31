import { useState } from 'react'
import { useApi } from '../hooks/useApi'
import type { PredictNext } from '../types/api'
import { formatTon } from '../utils/dashboard'
import { calculateDemand, checkRatioInput, formatAmount } from '../utils/simulation'
import ErrorState from './ErrorState'

export interface ForecastBasis {
  month: string
  amount: number
  ratio: string
}

interface ForecastDemandProps {
  onChange: (demand: string, basis: ForecastBasis | null) => void
}

// 다음 달 예측 배출량에 소각 대상 비율을 곱해 요청량을 채운다.
// 일반쓰레기에는 타지 않는 쓰레기도 들어 있어 예측값을 그대로 쓰지 않으며, 비율은 담당자가 직접 정한다.
export default function ForecastDemand({ onChange }: ForecastDemandProps) {
  const { state, reload } = useApi<PredictNext>('/api/predict/next')
  const [ratio, setRatio] = useState('')

  if (state.status === 'loading') return <p className="text-muted">예측을 불러오는 중</p>
  if (state.status === 'error') {
    return <ErrorState title="예측을 불러오지 못했습니다" message={state.message} onRetry={reload} />
  }

  const { forecast_month: month, predict_amount_ton: amount } = state.data
  const error = ratio === '' ? '' : checkRatioInput(ratio)

  function handleChange(text: string) {
    setRatio(text)
    if (checkRatioInput(text) === '') {
      onChange(String(calculateDemand(amount, Number(text))), { month, amount, ratio: formatAmount(Number(text)) })
    } else {
      // 비율이 잘못되면 이전 비율로 계산한 요청량을 남겨 두지 않는다.
      onChange('', null)
    }
  }

  return (
    <div className="rounded-md border border-line bg-page p-4">
      <p className="text-sm">
        <span className="font-semibold">{month} 예측 배출량 {formatTon(amount)}톤</span>
        <span className="text-muted"> · 일반쓰레기 전체</span>
      </p>
      <label htmlFor="ratio" className="mt-3 block text-sm font-medium">소각 대상 비율</label>
      <div className="mt-1 flex items-center gap-2">
        <input
          id="ratio"
          type="text"
          inputMode="decimal"
          autoComplete="off"
          value={ratio}
          onChange={(event) => handleChange(event.target.value)}
          aria-invalid={error !== ''}
          aria-describedby={error === '' ? 'ratio-help' : 'ratio-help ratio-error'}
          className={`w-24 rounded-md border bg-surface px-3 py-2 text-right ${error === '' ? 'border-control' : 'border-danger'}`}
        />
        <span className="text-sm text-muted">%</span>
      </div>
      {error !== '' && <p id="ratio-error" className="mt-1 text-sm text-danger">{error}</p>}
      <p id="ratio-help" className="mt-1 text-sm text-muted">
        일반쓰레기에는 타지 않는 쓰레기도 있습니다. 비율을 입력하면 아래 소각 대상량을 계산합니다.
      </p>
    </div>
  )
}
