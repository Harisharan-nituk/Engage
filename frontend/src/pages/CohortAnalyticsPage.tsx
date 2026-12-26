import { useQuery } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, CohortAnalytics } from '../api/types'

export function CohortAnalyticsPage() {
  const analytics = useQuery({
    queryKey: ['analytics-cohorts'],
    queryFn: async () => (await api.get<ApiResponse<CohortAnalytics>>('/api/v1/analytics/cohorts')).data.data,
  })

  if (analytics.isLoading) return <p className="text-sm text-slate-500">Loading cohorts…</p>
  if (analytics.isError || !analytics.data) return <p className="text-sm text-red-600">{apiErrorMessage(analytics.error)}</p>

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Cohort analysis</h2>
        <p className="mt-1 text-sm text-slate-600">Customers are grouped by registration month. Event counts come from stored events.</p>
      </div>
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[560px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Cohort</th>
              <th className="px-4 py-3">Customers</th>
              <th className="px-4 py-3">Customers with events</th>
              <th className="px-4 py-3">Stored events</th>
            </tr>
          </thead>
          <tbody>
            {analytics.data.cohorts.map((row) => (
              <tr key={row.cohort} className="border-t border-slate-100">
                <td className="px-4 py-3">{row.cohort}</td>
                <td className="px-4 py-3">{row.customers}</td>
                <td className="px-4 py-3">{row.customersWithEvents}</td>
                <td className="px-4 py-3">{row.storedEvents}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {analytics.data.cohorts.length === 0 && <p className="p-4 text-sm text-slate-500">No customer profiles are stored yet.</p>}
      </section>
    </div>
  )
}
