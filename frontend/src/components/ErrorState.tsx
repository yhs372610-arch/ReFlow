interface ErrorStateProps {
  title: string
  message: string
  onRetry: () => void
}

// 오류 안내와 다시 시도 버튼. 색뿐 아니라 문구로도 오류임을 알린다.
export default function ErrorState({ title, message, onRetry }: ErrorStateProps) {
  return (
    <div role="alert">
      <p className="font-semibold text-danger">{title}</p>
      <p className="mt-1 text-sm text-muted">{message}</p>
      <button
        type="button"
        onClick={onRetry}
        className="mt-3 cursor-pointer rounded-md border border-control bg-surface px-3 py-1.5 text-sm font-medium hover:bg-page"
      >
        다시 시도
      </button>
    </div>
  )
}
