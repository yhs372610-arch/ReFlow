import { checkTonInput } from '../utils/simulation'
import TonField from './TonField'

// 입력 중에는 빈 칸도 있을 수 있으므로 숫자가 아닌 문자열로 보관한다.
export interface FacilityInput {
  capacity: string
  contract: string
  eligible: boolean
}

interface FacilityFieldsProps {
  name: string
  value: FacilityInput
  showErrors: boolean
  onChange: (value: FacilityInput) => void
}

export default function FacilityFields({ name, value, showErrors, onChange }: FacilityFieldsProps) {
  const id = `facility-${name}`

  return (
    <fieldset className="border-t border-line pt-4">
      <legend className="float-left w-20 font-semibold">시설 {name}</legend>
      <div className="clear-both grid gap-4 pt-2 sm:grid-cols-3 lg:max-w-3xl">
        <TonField
          id={`${id}-capacity`}
          label="잔여용량"
          value={value.capacity}
          error={showErrors ? checkTonInput(value.capacity) : ''}
          onChange={(capacity) => onChange({ ...value, capacity })}
        />
        <TonField
          id={`${id}-contract`}
          label="계약 잔여"
          value={value.contract}
          error={showErrors ? checkTonInput(value.contract) : ''}
          onChange={(contract) => onChange({ ...value, contract })}
        />
        <div>
          <label htmlFor={`${id}-eligible`} className="block text-sm font-medium">반입 자격</label>
          <select
            id={`${id}-eligible`}
            value={value.eligible ? 'yes' : 'no'}
            onChange={(event) => onChange({ ...value, eligible: event.target.value === 'yes' })}
            className="mt-1 w-32 rounded-md border border-control bg-surface px-3 py-2"
          >
            <option value="yes">확인됨</option>
            <option value="no">미확인</option>
          </select>
        </div>
      </div>
    </fieldset>
  )
}
