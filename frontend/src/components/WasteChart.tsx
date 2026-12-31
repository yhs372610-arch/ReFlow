import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import type { ChartPoint } from '../utils/dashboard'
import { formatTon, getAxisTicks } from '../utils/dashboard'

interface WasteChartProps {
  points: ChartPoint[]
}

interface PointProps {
  cx?: number
  cy?: number
  payload?: ChartPoint
}

export default function WasteChart({ points }: WasteChartProps) {
  const ticks = getAxisTicks(points)
  const hasForecast = points.some((point) => point.isForecast)
  // 예측이 관측보다 높으면 예측 이름표를 위, 관측 이름표를 아래에 써서 겹치지 않게 한다.
  const forecastPoint = points.find((point) => point.isForecast)
  const lastObserved = points.findLast((point) => point.observed !== null)?.observed ?? 0
  const forecastIsHigher = (forecastPoint?.forecast ?? 0) > lastObserved
  const lastObservedMonth = points.findLast((point) => point.observed !== null)?.month

  // 마지막 관측점에만 값과 이름을 쓴다. 앞뒤가 모두 빈 달이면 선이 없으므로 점만 찍는다.
  function drawObservedPoint({ cx, cy, payload }: PointProps) {
    if (!payload || cx === undefined || cy === undefined || payload.observed === null) return <g />
    const index = points.findIndex((point) => point.month === payload.month)
    const isLast = payload.month === lastObservedMonth
    const isAlone = points[index - 1]?.observed == null && points[index + 1]?.observed == null
    if (!isLast && !isAlone) return <g key={payload.month} />

    return (
      <g key={payload.month}>
        <circle cx={cx} cy={cy} r={5} fill="var(--color-observed)" stroke="var(--color-surface)" strokeWidth={2} />
        {isLast && (
          <text x={cx + 4} y={forecastIsHigher ? cy + 26 : cy - 14} textAnchor="end" className="chart-label">
            관측 {formatTon(payload.observed)}
          </text>
        )}
      </g>
    )
  }

  // 예측점은 마름모로 그려 색을 구분하기 어려워도 관측점과 다르게 보이게 한다.
  function drawForecastPoint({ cx, cy, payload }: PointProps) {
    if (!payload?.isForecast || payload.forecast === null || cx === undefined || cy === undefined) {
      return <g key={`${payload?.month}-none`} />
    }
    return (
      <g key={payload.month}>
        <path
          d={`M${cx} ${cy - 7} L${cx + 7} ${cy} L${cx} ${cy + 7} L${cx - 7} ${cy} Z`}
          fill="var(--color-forecast)"
          stroke="var(--color-surface)"
          strokeWidth={2}
        />
        <text x={cx + 8} y={forecastIsHigher ? cy - 14 : cy + 26} textAnchor="end" className="chart-label">
          예측 {formatTon(payload.forecast)}
        </text>
      </g>
    )
  }

  return (
    <div>
      <ul className="flex flex-wrap gap-x-5 gap-y-1 text-sm text-muted" aria-label="범례">
        <li className="flex items-center gap-2">
          <svg width="28" height="12" aria-hidden="true">
            <line x1="0" y1="6" x2="28" y2="6" stroke="var(--color-observed)" strokeWidth="2" />
            <circle cx="14" cy="6" r="4" fill="var(--color-observed)" />
          </svg>
          관측 실적
        </li>
        {hasForecast && (
          <li className="flex items-center gap-2">
            <svg width="28" height="12" aria-hidden="true">
              <line x1="0" y1="6" x2="28" y2="6" stroke="var(--color-forecast)" strokeWidth="2" strokeDasharray="5 4" />
              <path d="M14 1 L19 6 L14 11 L9 6 Z" fill="var(--color-forecast)" />
            </svg>
            다음 달 예측
          </li>
        )}
      </ul>

      <div className="mt-3 h-72 lg:h-80">
        <ResponsiveContainer width="100%" height="100%">
          <LineChart
            data={points}
            margin={{ top: 16, right: 20, bottom: 4, left: 0 }}
            title="월별 배출량 선 차트. 같은 값을 아래 표로 볼 수 있습니다."
          >
            <CartesianGrid vertical={false} stroke="var(--color-line)" />
            <XAxis
              dataKey="month"
              minTickGap={24}
              tickLine={false}
              tick={{ fill: 'var(--color-muted)', fontSize: 12 }}
              stroke="var(--color-control)"
            />
            <YAxis
              domain={[ticks[0], ticks[ticks.length - 1]]}
              ticks={ticks}
              width={52}
              tickFormatter={(value: number) => value.toLocaleString('ko-KR')}
              tickLine={false}
              axisLine={false}
              tick={{ fill: 'var(--color-muted)', fontSize: 12 }}
            />
            <Tooltip
              isAnimationActive={false}
              cursor={{ stroke: 'var(--color-control)' }}
              content={({ active, payload }) => (
                <ChartTooltip point={active ? (payload[0]?.payload as ChartPoint | undefined) : undefined} />
              )}
            />
            <Line
              dataKey="observed"
              type="linear"
              stroke="var(--color-observed)"
              strokeWidth={2}
              connectNulls={false}
              dot={drawObservedPoint}
              isAnimationActive={false}
            />
            <Line
              dataKey="forecast"
              type="linear"
              stroke="var(--color-forecast)"
              strokeWidth={2}
              strokeDasharray="5 4"
              connectNulls={false}
              dot={drawForecastPoint}
              activeDot={false}
              isAnimationActive={false}
            />
          </LineChart>
        </ResponsiveContainer>
      </div>
      {ticks[0] > 0 && <p className="mt-1 text-xs text-muted">세로축은 0부터 시작하지 않습니다.</p>}
    </div>
  )
}

function ChartTooltip({ point }: { point: ChartPoint | undefined }) {
  if (!point) return null
  const value = point.isForecast ? point.forecast : point.observed

  return (
    <div className="rounded-md border border-line bg-surface px-3 py-2 text-sm shadow-sm">
      <p className="font-semibold">{value === null ? '자료 없음' : `${formatTon(value)}톤`}</p>
      <p className="text-muted">
        {point.month} {point.isForecast ? '예측' : '관측'}
      </p>
    </div>
  )
}
