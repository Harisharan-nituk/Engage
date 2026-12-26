import { useState, type FormEvent } from 'react'
import { useQuery } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, CustomerAnalytics, FunnelAnalytics } from '../api/types'

export function FunnelAnalyticsPage() {
  const [steps, setSteps] = useState('Product Viewed,Order Placed')
  const [submitted, setSubmitted] = useState('')
  const events = useQuery({
    queryKey: ['analytics-customers'],
    queryFn: async () => (await api.get<ApiResponse<CustomerAnalytics>>('/api/v1/analytics/customers')).data.data,
  })
  const funnel = useQuery({
    queryKey: ['analytics-funnel', submitted],
    enabled: submitted.split(',').filter(Boolean).length >= 2,
    queryFn: async () => (await api.get<ApiResponse<FunnelAnalytics>>(`/api/v1/analytics/funnels?steps=${encodeURIComponent(submitted)}`)).data.data,
  })

  function onSubmit(event: FormEvent) {
    event.preventDefault()
    setSubmitted(steps)
  }

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Funnel analysis</h2>
        <p className="mt-1 text-sm text-slate-600">A customer counts at a step only if that stored event happened after the previous step.</p>
      </div>
      <form onSubmit={onSubmit} className="rounded-xl border border-slate-200 bg-white p-5">
        <label className="block text-sm">
          <span className="mb-1 block font-medium">Event names in order, comma separated</span>
          <input className="w-full rounded-md border border-slate-300 px-3 py-2" value={steps} onChange={(e) => setSteps(e.target.value)} required />
        </label>
        {events.data && events.data.eventCounts.length > 0 && (
          <p className="mt-2 text-sm text-slate-500">Stored event names: {events.data.eventCounts.map((row) => row.name).join(', ')}</p>
        )}
        <button className="mt-4 rounded-md bg-teal-700 px-4 py-2 text-white">Run funnel</button>
      </form>
      {funnel.isError && <p className="text-sm text-red-600">{apiErrorMessage(funnel.error)}</p>}
      {funnel.data && (
        <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
          <table className="w-full min-w-[420px] text-left text-sm">
            <thead className="bg-slate-50 text-slate-500">
              <tr>
                <th className="px-4 py-3">Step</th>
                <th className="px-4 py-3">Customers</th>
              </tr>
            </thead>
            <tbody>
              {funnel.data.steps.map((step) => (
                <tr key={step.eventName} className="border-t border-slate-100">
                  <td className="px-4 py-3">{step.eventName}</td>
                  <td className="px-4 py-3">{step.customers}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      )}
    </div>
  )
}
