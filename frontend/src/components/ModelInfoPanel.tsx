import type { ModelInfo } from '../types/api'
import { formatTon } from '../utils/dashboard'

interface ModelInfoPanelProps {
  info: ModelInfo
}

// API의 입력 이름을 쉬운 말로 바꾼다. 목록에 없는 이름은 그대로 보여준다.
const FEATURE_LABELS: Record<string, string> = {
  pred_naive: '지난달 실적',
  pred_seasonal: '전년 같은 달 실적',
  pred_ma3: '최근 3개월 평균',
  days_in_month: '예측할 달의 날 수',
}

export default function ModelInfoPanel({ info }: ModelInfoPanelProps) {
  const { training, evaluation } = info

  return (
    <details className="rounded-lg border border-line bg-surface p-5">
      <summary className="cursor-pointer font-semibold">모델 정보</summary>
      <div className="mt-4 grid gap-6 lg:grid-cols-2">
        <dl className="grid grid-cols-[auto_1fr] content-start gap-x-6 gap-y-2 text-sm">
          <dt className="text-muted">모델</dt>
          <dd>{info.model} (버전 {info.model_version})</dd>
          <dt className="text-muted">학습 기간</dt>
          <dd>{training.start_month} ~ {training.end_month}, {training.sample_count}개월</dd>
          <dt className="text-muted">입력값</dt>
          <dd>{info.features.map((name) => FEATURE_LABELS[name] ?? name).join(', ')}</dd>
        </dl>

        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <caption className="mb-2 text-left font-medium">비교 모델의 평균 오차(MAE, 톤). 작을수록 실제와 가깝습니다.</caption>
            <thead className="bg-page text-muted">
              <tr>
                <th scope="col" className="px-3 py-2 text-left font-medium">모델</th>
                <th scope="col" className="px-3 py-2 text-right font-medium">
                  검증<br />{evaluation.validation_period.start} ~ {evaluation.validation_period.end}
                </th>
                <th scope="col" className="px-3 py-2 text-right font-medium">
                  테스트<br />{evaluation.test_period.start} ~ {evaluation.test_period.end}
                </th>
              </tr>
            </thead>
            <tbody>
              {evaluation.comparison.map((row) => (
                <tr key={row.model} className="border-t border-line">
                  <th scope="row" className="px-3 py-2 text-left font-normal">
                    {row.model}{row.model === info.model && ' (사용 중)'}
                  </th>
                  <td className="px-3 py-2 text-right">{formatTon(row.validation_mae)}</td>
                  <td className="px-3 py-2 text-right">{formatTon(row.test_mae)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <h3 className="mt-6 text-sm font-medium">한계</h3>
      <ul className="mt-2 list-disc space-y-1 pl-5 text-sm text-muted">
        {info.limitations.map((text) => <li key={text}>{text}</li>)}
      </ul>
    </details>
  )
}
