import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { Link, useSearchParams } from 'react-router'
import { postJson } from '../api/reflowApi'
import ComparisonTable from '../components/ComparisonTable'
import FacilityFields from '../components/FacilityFields'
import type { FacilityInput } from '../components/FacilityFields'
import ForecastDemand from '../components/ForecastDemand'
import type { ForecastBasis } from '../components/ForecastDemand'
import SavePanel from '../components/SavePanel'
import TonField from '../components/TonField'
import type { SimulationFacility, SimulationRequest, SimulationResult } from '../types/api'
import { formatTon, nextMonth } from '../utils/dashboard'
import { checkTonInput, describeConclusion, formatAmount } from '../utils/simulation'

// 가상 기본값. 실제 시설의 용량이나 계약 조건이 아니다.
const DEFAULT_A: FacilityInput = { capacity: '80', contract: '80', eligible: true }
const DEFAULT_B: FacilityInput = { capacity: '30', contract: '10', eligible: true }
// 예측으로 시작할 때는 가상 기본값이 실제 조건처럼 섞이지 않도록 비워 둔다.
const EMPTY: FacilityInput = { capacity: '', contract: '', eligible: false }

function toRequest(facility: FacilityInput): SimulationFacility {
  return {
    remaining_capacity_ton: Number(facility.capacity),
    contract_remaining_ton: Number(facility.contract),
    eligible: facility.eligible,
  }
}

// "2026-12" 형식의 다음 달
function getNextMonth(): string {
  const today = new Date()
  return nextMonth(`${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}`)
}

export default function SimulationPage() {
  const [searchParams] = useSearchParams()
  const fromForecast = searchParams.get('from') === 'forecast'

  // key가 바뀌면 입력을 새로 시작한다. 두 방식의 값이 섞이지 않는다.
  return <SimulationForm key={String(fromForecast)} fromForecast={fromForecast} />
}

function SimulationForm({ fromForecast }: { fromForecast: boolean }) {
  const [demand, setDemand] = useState(fromForecast ? '' : '100')
  const [basis, setBasis] = useState<ForecastBasis | null>(null)
  const [facilityA, setFacilityA] = useState(fromForecast ? EMPTY : DEFAULT_A)
  const [facilityB, setFacilityB] = useState(fromForecast ? EMPTY : DEFAULT_B)
  const [showErrors, setShowErrors] = useState(false)
  const [loading, setLoading] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')
  const [compared, setCompared] = useState<{ request: SimulationRequest; result: SimulationResult } | null>(null)
  const result = compared?.result

  // 입력을 바꾸면 이전 결과를 지운다. 바뀐 입력과 옛 결과가 함께 보이면 잘못 읽을 수 있다.
  function clearResult() {
    setCompared(null)
    setErrorMessage('')
  }

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    setShowErrors(true)
    clearResult()

    const texts = [demand, facilityA.capacity, facilityA.contract, facilityB.capacity, facilityB.contract]
    if (texts.some((text) => checkTonInput(text) !== '')) {
      setErrorMessage('입력값을 확인해 주세요.')
      return
    }

    setLoading(true)
    try {
      const request = {
        demand_ton: Number(demand),
        facility_a: toRequest(facilityA),
        facility_b: toRequest(facilityB),
      }
      const response = await postJson<SimulationResult>('/api/simulations/compare', request)
      setCompared({ request, result: response })
    } catch (error) {
      setErrorMessage(error instanceof Error ? error.message : '비교하지 못했습니다.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <>
      <title>반입안 비교 · ReFlow</title>
      <header>
        <h1 className="text-2xl font-bold">반입안 비교</h1>
        <p className="mt-2 text-sm">
          <span className="mr-2 inline-block rounded border border-warning px-2 py-0.5 font-semibold text-warning">가상 시뮬레이션</span>
          실제 시설의 용량이나 계약 조건이 아닙니다.
        </p>
      </header>

      <form onSubmit={handleSubmit} noValidate className="mt-6 rounded-lg border border-line bg-surface p-5">
        {/* 계산하는 동안 입력이 바뀌어 결과와 어긋나지 않도록 전체를 잠근다. */}
        <fieldset disabled={loading} className="space-y-5">
          <legend className="sr-only">가상 조건 입력</legend>
          {fromForecast && (
            <ForecastDemand onChange={(value, newBasis) => { setDemand(value); setBasis(newBasis); clearResult() }} />
          )}
          <div>
            <TonField
              id="demand"
              label="월간 소각 대상량"
              value={demand}
              error={showErrors ? checkTonInput(demand) : ''}
              onChange={(value) => { setDemand(value); setBasis(null); clearResult() }}
            />
            <p className="mt-1 text-sm text-muted">
              {fromForecast
                ? <>계산된 값을 직접 고칠 수도 있습니다. <Link to="/simulation" className="underline">예시 값으로 시작하기</Link></>
                : <>예측값과 별개인 가상 입력입니다. <Link to="/simulation?from=forecast" className="underline">다음 달 예측으로 계산하기</Link></>}
            </p>
          </div>
          <FacilityFields
            name="A"
            value={facilityA}
            showErrors={showErrors}
            onChange={(value) => { setFacilityA(value); clearResult() }}
          />
          <FacilityFields
            name="B"
            value={facilityB}
            showErrors={showErrors}
            onChange={(value) => { setFacilityB(value); clearResult() }}
          />
          <button
            type="submit"
            className="cursor-pointer rounded-md bg-brand px-5 py-2.5 font-semibold text-white disabled:cursor-default disabled:bg-muted"
          >
            {loading ? '계산 중' : '비교하기'}
          </button>
        </fieldset>
        {errorMessage !== '' && <p role="alert" className="mt-3 text-sm font-medium text-danger">{errorMessage}</p>}
      </form>

      <section className="mt-4 rounded-lg border border-line bg-surface p-5">
        <h2 className="font-semibold">비교 결과</h2>
        <div role="status" className="mt-1 mb-4">
          {result ? (
            <>
              <p className="text-lg font-semibold">{describeConclusion(result)}</p>
              <p className="mt-1 text-sm text-muted">
                요청량 {formatAmount(result.demand_ton)}톤 기준. 미배정량은 기존안 {formatAmount(result.baseline.unallocated_ton)}톤, 대안 {formatAmount(result.alternative.unallocated_ton)}톤입니다.
              </p>
            </>
          ) : (
            <p className="text-sm text-muted">조건을 입력하고 비교하기를 누르면 결과가 표시됩니다.</p>
          )}
        </div>
        {compared && (
          <>
            <ComparisonTable result={compared.result} />
            {/* 요청량을 어떻게 정했는지 이력에서 알 수 있도록 기본 제목에 근거를 적는다. */}
            <SavePanel
              request={compared.request}
              defaultMonth={basis?.month ?? getNextMonth()}
              defaultTitle={basis
                ? `${basis.month} 반입계획 (예측 ${formatTon(basis.amount)}톤의 ${basis.ratio}%)`
                : ''}
            />
          </>
        )}
      </section>
    </>
  )
}
