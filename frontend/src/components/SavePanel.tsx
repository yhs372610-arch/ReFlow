import { useRef, useState } from 'react'
import type { SubmitEvent } from 'react'
import { Link } from 'react-router'
import { postJson } from '../api/reflowApi'
import type { SavedSimulation, SimulationRequest } from '../types/api'
import { checkMonthInput, checkTitleInput } from '../utils/simulation'

interface SavePanelProps {
  request: SimulationRequest
  defaultTitle: string
  defaultMonth: string
}

// 비교한 조건에 제목과 대상 월을 붙여 저장한다. 결과는 보내지 않고 서버가 다시 계산한다.
export default function SavePanel({ request, defaultTitle, defaultMonth }: SavePanelProps) {
  const [title, setTitle] = useState(defaultTitle)
  const [month, setMonth] = useState(defaultMonth)
  const [saving, setSaving] = useState(false)
  const [showErrors, setShowErrors] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')
  const [savedId, setSavedId] = useState<number | null>(null)
  // 응답을 못 받아 다시 눌러도 두 건이 되지 않도록, 내용이 같으면 같은 요청 키를 쓴다.
  const lastRequest = useRef({ content: '', key: '' })

  const titleError = showErrors ? checkTitleInput(title) : ''
  const monthError = showErrors ? checkMonthInput(month) : ''

  function clearStatus() {
    setSavedId(null)
    setErrorMessage('')
  }

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    setShowErrors(true)
    clearStatus()
    if (checkTitleInput(title) !== '' || checkMonthInput(month) !== '') return

    const body = { ...request, title: title.trim(), target_month: month }
    const content = JSON.stringify(body)
    if (lastRequest.current.content !== content) {
      lastRequest.current = { content, key: crypto.randomUUID() }
    }

    setSaving(true)
    try {
      const saved = await postJson<SavedSimulation>('/api/simulations', {
        ...body, request_key: lastRequest.current.key,
      })
      setSavedId(saved.id)
    } catch (error) {
      setErrorMessage(error instanceof Error ? error.message : '저장하지 못했습니다.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} noValidate className="mt-6 border-t border-line pt-5">
      <fieldset disabled={saving}>
        <legend className="font-semibold">반입안 저장</legend>
        <div className="mt-3 flex flex-wrap items-start gap-4">
          <div className="w-full sm:w-96">
            <label htmlFor="save-title" className="block text-sm font-medium">제목</label>
            <input
              id="save-title"
              type="text"
              autoComplete="off"
              value={title}
              onChange={(event) => { setTitle(event.target.value); clearStatus() }}
              aria-invalid={titleError !== ''}
              aria-describedby={titleError === '' ? undefined : 'save-title-error'}
              className={`mt-1 w-full rounded-md border bg-surface px-3 py-2 ${titleError === '' ? 'border-control' : 'border-danger'}`}
            />
            {titleError !== '' && <p id="save-title-error" className="mt-1 text-sm text-danger">{titleError}</p>}
          </div>
          <div>
            <label htmlFor="save-month" className="block text-sm font-medium">대상 월</label>
            <input
              id="save-month"
              type="month"
              value={month}
              onChange={(event) => { setMonth(event.target.value); clearStatus() }}
              aria-invalid={monthError !== ''}
              aria-describedby={monthError === '' ? undefined : 'save-month-error'}
              className={`mt-1 rounded-md border bg-surface px-3 py-2 ${monthError === '' ? 'border-control' : 'border-danger'}`}
            />
            {monthError !== '' && <p id="save-month-error" className="mt-1 text-sm text-danger">{monthError}</p>}
          </div>
        </div>
        <button
          type="submit"
          disabled={savedId !== null}
          className="mt-4 cursor-pointer rounded-md border border-brand bg-surface px-5 py-2.5 font-semibold text-brand hover:bg-page disabled:cursor-default disabled:border-line disabled:text-muted"
        >
          {saving ? '저장 중' : savedId === null ? '저장하기' : '저장됨'}
        </button>
      </fieldset>
      {errorMessage !== '' && <p role="alert" className="mt-3 text-sm font-medium text-danger">{errorMessage}</p>}
      <p role="status" className="mt-3 text-sm">
        {savedId !== null && (
          <>저장했습니다. <Link to={`/history/${savedId}`} className="font-medium underline">저장한 반입안 보기</Link></>
        )}
      </p>
    </form>
  )
}
