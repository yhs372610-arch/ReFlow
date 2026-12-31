import type { ReactNode } from 'react'
import type { SimulationPlan, SimulationResult } from '../types/api'
import { describeDifference, formatAmount, getAllocatedPercent, getAllocatedTon } from '../utils/simulation'

interface ComparisonTableProps {
  result: SimulationResult
}

// 기존안은 항상 왼쪽에 두고, 차이는 대안에만 표시한다.
export default function ComparisonTable({ result }: ComparisonTableProps) {
  const { baseline, alternative, demand_ton: demand } = result

  return (
    <div tabIndex={0} role="region" aria-label="반입안 비교표" className="overflow-x-auto">
      <table className="w-full min-w-72 table-fixed text-sm">
        <thead className="bg-page">
          <tr>
            <th scope="col" className="w-20 px-2 py-2 sm:w-28 sm:px-3 text-left font-medium text-muted">항목</th>
            <th scope="col" className="px-2 py-2 text-left font-semibold sm:px-3">기존안 <span className="font-normal text-muted">(A만 사용)</span></th>
            <th scope="col" className="px-2 py-2 text-left font-semibold sm:px-3">대안 <span className="font-normal text-muted">(A 다음 B)</span></th>
          </tr>
        </thead>
        <tbody>
          <Row title="시설 A 배정" left={showAllocation(baseline, 'A')} right={showAllocation(alternative, 'A')} />
          <Row title="시설 B 배정" left={showAllocation(baseline, 'B')} right={showAllocation(alternative, 'B')} />
          <Row
            title="총 배정"
            left={<Total value={baseline.total_allocated_ton} />}
            right={
              <Total
                value={alternative.total_allocated_ton}
                difference={describeDifference(baseline.total_allocated_ton, alternative.total_allocated_ton)}
              />
            }
          />
          <Row
            title="미배정"
            left={<Total value={baseline.unallocated_ton} />}
            right={
              <Total
                value={alternative.unallocated_ton}
                difference={describeDifference(baseline.unallocated_ton, alternative.unallocated_ton)}
              />
            }
          />
          <Row title="미배정 사유" left={<Reasons plan={baseline} />} right={<Reasons plan={alternative} />} />
          <Row
            title="배정 비율"
            left={<AllocationBar demand={demand} plan={baseline} />}
            right={<AllocationBar demand={demand} plan={alternative} />}
          />
        </tbody>
      </table>
    </div>
  )
}

function Row({ title, left, right }: { title: string; left: ReactNode; right: ReactNode }) {
  return (
    <tr className="border-t border-line align-top">
      <th scope="row" className="px-2 py-3 sm:px-3 text-left font-normal text-muted">{title}</th>
      <td className="px-2 py-3 sm:px-3">{left}</td>
      <td className="px-2 py-3 sm:px-3">{right}</td>
    </tr>
  )
}

function showAllocation(plan: SimulationPlan, facility: string): string {
  const allocated = getAllocatedTon(plan, facility)
  return allocated === null ? '사용 안 함' : `${formatAmount(allocated)}톤`
}

function Total({ value, difference }: { value: number; difference?: string }) {
  return (
    <>
      <span className="text-lg font-semibold">{formatAmount(value)}톤</span>
      {difference && (
        <span className="ml-2 inline-block rounded border border-line bg-page px-2 py-0.5 text-xs">{difference}</span>
      )}
    </>
  )
}

function Reasons({ plan }: { plan: SimulationPlan }) {
  if (plan.unallocated_reasons.length === 0) return '없음'
  return (
    <ul className="space-y-1 text-warning">
      {plan.unallocated_reasons.map((reason) => (
        <li key={reason.facility + reason.code}>시설 {reason.facility}: {reason.message}</li>
      ))}
    </ul>
  )
}

// 두 안 모두 0톤부터 같은 요청량까지를 막대 전체 길이로 쓴다. 회색은 미배정이다.
function AllocationBar({ demand, plan }: { demand: number; plan: SimulationPlan }) {
  const percent = getAllocatedPercent(demand, plan.total_allocated_ton)
  if (percent === null) return '요청량이 0톤이라 계산하지 않음'

  return (
    <>
      <div className="flex h-3 overflow-hidden rounded-sm bg-line" aria-hidden="true">
        {plan.allocations.map(({ facility, allocated_ton: allocated }) => (
          <div
            key={facility}
            className={facility === 'A' ? 'bg-brand' : 'bg-observed'}
            style={{ width: `${getAllocatedPercent(demand, allocated)}%` }}
          />
        ))}
      </div>
      <p className="mt-1 text-xs" aria-hidden="true">
        {plan.allocations.map(({ facility }) => (
          <span key={facility} className="mr-3 inline-block">
            <span className={`mr-1 inline-block size-2 ${facility === 'A' ? 'bg-brand' : 'bg-observed'}`} />
            시설 {facility}
          </span>
        ))}
        {plan.unallocated_ton > 0 && (
          <span className="inline-block"><span className="mr-1 inline-block size-2 bg-line" />미배정</span>
        )}
      </p>
      <p className="mt-1 text-xs text-muted">{formatAmount(demand)}톤 중 {formatAmount(percent)}%</p>
    </>
  )
}
