import { Link, useSearchParams } from 'react-router'
import ErrorState from '../components/ErrorState'
import { useApi } from '../hooks/useApi'
import type { SavedSimulationList } from '../types/api'
import { countPages, formatAmount, formatSavedAt, parsePage } from '../utils/simulation'

const PAGE_SIZE = 20

export default function HistoryPage() {
  const [searchParams] = useSearchParams()
  const page = parsePage(searchParams.get('page'))

  return (
    <>
      <title>저장한 반입안 · ReFlow</title>
      <header>
        <h1 className="text-2xl font-bold">저장한 반입안</h1>
        <p className="mt-1 text-sm text-muted">최근에 저장한 순서입니다. 시설 값은 모두 가상입니다.</p>
      </header>
      <section className="mt-6 rounded-lg border border-line bg-surface p-5">
        {/* key가 바뀌면 새로 시작하므로, 쪽을 옮길 때 이전 쪽의 목록이 남아 보이지 않는다. */}
        <HistoryList key={page} page={page} />
      </section>
    </>
  )
}

// 주소와 화면은 1쪽부터, API는 0쪽부터 센다.
function HistoryList({ page }: { page: number }) {
  const { state, reload } = useApi<SavedSimulationList>(`/api/simulations?page=${page - 1}&size=${PAGE_SIZE}`)

  if (state.status === 'loading') return <p className="text-muted">불러오는 중</p>
  if (state.status === 'error') {
    return <ErrorState title="목록을 불러오지 못했습니다" message={state.message} onRetry={reload} />
  }

  const { items, total_count: totalCount } = state.data
  if (totalCount === 0) {
    return (
      <p>
        저장한 반입안이 없습니다. <Link to="/simulation" className="font-medium underline">반입안 비교하기</Link>
      </p>
    )
  }
  if (items.length === 0) {
    return <p>이 쪽에는 반입안이 없습니다. <Link to="/history" className="font-medium underline">첫 쪽으로 이동</Link></p>
  }

  const lastPage = countPages(totalCount, PAGE_SIZE)
  return (
    <>
      <p className="mb-3 text-sm text-muted">모두 {totalCount.toLocaleString('ko-KR')}건</p>
      <div tabIndex={0} role="region" aria-label="저장한 반입안 표" className="overflow-x-auto">
        <table className="w-full min-w-2xl text-sm">
          <thead className="bg-page text-muted">
            <tr>
              <th scope="col" className="px-3 py-2 text-left font-medium">제목</th>
              <th scope="col" className="px-3 py-2 text-left font-medium">대상 월</th>
              <th scope="col" className="px-3 py-2 text-right font-medium">요청량(톤)</th>
              <th scope="col" className="px-3 py-2 text-right font-medium">기존안 미배정(톤)</th>
              <th scope="col" className="px-3 py-2 text-right font-medium">대안 미배정(톤)</th>
              <th scope="col" className="px-3 py-2 text-left font-medium">저장 시각</th>
            </tr>
          </thead>
          <tbody>
            {items.map((item) => (
              <tr key={item.id} className="border-t border-line">
                <th scope="row" className="max-w-80 px-3 py-3 text-left font-medium wrap-anywhere">
                  <Link to={`/history/${item.id}`} className="underline">{item.title}</Link>
                </th>
                <td className="px-3 py-3 whitespace-nowrap">{item.target_month}</td>
                <td className="px-3 py-3 text-right">{formatAmount(item.demand_ton)}</td>
                <td className="px-3 py-3 text-right">{formatAmount(item.baseline_unallocated_ton)}</td>
                <td className="px-3 py-3 text-right font-semibold">{formatAmount(item.alternative_unallocated_ton)}</td>
                <td className="px-3 py-3 whitespace-nowrap text-muted">{formatSavedAt(item.created_at)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {lastPage > 1 && (
        <nav aria-label="쪽 이동" className="mt-4 flex items-center gap-4 text-sm">
          {page > 1 && <Link to={`/history?page=${page - 1}`} className="font-medium underline">이전</Link>}
          <span>{page} / {lastPage}쪽</span>
          {page < lastPage && <Link to={`/history?page=${page + 1}`} className="font-medium underline">다음</Link>}
        </nav>
      )}
    </>
  )
}
