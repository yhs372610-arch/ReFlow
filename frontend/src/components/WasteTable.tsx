import type { ChartPoint } from '../utils/dashboard'
import { formatTon } from '../utils/dashboard'

interface WasteTableProps {
  points: ChartPoint[]
}

// 차트와 같은 값을 최신 월부터 보여주는 표.
export default function WasteTable({ points }: WasteTableProps) {
  return (
    <details className="mt-4">
      <summary className="cursor-pointer font-medium">표로 보기</summary>
      <div tabIndex={0} role="region" aria-label="월별 배출량 표" className="mt-3 max-h-80 overflow-auto border-y border-line">
        <table className="w-full text-sm">
          <thead className="sticky top-0 bg-page text-muted">
            <tr>
              <th scope="col" className="px-3 py-2 text-left font-medium">월</th>
              <th scope="col" className="px-3 py-2 text-left font-medium">구분</th>
              <th scope="col" className="px-3 py-2 text-right font-medium">배출량(톤)</th>
            </tr>
          </thead>
          <tbody>
            {[...points].reverse().map((point) => {
              const value = point.isForecast ? point.forecast : point.observed
              return (
                <tr key={point.month} className="border-t border-line">
                  <th scope="row" className="px-3 py-2 text-left font-normal">{point.month}</th>
                  <td className="px-3 py-2">{point.isForecast ? '예측' : '관측'}</td>
                  <td className="px-3 py-2 text-right">{value === null ? '자료 없음' : formatTon(value)}</td>
                </tr>
              )
            })}
          </tbody>
        </table>
      </div>
    </details>
  )
}
