import { Link, useParams } from 'react-router'
import ComparisonTable from '../components/ComparisonTable'
import ErrorState from '../components/ErrorState'
import { useApi } from '../hooks/useApi'
import type { SavedSimulation, SimulationFacility } from '../types/api'
import { describeConclusion, formatAmount, formatSavedAt } from '../utils/simulation'

export default function HistoryDetailPage() {
  const { id = '' } = useParams()
  const { state, reload } = useApi<SavedSimulation>(`/api/simulations/${encodeURIComponent(id)}`)

  return (
    <>
      <title>저장한 반입안 · ReFlow</title>
      <Link to="/history" className="text-sm underline">저장한 반입안 목록</Link>
      {state.status === 'loading' && <p className="mt-4 text-muted">불러오는 중</p>}
      {state.status === 'error' && (
        <section className="mt-4 rounded-lg border border-line bg-surface p-5">
          <ErrorState title="반입안을 불러오지 못했습니다" message={state.message} onRetry={reload} />
        </section>
      )}
      {state.status === 'success' && <Detail simulation={state.data} />}
    </>
  )
}

function Detail({ simulation }: { simulation: SavedSimulation }) {
  return (
    <>
      <header className="mt-2">
        <h1 className="text-2xl font-bold wrap-anywhere">{simulation.title}</h1>
        <p className="mt-2 text-sm text-muted">
          <span className="mr-2 inline-block rounded border border-warning px-2 py-0.5 font-semibold text-warning">가상 시뮬레이션</span>
          대상 월 {simulation.target_month} · {formatSavedAt(simulation.created_at)} 저장
        </p>
      </header>

      <section className="mt-6 rounded-lg border border-line bg-surface p-5">
        <h2 className="font-semibold">입력 조건</h2>
        <p className="mt-1 text-sm">월간 소각 대상량 {formatAmount(simulation.result.demand_ton)}톤</p>
        <div tabIndex={0} role="region" aria-label="시설 조건 표" className="mt-3 overflow-x-auto">
          <table className="w-full max-w-2xl text-sm">
            <thead className="bg-page text-muted">
              <tr>
                <th scope="col" className="px-3 py-2 text-left font-medium">시설</th>
                <th scope="col" className="px-3 py-2 text-right font-medium">잔여용량(톤)</th>
                <th scope="col" className="px-3 py-2 text-right font-medium">계약 잔여(톤)</th>
                <th scope="col" className="px-3 py-2 text-left font-medium">반입 자격</th>
              </tr>
            </thead>
            <tbody>
              <FacilityRow name="A" facility={simulation.facility_a} />
              <FacilityRow name="B" facility={simulation.facility_b} />
            </tbody>
          </table>
        </div>
      </section>

      <section className="mt-4 rounded-lg border border-line bg-surface p-5">
        <h2 className="font-semibold">저장 당시 비교 결과</h2>
        <p className="mt-1 mb-4">{describeConclusion(simulation.result)}</p>
        <ComparisonTable result={simulation.result} />
      </section>
    </>
  )
}

function FacilityRow({ name, facility }: { name: string; facility: SimulationFacility }) {
  return (
    <tr className="border-t border-line">
      <th scope="row" className="px-3 py-2 text-left font-normal">시설 {name}</th>
      <td className="px-3 py-2 text-right">{formatAmount(facility.remaining_capacity_ton)}</td>
      <td className="px-3 py-2 text-right">{formatAmount(facility.contract_remaining_ton)}</td>
      <td className="px-3 py-2">{facility.eligible ? '확인됨' : '미확인'}</td>
    </tr>
  )
}
