import { useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import ErrorState from '../components/ErrorState'
import MetricCard, { LoadingText, MetricValue } from '../components/MetricCard'
import WasteChart from '../components/WasteChart'
import WasteTable from '../components/WasteTable'
import { useApi } from '../hooks/useApi'
import type { AnnualWaste, Region, RegionDetail, WasteType } from '../types/api'
import { buildChartData } from '../utils/dashboard'
import { DEFAULT_REGION, WASTE_TYPE_LABELS, groupByProvince, hasMonthlyGeneral } from '../utils/region'
import { formatAmount } from '../utils/simulation'

const ANNUAL_SOURCE_URL = 'https://www.recycling-info.or.kr/sds/ntnProcessIndex.do?menuNo=M130309'
const RFID_SOURCE_URL = 'https://www.data.go.kr/data/15127528/fileData.do'
const YEONGDO_SOURCE_URL = 'https://www.data.go.kr/data/15053276/fileData.do'

// 선택한 지역은 주소(?code=26200)에 남겨 새로고침하거나 공유해도 유지된다.
export default function RegionPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const code = searchParams.get('code') || DEFAULT_REGION
  const { state, reload } = useApi<Region[]>('/api/regions')

  return (
    <>
      <title>지역별 자료 · ReFlow</title>
      <header>
        <h1 className="text-2xl font-bold">지역별 자료</h1>
        <p className="mt-1 text-sm text-muted">부산 16개 구·군과 김해시의 폐기물 자료입니다.</p>
      </header>

      <section className="mt-6 rounded-lg border border-line bg-surface p-5">
        {state.status === 'loading' && <LoadingText />}
        {state.status === 'error' && (
          <ErrorState title="지역 목록을 불러오지 못했습니다" message={state.message} onRetry={reload} />
        )}
        {state.status === 'success' && (
          <>
            <label htmlFor="region" className="block text-sm font-medium">지역</label>
            <select
              id="region"
              value={code}
              onChange={(event) => setSearchParams({ code: event.target.value })}
              className="mt-1 w-full max-w-xs rounded-md border border-control bg-surface px-3 py-2"
            >
              {/* 주소의 코드가 목록에 없으면 첫 지역이 선택된 것처럼 보이지 않게 한다. */}
              {!state.data.some((region) => region.code === code) && <option value={code}>지역을 선택하세요</option>}
              {groupByProvince(state.data).map((group) => (
                <optgroup key={group.province} label={group.province}>
                  {group.regions.map((region) => (
                    <option key={region.code} value={region.code}>{region.district}</option>
                  ))}
                </optgroup>
              ))}
            </select>
          </>
        )}
      </section>

      {/* key가 바뀌면 새로 시작하므로, 지역을 바꿀 때 이전 지역의 값이 남아 보이지 않는다. */}
      {state.status === 'success' && <RegionWaste key={code} code={code} />}
    </>
  )
}

function RegionWaste({ code }: { code: string }) {
  const { state, reload } = useApi<RegionDetail>(`/api/regions/${encodeURIComponent(code)}`)

  if (state.status === 'loading') return <div className="mt-4"><LoadingText /></div>
  if (state.status === 'error') {
    return (
      <section className="mt-4 rounded-lg border border-line bg-surface p-5">
        <ErrorState title="지역 자료를 불러오지 못했습니다" message={state.message} onRetry={reload} />
      </section>
    )
  }

  const { region, annual, monthly } = state.data
  const latest = annual.at(-1)
  return (
    <>
      <section className="mt-4 rounded-lg border border-line bg-surface p-5">
        <h2 className="font-semibold">{region.province} {region.district}</h2>
        {hasMonthlyGeneral(state.data) ? (
          <p className="mt-1 text-sm">
            월별 일반쓰레기 실적이 있어 다음 달을 예측합니다.{' '}
            <Link to="/" className="font-medium underline">예측 보기</Link>
          </p>
        ) : (
          <p className="mt-1 text-sm text-warning">
            월별 일반쓰레기 실적이 없어 다음 달 예측은 제공하지 않습니다.
          </p>
        )}
      </section>

      {latest && (
        <div className="mt-4 grid gap-4 lg:grid-cols-3">
          <MetricCard title={`${latest.year}년 생활폐기물`}>
            <MetricValue value={formatAmount(latest.total_ton)} note="혼합배출 + 재활용 + 음식물" />
          </MetricCard>
          <MetricCard title={`${latest.year}년 혼합배출`}>
            <MetricValue
              value={formatAmount(latest.mixed_ton)}
              note={`종량제봉투 등. 이 가운데 가연성 ${formatPercent(latest.burnable_percent)}`}
            />
          </MetricCard>
          <MetricCard title={`${latest.year}년 음식물`}>
            <MetricValue value={formatAmount(latest.food_ton)} note="분리배출한 음식물 전체" />
          </MetricCard>
        </div>
      )}

      {monthly.length > 0 && <MonthlySection monthly={monthly} />}
      {annual.length > 0 && <AnnualSection annual={annual} />}
    </>
  )
}

