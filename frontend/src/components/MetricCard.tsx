import type { ReactNode } from 'react'

interface MetricCardProps {
  title: string
  children: ReactNode
}

export default function MetricCard({ title, children }: MetricCardProps) {
  return (
    <section className="min-h-36 rounded-lg border border-line bg-surface p-5">
      <h2 className="text-sm font-medium text-muted">{title}</h2>
      <div className="mt-2">{children}</div>
    </section>
  )
}

interface MetricValueProps {
  value: string
  note: string
}

export function MetricValue({ value, note }: MetricValueProps) {
  return (
    <>
      <p className="text-3xl font-semibold">
        {value} <span className="text-base font-normal text-muted">톤</span>
      </p>
      <p className="mt-2 text-sm text-muted">{note}</p>
    </>
  )
}

export function LoadingText() {
  return <p className="text-muted">불러오는 중</p>
}
