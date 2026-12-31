import type { SimulationPlan } from '../types/api.ts'

// 반입안 비교 화면의 입력 검사와 표시용 계산. 배정 계산은 Spring Boot가 한다.

const MAX_TON = 1000000

// 입력값에 문제가 없으면 빈 문자열, 있으면 안내 문구를 돌려준다. 서버도 같은 규칙으로 다시 검사한다.
export function checkTonInput(text: string): string {
  const value = text.trim()
  if (value === '') return '값을 입력해 주세요.'
  if (/^-\d/.test(value)) return '0 이상의 값을 입력해 주세요.'
  if (!/^\d+(\.\d+)?$/.test(value)) return '숫자만 입력해 주세요.'
  if (!/^\d+(\.\d{1,2})?$/.test(value)) return '소수점 둘째 자리까지 입력할 수 있습니다.'
  if (Number(value) > MAX_TON) return '1,000,000톤 이하로 입력해 주세요.'
  return ''
}

// 90 → "90", 90.5 → "90.5"
export function formatAmount(value: number): string {
  return value.toLocaleString('ko-KR', { maximumFractionDigits: 2 })
}

// 대안에만 붙이는 차이 문구. 같으면 "기존안과 같음"
export function describeDifference(baseline: number, alternative: number): string {
  const difference = Math.round((alternative - baseline) * 100) / 100
  if (difference === 0) return '기존안과 같음'
  const sign = difference > 0 ? '+' : '-'
  return `기존안보다 ${sign}${formatAmount(Math.abs(difference))}`
}

// 요청량 대비 배정 비율(%). 요청량이 0톤이면 나눌 수 없으므로 null
export function getAllocatedPercent(demand: number, allocated: number): number | null {
  if (demand === 0) return null
  return (allocated / demand) * 100
}

// 계획에 포함되지 않은 시설은 null
export function getAllocatedTon(plan: SimulationPlan, facility: string): number | null {
  return plan.allocations.find((allocation) => allocation.facility === facility)?.allocated_ton ?? null
}
