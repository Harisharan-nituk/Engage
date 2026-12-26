import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'
import type { ApiResponse, CampaignOverview, ChannelOverview, CustomerOverview, EventOverview, JourneyOverview, Organization, SegmentOverview } from '../api/types'
import { useAuth } from '../auth/AuthContext'

export function DashboardPage() {
  const { session, hasPermission } = useAuth()
  const organization = useQuery({
    queryKey: ['organization'],
    queryFn: async () => {
      const response = await api.get<ApiResponse<Organization>>('/api/v1/organizations/current')
      return response.data.data
    },
  })
  const customers = useQuery({
    queryKey: ['customer-overview'],
    enabled: hasPermission('customers:read'),
    queryFn: async () => (await api.get<ApiResponse<CustomerOverview>>('/api/v1/customers/overview')).data.data,
  })
  const events = useQuery({
    queryKey: ['event-overview'],
    enabled: hasPermission('events:read'),
    queryFn: async () => (await api.get<ApiResponse<EventOverview>>('/api/v1/events/overview')).data.data,
  })
  const segments = useQuery({
    queryKey: ['segment-overview'],
    enabled: hasPermission('segments:read'),
    queryFn: async () => (await api.get<ApiResponse<SegmentOverview>>('/api/v1/segments/overview')).data.data,
  })
  const campaigns = useQuery({
    queryKey: ['campaign-overview'],
    enabled: hasPermission('campaigns:read'),
    queryFn: async () => (await api.get<ApiResponse<CampaignOverview>>('/api/v1/campaigns/overview')).data.data,
  })
  const channels = useQuery({
    queryKey: ['channel-overview'],
    enabled: hasPermission('channels:read') || hasPermission('channels:configure'),
    queryFn: async () => (await api.get<ApiResponse<ChannelOverview>>('/api/v1/channels/overview')).data.data,
  })
  const journeys = useQuery({
    queryKey: ['journey-overview'],
    enabled: hasPermission('journeys:read'),
    queryFn: async () => (await api.get<ApiResponse<JourneyOverview>>('/api/v1/journeys/overview')).data.data,
  })

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Overview</h2>
        <p className="mt-1 text-sm text-slate-600">
          This workspace is ready for customer data, campaigns, journeys, templates, catalog, consent, API keys, delivery, and analytics from stored records.
        </p>
      </div>
      <div className="grid gap-4 md:grid-cols-3">
        <StatCard label="Organization" value={organization.data?.name ?? 'Loading…'} />
        <StatCard label="Workspace" value={session?.workspace.name ?? '—'} />
        <StatCard label="Your role" value={session?.role.replaceAll('_', ' ') ?? '—'} />
        <StatCard label="Active customer profiles" value={customers.data ? String(customers.data.activeProfiles) : '—'} />
        <StatCard label="Open identity conflicts" value={customers.data ? String(customers.data.openConflicts) : '—'} />
        <StatCard label="Stored events" value={events.data ? String(events.data.storedEvents) : '—'} />
        <StatCard label="Active segments" value={segments.data ? String(segments.data.activeSegments) : '—'} />
        <StatCard label="Campaigns" value={campaigns.data ? String(campaigns.data.campaigns) : '—'} />
        <StatCard label="Published campaigns" value={campaigns.data ? String(campaigns.data.publishedCampaigns) : '—'} />
        <StatCard label="Configured channels" value={channels.data ? String(channels.data.configuredChannels) : '—'} />
        <StatCard label="Channels ready to send" value={channels.data ? String(channels.data.deliveryReadyChannels) : '—'} />
        <StatCard label="Journeys" value={journeys.data ? String(journeys.data.journeys) : '—'} />
        <StatCard label="Published journeys" value={journeys.data ? String(journeys.data.publishedJourneys) : '—'} />
      </div>
      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <h3 className="font-semibold">What is live now</h3>
        <ul className="mt-3 list-disc space-y-1 pl-5 text-sm text-slate-600">
          <li>Organization registration, login, refresh tokens, and logout</li>
          <li>Workspace switching and team invitations</li>
          <li>Role permissions and audit history</li>
          <li>Customer profiles, identity resolution, and Customer 360</li>
          <li>Event ingestion, idempotent event storage, and Customer 360 event history</li>
          <li>Audience segments evaluated from stored profiles and events</li>
          <li>Campaign drafts targeted at segments, with approval, publish, and delivery when the channel is ready</li>
          <li>Channel adapters for SMTP, SendGrid, Twilio, FCM, APNS, Meta WhatsApp, in-app, and web push</li>
          <li>Journey execution that enrolls current segment members, sends campaign steps when ready, and advances wait and event steps from stored records</li>
          <li>Customer, campaign, funnel, user path, cohort, and retention analytics from stored records and delivery logs</li>
          <li>Templates, personalization, catalog recommendations, consent, transactional sends, in-app inbox, and API keys</li>
          <li>Password-reset email when the email channel is ready, plus open, click, and unsubscribe tracking from stored deliveries</li>
          <li>Triggered, periodic, and A/B campaigns, conversion goals, quiet hours, RFM, predictions, cards, on-site messages, surveys, and webhooks</li>
        </ul>
        <h3 className="mt-5 font-semibold">Still requires real providers</h3>
        <p className="mt-2 text-sm text-slate-600">
          A channel sends only after its provider settings are stored and marked ready. External providers fail honestly when credentials or network access are invalid.
        </p>
      </section>
    </div>
  )
}

function StatCard({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-xl border border-slate-200 bg-white p-5">
      <p className="text-xs uppercase tracking-wide text-slate-500">{label}</p>
      <p className="mt-2 text-lg font-semibold">{value}</p>
    </div>
  )
}
