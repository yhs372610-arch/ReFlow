// Spring Boot API를 호출하고 JSON을 돌려준다. 실패하면 화면에 보여줄 문구로 Error를 던진다.
export async function getJson<T>(path: string): Promise<T> {
  let response: Response

  try {
    response = await fetch(path, { signal: AbortSignal.timeout(15000) })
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

// Spring의 오류 응답은 {"message": "..."} 형식이다. 다른 형식이면 상태 코드로 안내한다.
async function readErrorMessage(response: Response): Promise<string> {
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
