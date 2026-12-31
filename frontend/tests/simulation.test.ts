import assert from 'node:assert/strict'
import { test } from 'node:test'
import {
  calculateDemand, checkMonthInput, checkRatioInput, checkTitleInput, checkTonInput, countPages, describeConclusion,
  describeDifference, formatAmount, formatSavedAt, getAllocatedPercent, getAllocatedTon, parsePage,
} from '../src/utils/simulation.ts'

test('올바른 톤 입력은 통과한다', () => {
  for (const text of ['0', '100', ' 80 ', '10.25', '1000000']) assert.equal(checkTonInput(text), '')
})

test('잘못된 톤 입력은 이유를 알려준다', () => {
  assert.equal(checkTonInput(''), '값을 입력해 주세요.')
  assert.equal(checkTonInput('  '), '값을 입력해 주세요.')
  assert.equal(checkTonInput('-1'), '0 이상의 값을 입력해 주세요.')
  assert.equal(checkTonInput('abc'), '숫자만 입력해 주세요.')
  assert.equal(checkTonInput('1e5'), '숫자만 입력해 주세요.')
  assert.equal(checkTonInput('1.234'), '소수점 둘째 자리까지 입력할 수 있습니다.')
  assert.equal(checkTonInput('1000001'), '1,000,000톤 이하로 입력해 주세요.')
})

test('대안의 차이를 부호와 함께 표시한다', () => {
  assert.equal(describeDifference(80, 90), '기존안보다 +10')
  assert.equal(describeDifference(20, 10), '기존안보다 -10')
  assert.equal(describeDifference(80, 80), '기존안과 같음')
  assert.equal(describeDifference(0.1, 0.3), '기존안보다 +0.2')
})

test('요청량이 0톤이면 비율을 계산하지 않는다', () => {
  assert.equal(getAllocatedPercent(0, 0), null)
  assert.equal(getAllocatedPercent(200, 90), 45)
})

test('계획에 없는 시설은 0톤이 아니라 null이다', () => {
  const plan = {
    allocations: [{ facility: 'A', allocated_ton: 0 }],
    total_allocated_ton: 0, unallocated_ton: 0, unallocated_reasons: [],
  }
  assert.equal(getAllocatedTon(plan, 'A'), 0)
  assert.equal(getAllocatedTon(plan, 'B'), null)
  assert.equal(formatAmount(1234.5), '1,234.5')
})

test('예측량에 비율을 곱해 둘째 자리까지 계산한다', () => {
  assert.equal(calculateDemand(828.53, 85), 704.25)
  assert.equal(calculateDemand(828.5349, 100), 828.53)
  assert.equal(calculateDemand(828.53, 0), 0)
  // 1.005 * 100은 100.49999...라 그냥 반올림하면 1이 된다.
  assert.equal(calculateDemand(2.01, 50), 1.01)
})

test('비율은 0~100이고 둘째 자리까지 입력한다', () => {
  for (const text of ['0', '85', '99.99', '100']) assert.equal(checkRatioInput(text), '')
  for (const text of ['', '-1', '100.01', '101', '85%', '1.234']) assert.notEqual(checkRatioInput(text), '')
})

test('저장할 제목과 대상 월을 서버와 같은 규칙으로 검사한다', () => {
  assert.notEqual(checkTitleInput('   '), '')
  assert.equal(checkTitleInput('😀'.repeat(100)), '')
  assert.notEqual(checkTitleInput('가'.repeat(101)), '')
  assert.equal(checkMonthInput('2026-12'), '')
  for (const text of ['', '2026-13', '2026-1', '1999-12']) assert.notEqual(checkMonthInput(text), '')
})

test('결론은 배정할 곳이 없는 물량을 먼저 알린다', () => {
  const plan = (left: number) => ({
    allocations: [], total_allocated_ton: 100 - left, unallocated_ton: left, unallocated_reasons: [],
  })
  const result = (a: number, b: number) => ({ demand_ton: 100, unit: 'ton', baseline: plan(a), alternative: plan(b) })
  assert.equal(describeConclusion(result(20, 10)), '시설 B까지 사용해도 10톤은 배정할 곳이 없습니다.')
  assert.equal(describeConclusion(result(20, 0)), '시설 B까지 사용하면 모두 배정할 수 있습니다.')
  assert.equal(describeConclusion(result(0, 0)), '시설 A만으로 모두 배정할 수 있습니다.')
})

test('저장 시각과 쪽 번호를 표시용으로 바꾼다', () => {
  assert.equal(formatSavedAt('2026-12-31T11:32:13.02269'), '2026-12-31 11:32')
  assert.equal(parsePage('3'), 3)
  for (const text of [null, '', '0', '-1', 'abc', '1.5']) assert.equal(parsePage(text), 1)
  assert.equal(countPages(20, 20), 1)
  assert.equal(countPages(21, 20), 2)
})
