import { useEffect, useState } from 'react'
import { getJson } from '../api/reflowApi'

// API 요청은 항상 세 상태 중 하나다.
export type ApiState<T> =
  | { status: 'loading' }
  | { status: 'success'; data: T }
  | { status: 'error'; message: string }

// 화면이 열리면 path를 조회하고, reload()를 부르면 다시 조회한다.
export function useApi<T>(path: string) {
  const [state, setState] = useState<ApiState<T>>({ status: 'loading' })
  const [reloadCount, setReloadCount] = useState(0)

  useEffect(() => {
    // 화면이 사라졌거나 새 요청이 시작된 뒤 도착한 이전 응답은 무시한다.
    let ignore = false

    getJson<T>(path)
      .then((data) => {
        if (!ignore) setState({ status: 'success', data })
      })
      .catch((error: Error) => {
        if (!ignore) setState({ status: 'error', message: error.message })
      })

    return () => {
      ignore = true
    }
  }, [path, reloadCount])

  function reload() {
    setState({ status: 'loading' })
    setReloadCount((count) => count + 1)
  }

  return { state, reload }
}
