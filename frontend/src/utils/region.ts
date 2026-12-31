import type { Region, RegionDetail, WasteType } from '../types/api.ts'

export const DEFAULT_REGION = '26200' // 예측 모델이 있는 영도구

export const WASTE_TYPE_LABELS: Record<WasteType, string> = {
  GENERAL: '일반쓰레기',
  FOOD: '음식물쓰레기',
  RECYCLABLE: '재활용품',
  FOOD_RFID: '음식물(RFID)',
}

// 시·도별로 묶는다. 서버가 보낸 순서를 유지한다.
export function groupByProvince(regions: Region[]): { province: string; regions: Region[] }[] {
  const groups: { province: string; regions: Region[] }[] = []
  for (const region of regions) {
    const group = groups.find((item) => item.province === region.province)
    if (group) group.regions.push(region)
    else groups.push({ province: region.province, regions: [region] })
  }
  return groups
}

// 다음 달 일반쓰레기를 예측하려면 월별 일반쓰레기 실적이 있어야 한다.
export function hasMonthlyGeneral(detail: RegionDetail): boolean {
  return detail.monthly.some((item) => item.waste_type === 'GENERAL')
}
