import { useState, type FormEvent } from 'react'
import { useQuery } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, RetentionAnalytics } from '../api/types'

export function RetentionAnalyticsPage() {
  const [days, setDays] = useState('7')
  const [submitted, setSubmitted] = useState(7)
  const analytics = useQuery({
    queryKey: ['analytics-retention', submitted],
    queryFn: async () => (await api.get<ApiResponse<RetentionAnalytics>>(`/api/v1/analytics/retention?days=${submitted}`)).data.data,
  })

  function onSubmit(event: FormEvent) {
    event.preventDefault()
    setSubmitted(Math.max(Number(days) || 1, 1))
  }

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Retention</h2>
        <p className="mt-1 text-sm text-slate-600">
          A customer is eligible when their first stored event is at least the selected number of days ago. They are retained when a later stored event exists after that window.
        </p>
      </div>
      <form onSubmit={onSubmit} className="flex gap-3 rounded-xl border border-slate-200 bg-white p-5">
        <input className="w-32 rounded-md border border-slate-300 px-3 py-2" type="number" min={1} value={days} onChange={(e) => setDays(e.target.value)} />
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white">Calculate</button>
      </form>
      {analytics.isLoading && <p className="text-sm text-slate-500">Loading retention…</p>}
      {analytics.isError && <p className="text-sm text-red-600">{apiErrorMessage(analytics.error)}</p>}
      {analytics.data && (
        <div className="grid gap-4 md:grid-cols-3">
          <Stat label="Window in days" value={analytics.data.days} />
          <Stat label="Eligible customers" value={analytics.data.eligibleCustomers} />
          <Stat label="Retained customers" value={analytics.data.retainedCustomers} />
        </div>
      )}
    </div>
  )
}

function Stat({ label, value }: { label: string; value: number }) {
  return (
    <div className="rounded-xl border border-slate-200 bg-white p-5">
      <p className="text-xs uppercase tracking-wide text-slate-500">{label}</p>
      <p className="mt-2 text-lg font-semibold">{value}</p>
    </div>
  )
}
