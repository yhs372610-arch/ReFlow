import type { PredictNext, WasteRecord } from '../types/api.ts'

// 화면 표시용 계산만 모아 둔 파일. 예측 자체는 AI 서버가 한다.

export type PeriodOption = 6 | 12 | 'all'

export interface ChartPoint {
  month: string
  observed: number | null
  // 예측선은 마지막 관측점에서 시작하므로 마지막 관측 월에도 값이 들어간다.
  forecast: number | null
  isForecast: boolean
}

// "2026-12" → "2027-01"
export function nextMonth(month: string): string {
  const [year, monthNumber] = month.split('-').map(Number)
  if (monthNumber === 12) return `${year + 1}-01`
  return `${year}-${String(monthNumber + 1).padStart(2, '0')}`
}

export function formatTon(value: number): string {
  return value.toLocaleString('ko-KR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function round2(value: number): number {
  return Math.round(value * 100) / 100
}

// 예: "-0.28톤 (-0.03%)". 화면에 보이는 반올림 값끼리 빼야 사용자가 직접 계산한 값과 맞는다.
export function describeChange(previous: number, next: number): string {
  const difference = round2(round2(next) - round2(previous))
  if (difference === 0) return '변화 없음'

  const sign = difference > 0 ? '+' : '-'
  const amount = `${sign}${formatTon(Math.abs(difference))}톤`
  // 전월이 0톤이면 0으로 나누게 되므로 비율을 계산하지 않는다.
  if (previous === 0) return `${amount} (변화율 계산 불가)`

  const percent = Math.abs((difference / previous) * 100).toFixed(2)
  return `${amount} (${sign}${percent}%)`
}

// 누락된 월을 null로 채운다. 0톤으로 바꾸지 않으며, 차트에서는 선이 끊긴다.
export function fillMissingMonths(records: WasteRecord[]): WasteRecord[] {
  if (records.length === 0) return []

  const sorted = [...records].sort((a, b) => a.date.localeCompare(b.date))
  const amounts = new Map(sorted.map((record) => [record.date, record.amount_ton]))
  const last = sorted[sorted.length - 1].date

  const result: WasteRecord[] = []
  for (let month = sorted[0].date; month <= last; month = nextMonth(month)) {
    result.push({ date: month, amount_ton: amounts.get(month) ?? null })
  }
  return result
}

// 선택한 기간의 실적 뒤에 예측 한 점을 붙인다. prediction이 null이면 실적만 돌려준다.
export function buildChartData(
  records: WasteRecord[],
  prediction: PredictNext | null,
  period: PeriodOption,
): ChartPoint[] {
  const filled = fillMissingMonths(records)
  const selected = period === 'all' ? filled : filled.slice(-period)

  const points: ChartPoint[] = selected.map((record) => ({
    month: record.date,
    observed: record.amount_ton,
    forecast: null,
    isForecast: false,
  }))

  const last = points[points.length - 1]
  // 예측 월이 마지막 관측 월의 바로 다음 달일 때만 이어서 그린다.
  if (prediction && last && prediction.forecast_month === nextMonth(last.month)) {
    last.forecast = last.observed
    points.push({
      month: prediction.forecast_month,
      observed: null,
      forecast: prediction.predict_amount_ton,
      isForecast: true,
    })
  }
  return points
}

// 세로축 눈금을 10, 20, 50, 100처럼 읽기 쉬운 간격으로 정한다.
export function getAxisTicks(points: ChartPoint[]): number[] {
  const values = points
    .flatMap((point) => [point.observed, point.forecast])
    .filter((value) => value !== null)
  if (values.length === 0) return [0, 1]

  const min = Math.min(...values)
  const max = Math.max(...values)
  const steps = [10, 20, 50, 100, 200, 500, 1000, 2000, 5000]
  const step = steps.find((size) => (max - min) / size <= 4) ?? 10000

  // 점과 이름표가 가장자리에 붙지 않도록 위아래에 여유를 조금 둔다.
  const start = Math.max(0, Math.floor((min - step * 0.3) / step) * step)
  const end = Math.ceil((max + step * 0.3) / step) * step

  const ticks: number[] = []
  for (let tick = start; tick <= end; tick += step) ticks.push(tick)
  return ticks
}
