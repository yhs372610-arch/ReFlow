import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { postJson } from '../api/reflowApi'
import ComparisonTable from '../components/ComparisonTable'
import FacilityFields from '../components/FacilityFields'
import type { FacilityInput } from '../components/FacilityFields'
import TonField from '../components/TonField'
import type { SimulationFacility, SimulationResult } from '../types/api'
import { checkTonInput, formatAmount } from '../utils/simulation'

// PRD 6장의 가상 기본값. 실제 시설의 용량이나 계약 조건이 아니다.
const DEFAULT_A: FacilityInput = { capacity: '80', contract: '80', eligible: true }
const DEFAULT_B: FacilityInput = { capacity: '30', contract: '10', eligible: true }

function toRequest(facility: FacilityInput): SimulationFacility {
  return {
    remaining_capacity_ton: Number(facility.capacity),
    contract_remaining_ton: Number(facility.contract),
    eligible: facility.eligible,
  }
}

export default function SimulationPage() {
  const [demand, setDemand] = useState('100')
  const [facilityA, setFacilityA] = useState(DEFAULT_A)
  const [facilityB, setFacilityB] = useState(DEFAULT_B)
  const [showErrors, setShowErrors] = useState(false)
  const [loading, setLoading] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')
  const [result, setResult] = useState<SimulationResult | null>(null)

  // 입력을 바꾸면 이전 결과를 지운다. 바뀐 입력과 옛 결과가 함께 보이면 잘못 읽을 수 있다.
  function clearResult() {
    setResult(null)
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
      const response = await postJson<SimulationResult>('/api/simulations/compare', {
        demand_ton: Number(demand),
        facility_a: toRequest(facilityA),
        facility_b: toRequest(facilityB),
      })
      setResult(response)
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
          <div>
            <TonField
              id="demand"
              label="월간 소각 대상량"
              value={demand}
              error={showErrors ? checkTonInput(demand) : ''}
              onChange={(value) => { setDemand(value); clearResult() }}
            />
            <p className="mt-1 text-sm text-muted">일반쓰레기 예측값과 별개인 가상 입력입니다.</p>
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
        <p role="status" className="mt-1 mb-4 text-sm text-muted">
          {result
            ? `요청량 ${formatAmount(result.demand_ton)}톤 기준. 미배정량은 기존안 ${formatAmount(result.baseline.unallocated_ton)}톤, 대안 ${formatAmount(result.alternative.unallocated_ton)}톤입니다.`
            : '조건을 입력하고 비교하기를 누르면 결과가 표시됩니다.'}
        </p>
        {result && <ComparisonTable result={result} />}
      </section>
    </>
  )
}