function MonthlySection({ monthly }: { monthly: RegionDetail['monthly'] }) {
  const [wasteType, setWasteType] = useState<WasteType>(monthly[0].waste_type)
  const selected = monthly.find((item) => item.waste_type === wasteType) ?? monthly[0]
  const points = buildChartData(selected.records, null, 'all')
  const isRfid = selected.waste_type === 'FOOD_RFID'

  return (
    <section className="mt-4 rounded-lg border border-line bg-surface p-5">
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <h2 className="font-semibold">
          월별 {WASTE_TYPE_LABELS[selected.waste_type]} <span className="font-normal text-muted">(단위: 톤)</span>
        </h2>
        {monthly.length > 1 && (
          <div role="group" aria-label="종류 선택" className="flex flex-wrap gap-1">
            {monthly.map((item) => (
              <button
                key={item.waste_type}
                type="button"
                aria-pressed={wasteType === item.waste_type}
                onClick={() => setWasteType(item.waste_type)}
                className={`cursor-pointer rounded-md border px-3 py-1.5 text-sm ${
                  wasteType === item.waste_type
                    ? 'border-brand bg-brand font-semibold text-white'
                    : 'border-control bg-surface hover:bg-page'
                }`}
              >
                {WASTE_TYPE_LABELS[item.waste_type]}
              </button>
            ))}
          </div>
        )}
      </div>
      <WasteChart points={points} />
      <WasteTable points={points} />
      <p className="mt-4 text-xs text-muted">
        {points[0].month} ~ {points[points.length - 1].month}.{' '}
        {isRfid && 'RFID 종량기로 잰 양이며 전체 음식물의 일부입니다. 자료가 없는 달은 선을 끊어 표시합니다. '}
        출처:{' '}
        <a href={isRfid ? RFID_SOURCE_URL : YEONGDO_SOURCE_URL} target="_blank" rel="noreferrer" className="underline">
          {isRfid ? '한국환경공단 RFID 음식물 자료' : '공공데이터포털 영도구 자료'}
        </a>
      </p>
    </section>
  )
}

function AnnualSection({ annual }: { annual: AnnualWaste[] }) {
  return (
    <section className="mt-4 rounded-lg border border-line bg-surface p-5">
      <h2 className="font-semibold">연간 생활폐기물 <span className="font-normal text-muted">(단위: 톤)</span></h2>
      <div tabIndex={0} role="region" aria-label="연간 생활폐기물 표" className="mt-3 overflow-x-auto">
        <table className="w-full min-w-xl text-sm">
          <thead className="bg-page text-muted">
            <tr>
              <th scope="col" className="px-3 py-2 text-left font-medium">연도</th>
              <th scope="col" className="px-3 py-2 text-right font-medium">전체</th>
              <th scope="col" className="px-3 py-2 text-right font-medium">혼합배출</th>
              <th scope="col" className="px-3 py-2 text-right font-medium">가연성 비율</th>
              <th scope="col" className="px-3 py-2 text-right font-medium">재활용</th>
              <th scope="col" className="px-3 py-2 text-right font-medium">음식물</th>
            </tr>
          </thead>
          <tbody>
            {[...annual].reverse().map((row) => (
              <tr key={row.year} className="border-t border-line">
                <th scope="row" className="px-3 py-2 text-left font-normal">{row.year}</th>
                <td className="px-3 py-2 text-right">{formatAmount(row.total_ton)}</td>
                <td className="px-3 py-2 text-right">{formatAmount(row.mixed_ton)}</td>
                <td className="px-3 py-2 text-right">{formatPercent(row.burnable_percent)}</td>
                <td className="px-3 py-2 text-right">{formatAmount(row.recyclable_ton)}</td>
                <td className="px-3 py-2 text-right">{formatAmount(row.food_ton)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <p className="mt-4 text-xs text-muted">
        가연성 비율은 해마다 크게 달라 소각 대상 비율로 바로 쓰지 말고 참고만 하세요. 2020년은 부산 전체 합계가 다음
        해보다 46% 많습니다. 이유를 확인하지 못해 다른 해와 비교할 때 주의가 필요합니다. 월별 자료와는 집계 기준이
        다릅니다. 출처:{' '}
        <a href={ANNUAL_SOURCE_URL} target="_blank" rel="noreferrer" className="underline">
          한국환경공단 전국폐기물통계
        </a>
      </p>
    </section>
  )
}

function formatPercent(value: number | null): string {
  return value === null ? '자료 없음' : `${value.toFixed(1)}%`
}
