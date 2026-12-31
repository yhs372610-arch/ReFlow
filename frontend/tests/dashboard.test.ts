import assert from 'node:assert/strict'
import { test } from 'node:test'
import type { PredictNext } from '../src/types/api.ts'
import { buildChartData, describeChange, fillMissingMonths, getAxisTicks, nextMonth } from '../src/utils/dashboard.ts'

// 화면 계산을 확인하기 위한 가상 값이다.
function makePrediction(month: string): PredictNext {
  return {
    province: '', district: '', waste_type: '', observed_through: '', model: '', unit: 'ton', data_version: '',
    forecast_month: month,
    predict_amount_ton: 110,
  }
}

test('12월 다음은 이듬해 1월이다', () => {
  assert.equal(nextMonth('2026-12'), '2027-01')
  assert.equal(nextMonth('2026-09'), '2026-10')
})

test('전월 대비 변화를 부호와 함께 표시한다', () => {
  assert.equal(describeChange(100, 90), '-10.00톤 (-10.00%)')
  assert.equal(describeChange(100, 110), '+10.00톤 (+10.00%)')
  assert.equal(describeChange(100, 100.001), '변화 없음')
})

test('전월이 0톤이면 변화율을 계산하지 않는다', () => {
  assert.equal(describeChange(0, 5), '+5.00톤 (변화율 계산 불가)')
})

test('누락 월은 null로 채우고 실제 0톤은 유지한다', () => {
  const filled = fillMissingMonths([
    { date: '2026-03', amount_ton: 0 },
    { date: '2026-01', amount_ton: 100 },
  ])
  assert.deepEqual(filled.map((record) => record.amount_ton), [100, null, 0])
})

test('예측점은 마지막 관측 다음 달에 붙는다', () => {
  const records = [
    { date: '2026-01', amount_ton: 90 },
    { date: '2026-02', amount_ton: 95 },
    { date: '2026-03', amount_ton: 100 },
  ]
  const points = buildChartData(records, makePrediction('2026-04'), 'all')
  assert.equal(points.length, 4)
  assert.deepEqual(points[2], { month: '2026-03', observed: 100, forecast: 100, isForecast: false })
  assert.deepEqual(points[3], { month: '2026-04', observed: null, forecast: 110, isForecast: true })
})

test('예측 월이 바로 다음 달이 아니거나 예측이 없으면 실적만 표시한다', () => {
  const records = [{ date: '2026-01', amount_ton: 90 }]
  assert.equal(buildChartData(records, makePrediction('2026-05'), 'all').length, 1)
  assert.equal(buildChartData(records, null, 'all').length, 1)
  assert.equal(buildChartData([], makePrediction('2026-05'), 'all').length, 0)
})

test('기간 선택은 최근 월만 남긴다', () => {
  const records = Array.from({ length: 12 }, (_, i) => ({
    date: `2026-${String(i + 1).padStart(2, '0')}`,
    amount_ton: i,
  }))
  const points = buildChartData(records, null, 6)
  assert.equal(points.length, 6)
  assert.equal(points[0].month, '2026-07')
})

test('세로축 눈금은 모든 값을 포함한다', () => {
  const points = buildChartData([{ date: '2026-01', amount_ton: 733 }, { date: '2026-02', amount_ton: 901 }], null, 'all')
  const ticks = getAxisTicks(points)
  assert.ok(ticks[0] <= 733 && ticks[ticks.length - 1] >= 901)
})
