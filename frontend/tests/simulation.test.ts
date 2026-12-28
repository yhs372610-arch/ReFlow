import assert from 'node:assert/strict'
import { test } from 'node:test'
import {
  checkTonInput, describeDifference, formatAmount, getAllocatedPercent, getAllocatedTon,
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
