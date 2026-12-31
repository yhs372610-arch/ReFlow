import type { SimulationPlan, SimulationResult } from '../types/api.ts'

// 반입안 비교·저장 화면의 입력 검사와 표시용 계산. 배정 계산은 Spring Boot가 한다.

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

// 비율(%) 입력 검사
export function checkRatioInput(text: string): string {
  const value = text.trim()
  if (value === '') return '비율을 입력해 주세요.'
  if (!/^\d+(\.\d{1,2})?$/.test(value)) return '숫자를 소수점 둘째 자리까지 입력해 주세요.'
  if (Number(value) > 100) return '100% 이하로 입력해 주세요.'
  return ''
}

// 예측량 × 비율. 화면에 보이는 둘째 자리 값끼리 정수로 바꿔 곱해 소수 오차를 막는다.
export function calculateDemand(amount: number, ratio: number): number {
  return Math.round((Math.round(amount * 100) * Math.round(ratio * 100)) / 10000) / 100
}

export function checkTitleInput(text: string): string {
  const title = text.trim()
  if (title === '') return '제목을 입력해 주세요.'
  if ([...title].length > 100) return '제목은 100자 이하로 입력해 주세요.'
  return ''
}

export function checkMonthInput(text: string): string {
  return /^20\d{2}-(0[1-9]|1[0-2])$/.test(text) ? '' : '대상 월을 2026-12 형식으로 입력해 주세요.'
}

// 담당자가 가장 먼저 알아야 할 결론: 대안까지 써도 갈 곳이 없는 물량이 있는가
export function describeConclusion(result: SimulationResult): string {
  const left = result.alternative.unallocated_ton
  if (left > 0) return `시설 B까지 사용해도 ${formatAmount(left)}톤은 배정할 곳이 없습니다.`
  if (result.baseline.unallocated_ton > 0) return '시설 B까지 사용하면 모두 배정할 수 있습니다.'
  return '시설 A만으로 모두 배정할 수 있습니다.'
}

// "2026-12-31T11:32:13.02269" → "2026-12-31 11:32". 서버가 한국 시각으로 보내므로 변환하지 않는다.
export function formatSavedAt(value: string): string {
  return value.slice(0, 16).replace('T', ' ')
}

// 주소의 쪽 번호. 숫자가 아니거나 1보다 작으면 1쪽
export function parsePage(text: string | null): number {
  return text !== null && /^[1-9]\d{0,5}$/.test(text) ? Number(text) : 1
}

export function countPages(totalCount: number, pageSize: number): number {
  return Math.ceil(totalCount / pageSize)
}
