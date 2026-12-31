// Spring Boot API를 호출하고 JSON을 돌려준다. 실패하면 화면에 보여줄 문구로 Error를 던진다.
export function getJson<T>(path: string): Promise<T> {
  return requestJson<T>(path)
}

// 데이터를 보내는 요청. CSRF 보호 때문에 서버가 쿠키로 준 토큰을 헤더에 담아 함께 보낸다.
export async function postJson<T>(path: string, body: unknown): Promise<T> {
  // 토큰 쿠키가 아직 없으면 가벼운 GET 요청으로 먼저 받아 온다.
  if (readCsrfToken() === '') {
    await requestJson('/api/health')
  }

  return requestJson<T>(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': readCsrfToken() },
    body: JSON.stringify(body),
  })
}

async function requestJson<T>(path: string, options?: RequestInit): Promise<T> {
  let response: Response

  try {
    response = await fetch(path, { ...options, signal: AbortSignal.timeout(15000) })
  } catch {
    throw new Error('서버에 연결할 수 없거나 응답이 너무 늦습니다.')
  }

  if (!response.ok) {
    throw new Error(await readErrorMessage(response))
  }

  try {
    return (await response.json()) as T
  } catch {
    throw new Error('서버 응답을 읽을 수 없습니다.')
  }
}

function readCsrfToken(): string {
  const cookie = document.cookie.split('; ').find((text) => text.startsWith('XSRF-TOKEN='))
  return cookie ? cookie.slice('XSRF-TOKEN='.length) : ''
}

// Spring의 오류 응답은 {"message": "..."} 형식이다. 다른 형식이면 상태 코드로 안내한다.
async function readErrorMessage(response: Response): Promise<string> {
  if (response.status === 403) {
    return '보안 확인에 실패했습니다. 페이지를 새로고침한 뒤 다시 시도해 주세요.'
  }

  try {
    const body = await response.json()
    if (typeof body.message === 'string' && body.message !== '') {
      return body.message
    }
  } catch {
    // Spring 서버가 꺼져 있으면 JSON이 아닌 응답이 온다. 아래 기본 문구를 사용한다.
  }
  return `서버에서 데이터를 가져오지 못했습니다. (HTTP ${response.status})`
}
