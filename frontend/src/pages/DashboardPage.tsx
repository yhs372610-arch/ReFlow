import { useState } from 'react'
import { Link } from 'react-router'
import ErrorState from '../components/ErrorState'
import MetricCard, { LoadingText, MetricValue } from '../components/MetricCard'
import ModelInfoPanel from '../components/ModelInfoPanel'
import WasteChart from '../components/WasteChart'
import WasteTable from '../components/WasteTable'
import { useApi } from '../hooks/useApi'
import type { ModelInfo, PredictNext, WasteHistory } from '../types/api'
import { buildChartData, describeChange, formatTon } from '../utils/dashboard'
import type { PeriodOption } from '../utils/dashboard'

const SOURCE_URL = 'https://www.data.go.kr/data/15053276/fileData.do'

const PERIODS: { value: PeriodOption; label: string }[] = [
  { value: 6, label: '6개월' },
  { value: 12, label: '12개월' },
  { value: 'all', label: '전체' },
]

export default function DashboardPage() {
  const history = useApi<WasteHistory>('/api/waste/history')
  const predict = useApi<PredictNext>('/api/predict/next')
  const model = useApi<ModelInfo>('/api/model/info')
  const [period, setPeriod] = useState<PeriodOption>(12)

  // 성공했을 때만 값이 있고, 로딩·실패 상태에서는 null이다.
  const historyData = history.state.status === 'success' ? history.state.data : null
  const predictData = predict.state.status === 'success' ? predict.state.data : null
  const modelData = model.state.status === 'success' ? model.state.data : null

  // 실적과 예측이 서로 다른 데이터로 만들어졌다면 함께 비교하지 않는다.
  const versionMismatch =
    historyData !== null && predictData !== null && historyData.data_version !== predictData.data_version

  const latest = historyData?.records.find((record) => record.date === historyData.observed_through)
  const latestAmount = latest?.amount_ton ?? null
  const usedModel = modelData?.evaluation.comparison.find((row) => row.model === modelData.model)
  const points = historyData
    ? buildChartData(historyData.records, versionMismatch ? null : predictData, period)
    : []

  function reloadAll() {
    history.reload()
    predict.reload()
    model.reload()
  }

  function reloadHistoryAndPredict() {
    history.reload()
    predict.reload()
  }

  // 지역 이름은 먼저 성공한 응답에서 가져온다.
  const region = historyData ?? predictData
  const header = (
    <header>
      <title>운영 대시보드 · ReFlow</title>
      <h1 className="text-2xl font-bold">운영 대시보드</h1>
      <p className="mt-1 flex flex-wrap gap-x-4 text-sm text-muted">
        {region && <span>{region.province} {region.district} · {region.waste_type}</span>}
        {historyData?.observed_through && <span>관측 기준 {historyData.observed_through}</span>}
        {predictData && !versionMismatch && <span>예측 대상 {predictData.forecast_month}</span>}
      </p>
    </header>
  )

  if (history.state.status === 'error' && predict.state.status === 'error' && model.state.status === 'error') {
    return (
      <>
        {header}
        <section className="mt-6 rounded-lg border border-line bg-surface p-6">
          <ErrorState title="예측 서버에 연결할 수 없습니다" message={history.state.message} onRetry={reloadAll} />
        </section>
      </>
    )
  }

  return (
    <>
      {header}

      <div className="mt-6 grid gap-4 lg:grid-cols-3">
        <MetricCard title={`최근 실적 ${historyData?.observed_through ?? ''}`}>
          {history.state.status === 'loading' && <LoadingText />}
          {history.state.status === 'error' && (
            <ErrorState title="실적을 불러오지 못했습니다" message={history.state.message} onRetry={history.reload} />
          )}
          {historyData && (latestAmount === null
            ? <p className="text-muted">표시할 실적이 없습니다</p>
            : <MetricValue value={formatTon(latestAmount)} note="관측값" />)}
        </MetricCard>

        <MetricCard title={`다음 달 예측 ${predictData && !versionMismatch ? predictData.forecast_month : ''}`}>
          {predict.state.status === 'loading' && <LoadingText />}
          {predict.state.status === 'error' && (
            <ErrorState title="예측을 불러오지 못했습니다" message={predict.state.message} onRetry={predict.reload} />
          )}
          {versionMismatch && (
            <ErrorState
              title="데이터 갱신이 필요합니다"
              message="실적과 예측의 데이터 버전이 달라 예측을 표시하지 않습니다."
              onRetry={reloadHistoryAndPredict}
            />
          )}
          {predictData && !versionMismatch && (
            <>
              <MetricValue
                value={formatTon(predictData.predict_amount_ton)}
                note={latestAmount === null
                  ? '전월 실적이 없어 비교할 수 없습니다'
                  : `전월 대비 ${describeChange(latestAmount, predictData.predict_amount_ton)}`}
              />
              <Link
                to="/simulation?from=forecast"
                className="mt-3 inline-block rounded-md bg-brand px-4 py-2 text-sm font-semibold text-white"
              >
                이 예측으로 반입안 만들기
              </Link>
            </>
          )}
        </MetricCard>

        <MetricCard title="과거 평균 오차">
          {model.state.status === 'loading' && <LoadingText />}
          {model.state.status === 'error' && (
            <ErrorState title="모델 정보를 불러오지 못했습니다" message={model.state.message} onRetry={model.reload} />
          )}
          {modelData && (usedModel
            ? <MetricValue
                value={formatTon(usedModel.test_mae)}
                note={`${modelData.evaluation.test_period.start} ~ ${modelData.evaluation.test_period.end} 테스트 MAE. 앞으로의 오차를 보장하지 않습니다.`}
              />
            : <p className="text-muted">평가 정보가 없습니다</p>)}
        </MetricCard>
      </div>

      <section className="mt-4 rounded-lg border border-line bg-surface p-5">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
          <h2 className="font-semibold">월별 배출량 <span className="font-normal text-muted">(단위: 톤)</span></h2>
          <div role="group" aria-label="기간 선택" className="flex gap-1">
            {PERIODS.map((option) => (
              <button
                key={option.label}
                type="button"
                aria-pressed={period === option.value}
                onClick={() => setPeriod(option.value)}
                className={`cursor-pointer rounded-md border px-3 py-1.5 text-sm ${
                  period === option.value
                    ? 'border-brand bg-brand font-semibold text-white'
                    : 'border-control bg-surface hover:bg-page'
                }`}
              >
                {option.label}
              </button>
            ))}
          </div>
        </div>

        {history.state.status === 'loading' && <div className="h-80"><LoadingText /></div>}
        {history.state.status === 'error' && (
          <p className="text-muted">실적을 불러오지 못해 차트를 표시할 수 없습니다.</p>
        )}
        {historyData && points.length === 0 && <p className="text-muted">표시할 실적이 없습니다</p>}
        {historyData && points.length > 0 && (
          <>
            <WasteChart points={points} />
            <WasteTable points={points} />
          </>
        )}
        {historyData && (
          <p className="mt-4 text-xs text-muted">
            출처:{' '}
            <a href={SOURCE_URL} target="_blank" rel="noreferrer" className="underline">
              공공데이터포털 영도구 자료
            </a>{' '}
            · 데이터 버전 <span title={historyData.data_version}>{historyData.data_version.slice(0, 8)}</span>
          </p>
        )}
      </section>

      {modelData && <div className="mt-4"><ModelInfoPanel info={modelData} /></div>}
    </>
  )
}
