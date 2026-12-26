import { useQuery } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, CustomerAnalytics } from '../api/types'

export function CustomerAnalyticsPage() {
  const analytics = useQuery({
    queryKey: ['analytics-customers'],
    queryFn: async () => (await api.get<ApiResponse<CustomerAnalytics>>('/api/v1/analytics/customers')).data.data,
  })

  if (analytics.isLoading) return <p className="text-sm text-slate-500">Loading customer analytics…</p>
  if (analytics.isError || !analytics.data) return <p className="text-sm text-red-600">{apiErrorMessage(analytics.error)}</p>

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Customer analytics</h2>
        <p className="mt-1 text-sm text-slate-600">Counts come from stored profiles and events in this organization.</p>
      </div>
      <div className="grid gap-4 md:grid-cols-3">
        <Stat label="Active profiles" value={analytics.data.activeProfiles} />
        <Stat label="Stored events" value={analytics.data.storedEvents} />
        <Stat label="Customers with events" value={analytics.data.customersWithEvents} />
      </div>
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[520px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Event</th>
              <th className="px-4 py-3">Count</th>
              <th className="px-4 py-3">Unique customers</th>
            </tr>
          </thead>
          <tbody>
            {analytics.data.eventCounts.map((row) => (
              <tr key={row.name} className="border-t border-slate-100">
                <td className="px-4 py-3">{row.name}</td>
                <td className="px-4 py-3">{row.count}</td>
                <td className="px-4 py-3">{row.uniqueCustomers}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {analytics.data.eventCounts.length === 0 && <p className="p-4 text-sm text-slate-500">No events are stored yet.</p>}
      </section>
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
