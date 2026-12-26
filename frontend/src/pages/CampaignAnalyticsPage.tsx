import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, CampaignAnalytics } from '../api/types'

export function CampaignAnalyticsPage() {
  const analytics = useQuery({
    queryKey: ['analytics-campaigns'],
    queryFn: async () => (await api.get<ApiResponse<CampaignAnalytics>>('/api/v1/analytics/campaigns')).data.data,
  })

  if (analytics.isLoading) return <p className="text-sm text-slate-500">Loading campaign analytics…</p>
  if (analytics.isError || !analytics.data) return <p className="text-sm text-red-600">{apiErrorMessage(analytics.error)}</p>

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Campaign analytics</h2>
        <p className="mt-1 text-sm text-slate-600">
          These numbers come from stored campaigns, delivery attempts, opens, clicks, and conversion events.
        </p>
      </div>
      <div className="grid gap-4 md:grid-cols-4">
        <Stat label="Campaigns" value={analytics.data.campaigns} />
        <Stat label="Published" value={analytics.data.publishedCampaigns} />
        <Stat label="Sent" value={analytics.data.sent ?? 0} />
        <Stat label="Opens" value={analytics.data.opens ?? 0} />
        <Stat label="Clicks" value={analytics.data.clicks ?? 0} />
        <Stat label="Conversions" value={analytics.data.conversions ?? 0} />
        <Stat label="Published audience" value={analytics.data.publishedAudience} />
        <Stat label="Delivery attempted" value={analytics.data.campaignsWithDeliveryAttempted} />
      </div>
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[640px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Campaign</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3">Audience</th>
              <th className="px-4 py-3">Sent</th>
              <th className="px-4 py-3">Opens</th>
              <th className="px-4 py-3">Clicks</th>
              <th className="px-4 py-3">Conversions</th>
            </tr>
          </thead>
          <tbody>
            {analytics.data.items.map((item) => (
              <tr key={item.campaignId} className="border-t border-slate-100">
                <td className="px-4 py-3">
                  <Link className="text-teal-800 hover:underline" to={`/campaigns/${item.campaignId}`}>{item.name}</Link>
                </td>
                <td className="px-4 py-3">{item.status.replaceAll('_', ' ')}</td>
                <td className="px-4 py-3">{item.audienceCount}</td>
                <td className="px-4 py-3">{item.sent ?? 0}</td>
                <td className="px-4 py-3">{item.opens ?? 0}</td>
                <td className="px-4 py-3">{item.clicks ?? 0}</td>
                <td className="px-4 py-3">{item.conversions ?? 0}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {analytics.data.items.length === 0 && <p className="p-4 text-sm text-slate-500">No campaigns are stored yet.</p>}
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
