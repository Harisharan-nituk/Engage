import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, Prediction, Reachability, RfmAnalytics, SavedDashboard, SourceAnalytics } from '../api/types'

export function InsightsPages({ page }: { page: 'rfm' | 'predictions' | 'reachability' | 'sources' | 'dashboards' | 'revenue' | 'clicks' | 'journeys' }) {
  if (page === 'rfm') return <RfmPage />
  if (page === 'predictions') return <PredictionsPage />
  if (page === 'reachability') return <ReachabilityPage />
  if (page === 'sources') return <SourcesPage />
  if (page === 'revenue') return <RevenuePage />
  if (page === 'clicks') return <ClicksPage />
  if (page === 'journeys') return <JourneyAnalyticsPage />
  return <DashboardsPage />
}

function RfmPage() {
  const [purchaseEvent, setPurchaseEvent] = useState('Order Placed')
  const rfm = useQuery({
    queryKey: ['analytics-rfm', purchaseEvent],
    queryFn: async () => (await api.get<ApiResponse<RfmAnalytics>>('/api/v1/analytics/rfm', { params: { purchaseEvent } })).data.data,
  })
  if (rfm.isLoading) return <p className="text-sm text-slate-500">Loading RFM…</p>
  if (rfm.isError || !rfm.data) return <p className="text-sm text-red-600">{apiErrorMessage(rfm.error)}</p>
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">RFM analysis</h2>
        <p className="mt-1 text-sm text-slate-600">Recency, frequency, and monetary scores come from stored purchase events only.</p>
      </div>
      <input className="rounded-md border border-slate-300 px-3 py-2" value={purchaseEvent} onChange={(e) => setPurchaseEvent(e.target.value)} />
      <p className="text-sm text-slate-600">{rfm.data.customersWithPurchases} customers have a stored {rfm.data.purchaseEventName} event.</p>
      <ul className="grid gap-3 md:grid-cols-3">
        {rfm.data.segments.map((segment) => (
          <li key={segment.name} className="rounded-xl border border-slate-200 bg-white p-4 text-sm">{segment.name}: {segment.count}</li>
        ))}
      </ul>
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[720px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Customer</th>
              <th className="px-4 py-3">Segment</th>
              <th className="px-4 py-3">R/F/M</th>
              <th className="px-4 py-3">Monetary</th>
            </tr>
          </thead>
          <tbody>
            {rfm.data.customers.map((row) => (
              <tr key={row.customerId} className="border-t border-slate-100">
                <td className="px-4 py-3">{row.customerId}</td>
                <td className="px-4 py-3">{row.segment}</td>
                <td className="px-4 py-3">{row.recencyScore}/{row.frequencyScore}/{row.monetaryScore}</td>
                <td className="px-4 py-3">{row.monetary}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {rfm.data.customers.length === 0 && <p className="p-4 text-sm text-slate-500">No stored purchase events match this name.</p>}
      </section>
    </div>
  )
}

function PredictionsPage() {
  const predictions = useQuery({
    queryKey: ['analytics-predictions'],
    queryFn: async () => (await api.get<ApiResponse<Prediction[]>>('/api/v1/analytics/predictions')).data.data,
  })
  if (predictions.isLoading) return <p className="text-sm text-slate-500">Loading predictions…</p>
  if (predictions.isError) return <p className="text-sm text-red-600">{apiErrorMessage(predictions.error)}</p>
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Predictions</h2>
        <p className="mt-1 text-sm text-slate-600">Scores are computed from stored events, hours, and recorded opens or clicks. Empty histories stay at the low end of each score.</p>
      </div>
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[760px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Customer</th>
              <th className="px-4 py-3">Churn</th>
              <th className="px-4 py-3">Conversion</th>
              <th className="px-4 py-3">Dormancy</th>
              <th className="px-4 py-3">Best hour UTC</th>
              <th className="px-4 py-3">Preferred channel</th>
            </tr>
          </thead>
          <tbody>
            {(predictions.data ?? []).map((row) => (
              <tr key={row.customerId} className="border-t border-slate-100">
                <td className="px-4 py-3">{row.customerId}</td>
                <td className="px-4 py-3">{row.churnScore}</td>
                <td className="px-4 py-3">{row.conversionScore}</td>
                <td className="px-4 py-3">{row.dormancyScore}</td>
                <td className="px-4 py-3">{row.bestHourUtc ?? '—'}</td>
                <td className="px-4 py-3">{row.preferredChannel ?? '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {predictions.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No active profiles are stored yet.</p>}
      </section>
    </div>
  )
}

function ReachabilityPage() {
  const reachability = useQuery({
    queryKey: ['analytics-reachability'],
    queryFn: async () => (await api.get<ApiResponse<Reachability>>('/api/v1/analytics/reachability')).data.data,
  })
  if (reachability.isLoading) return <p className="text-sm text-slate-500">Loading reachability…</p>
  if (reachability.isError || !reachability.data) return <p className="text-sm text-red-600">{apiErrorMessage(reachability.error)}</p>
  const data = reachability.data
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Reachability</h2>
        <p className="mt-1 text-sm text-slate-600">Counts come from stored profiles and consent records.</p>
      </div>
      <div className="grid gap-4 md:grid-cols-4">
        <Stat label="Active profiles" value={data.activeProfiles} />
        <Stat label="With email" value={data.withEmail} />
        <Stat label="With phone" value={data.withPhone} />
        <Stat label="With push token" value={data.withPushToken} />
        <Stat label="With web push" value={data.withWebPush} />
        <Stat label="Email opted out" value={data.emailOptedOut} />
        <Stat label="SMS opted out" value={data.smsOptedOut} />
        <Stat label="Push opted out" value={data.pushOptedOut} />
      </div>
    </div>
  )
}

function SourcesPage() {
  const sources = useQuery({
    queryKey: ['analytics-sources'],
    queryFn: async () => (await api.get<ApiResponse<SourceAnalytics>>('/api/v1/analytics/sources')).data.data,
  })
  if (sources.isLoading) return <p className="text-sm text-slate-500">Loading sources…</p>
  if (sources.isError || !sources.data) return <p className="text-sm text-red-600">{apiErrorMessage(sources.error)}</p>
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Sources, sessions, and uninstalls</h2>
        <p className="mt-1 text-sm text-slate-600">These counts use stored event source, platform, session, and uninstall names.</p>
      </div>
      <div className="grid gap-4 md:grid-cols-3">
        <Stat label="Stored events" value={sources.data.storedEvents} />
        <Stat label="Sessions" value={sources.data.sessions} />
        <Stat label="Uninstall events" value={sources.data.uninstallEvents} />
      </div>
      <CountTable title="Sources" rows={sources.data.sources} />
      <CountTable title="Platforms" rows={sources.data.platforms} />
    </div>
  )
}

function DashboardsPage() {
  const queryClient = useQueryClient()
  const [name, setName] = useState('Engagement overview')
  const [error, setError] = useState('')
  const dashboards = useQuery({
    queryKey: ['analytics-dashboards'],
    queryFn: async () => (await api.get<ApiResponse<SavedDashboard[]>>('/api/v1/analytics/dashboards')).data.data,
  })
  const create = useMutation({
    mutationFn: async () => api.post('/api/v1/analytics/dashboards', { name, widgets: ['activeProfiles', 'storedEvents', 'sentMessages', 'opens', 'clicks'] }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['analytics-dashboards'] }),
    onError: (err) => setError(apiErrorMessage(err)),
  })
  function onCreate(event: FormEvent) {
    event.preventDefault()
    setError('')
    create.mutate()
  }
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Dashboards</h2>
        <p className="mt-1 text-sm text-slate-600">Saved dashboards show counts from stored profiles, events, deliveries, and engagement records.</p>
      </div>
      <form onSubmit={onCreate} className="flex gap-2">
        <input className="flex-1 rounded-md border border-slate-300 px-3 py-2" value={name} onChange={(e) => setName(e.target.value)} required />
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white">Save dashboard</button>
      </form>
      {error && <p className="text-sm text-red-600">{error}</p>}
      {(dashboards.data ?? []).map((dashboard) => (
        <section key={dashboard.dashboardId} className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="font-semibold">{dashboard.name}</h3>
          <div className="mt-3 grid gap-3 md:grid-cols-5">
            {dashboard.widgets.map((widget) => (
              <Stat key={widget} label={widget} value={dashboard.values[widget] ?? 0} />
            ))}
          </div>
        </section>
      ))}
      {dashboards.data?.length === 0 && <p className="text-sm text-slate-500">No dashboards are stored yet.</p>}
    </div>
  )
}

function RevenuePage() {
  const [purchaseEvent, setPurchaseEvent] = useState('Order Placed')
  const revenue = useQuery({
    queryKey: ['analytics-revenue', purchaseEvent],
    queryFn: async () => (await api.get<ApiResponse<{ purchaseEventName: string; orders: number; revenue: number; customers: number }>>('/api/v1/analytics/revenue', { params: { purchaseEvent } })).data.data,
  })
  if (revenue.isLoading) return <p className="text-sm text-slate-500">Loading revenue…</p>
  if (revenue.isError || !revenue.data) return <p className="text-sm text-red-600">{apiErrorMessage(revenue.error)}</p>
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Revenue</h2>
        <p className="mt-1 text-sm text-slate-600">Totals come from stored purchase events and their amount, revenue, or value properties.</p>
      </div>
      <input className="rounded-md border border-slate-300 px-3 py-2" value={purchaseEvent} onChange={(e) => setPurchaseEvent(e.target.value)} />
      <div className="grid gap-4 md:grid-cols-3">
        <Stat label="Orders" value={revenue.data.orders} />
        <Stat label="Revenue" value={revenue.data.revenue} />
        <Stat label="Customers" value={revenue.data.customers} />
      </div>
    </div>
  )
}

function ClicksPage() {
  const clicks = useQuery({
    queryKey: ['analytics-clicks'],
    queryFn: async () => (await api.get<ApiResponse<{ url: string; clicks: number; uniqueCustomers: number }[]>>('/api/v1/analytics/clicks')).data.data,
  })
  if (clicks.isLoading) return <p className="text-sm text-slate-500">Loading click destinations…</p>
  if (clicks.isError) return <p className="text-sm text-red-600">{apiErrorMessage(clicks.error)}</p>
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Click destinations</h2>
        <p className="mt-1 text-sm text-slate-600">Counts come from stored click records only.</p>
      </div>
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Destination</th>
              <th className="px-4 py-3">Clicks</th>
              <th className="px-4 py-3">Unique customers</th>
            </tr>
          </thead>
          <tbody>
            {(clicks.data ?? []).map((row) => (
              <tr key={row.url} className="border-t border-slate-100">
                <td className="px-4 py-3">{row.url}</td>
                <td className="px-4 py-3">{row.clicks}</td>
                <td className="px-4 py-3">{row.uniqueCustomers}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {clicks.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No stored clicks yet.</p>}
      </section>
    </div>
  )
}

function JourneyAnalyticsPage() {
  const journeys = useQuery({
    queryKey: ['analytics-journeys'],
    queryFn: async () => (await api.get<ApiResponse<{ journeyId: string; name: string; status: string; enrolled: number; completed: number; waiting: number; active: number }[]>>('/api/v1/analytics/journeys')).data.data,
  })
  if (journeys.isLoading) return <p className="text-sm text-slate-500">Loading journey analytics…</p>
  if (journeys.isError) return <p className="text-sm text-red-600">{apiErrorMessage(journeys.error)}</p>
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Journey analytics</h2>
        <p className="mt-1 text-sm text-slate-600">Counts come from stored journey enrollments.</p>
      </div>
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[720px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Journey</th>
              <th className="px-4 py-3">Enrolled</th>
              <th className="px-4 py-3">Active</th>
              <th className="px-4 py-3">Waiting</th>
              <th className="px-4 py-3">Completed</th>
            </tr>
          </thead>
          <tbody>
            {(journeys.data ?? []).map((row) => (
              <tr key={row.journeyId} className="border-t border-slate-100">
                <td className="px-4 py-3">{row.name}</td>
                <td className="px-4 py-3">{row.enrolled}</td>
                <td className="px-4 py-3">{row.active}</td>
                <td className="px-4 py-3">{row.waiting}</td>
                <td className="px-4 py-3">{row.completed}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {journeys.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No journeys are stored yet.</p>}
      </section>
    </div>
  )
}

function CountTable({ title, rows }: { title: string; rows: { name: string; count: number; uniqueCustomers: number }[] }) {
  return (
    <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
      <h3 className="px-4 pt-4 font-semibold">{title}</h3>
      <table className="mt-2 w-full text-left text-sm">
        <thead className="bg-slate-50 text-slate-500">
          <tr>
            <th className="px-4 py-3">Name</th>
            <th className="px-4 py-3">Count</th>
            <th className="px-4 py-3">Unique customers</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.name} className="border-t border-slate-100">
              <td className="px-4 py-3">{row.name}</td>
              <td className="px-4 py-3">{row.count}</td>
              <td className="px-4 py-3">{row.uniqueCustomers}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {rows.length === 0 && <p className="p-4 text-sm text-slate-500">No stored events yet.</p>}
    </section>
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
