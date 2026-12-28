interface TonFieldProps {
  id: string
  label: string
  value: string
  error: string
  onChange: (value: string) => void
}

// 톤 단위 숫자 입력칸. 오류 문구는 입력칸 바로 아래에 표시한다.
export default function TonField({ id, label, value, error, onChange }: TonFieldProps) {
  return (
    <div>
      <label htmlFor={id} className="block text-sm font-medium">{label}</label>
      <div className="mt-1 flex items-center gap-2">
        <input
          id={id}
          type="text"
          inputMode="decimal"
          autoComplete="off"
          value={value}
          onChange={(event) => onChange(event.target.value)}
          aria-invalid={error !== ''}
          aria-describedby={error === '' ? undefined : `${id}-error`}
          className={`w-32 rounded-md border bg-surface px-3 py-2 text-right ${error === '' ? 'border-control' : 'border-danger'}`}
        />
        <span className="text-sm text-muted">톤</span>
      </div>
      {error !== '' && <p id={`${id}-error`} className="mt-1 text-sm text-danger">{error}</p>}
    </div>
  )
}
