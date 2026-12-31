import assert from 'node:assert/strict'
import { test } from 'node:test'
import type { RegionDetail } from '../src/types/api.ts'
import { groupByProvince, hasMonthlyGeneral } from '../src/utils/region.ts'

const busan = { code: '26110', province: '부산광역시', district: '중구' }
const yeongdo = { code: '26200', province: '부산광역시', district: '영도구' }
const gimhae = { code: '48250', province: '경상남도', district: '김해시' }

test('지역을 시·도별로 묶고 순서를 유지한다', () => {
  assert.deepEqual(groupByProvince([busan, yeongdo, gimhae]), [
    { province: '부산광역시', regions: [busan, yeongdo] },
    { province: '경상남도', regions: [gimhae] },
  ])
  assert.deepEqual(groupByProvince([]), [])
})

test('RFID 음식물만 있는 지역은 월별 일반쓰레기가 없다고 본다', () => {
  const detail: RegionDetail = { region: gimhae, annual: [], monthly: [{ waste_type: 'FOOD_RFID', records: [] }] }
  assert.equal(hasMonthlyGeneral(detail), false)
  detail.monthly.unshift({ waste_type: 'GENERAL', records: [] })
  assert.equal(hasMonthlyGeneral(detail), true)
})
