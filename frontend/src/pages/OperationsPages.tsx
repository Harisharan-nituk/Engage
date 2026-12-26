import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, CustomerSummary, Segment } from '../api/types'
import { useAuth } from '../auth/AuthContext'

export function SuppressionsPage() {
  const queryClient = useQueryClient()
  const [form, setForm] = useState({ channel: 'EMAIL', destination: '', reason: 'bounce' })
  const [error, setError] = useState('')
  const items = useQuery({
    queryKey: ['suppressions'],
    queryFn: async () => (await api.get<ApiResponse<{ channel: string; destination: string; reason: string }[]>>('/api/v1/suppressions')).data.data,
  })
  const save = useMutation({
    mutationFn: async () => api.post('/api/v1/suppressions', form),
    onSuccess: () => {
      setForm({ ...form, destination: '' })
      queryClient.invalidateQueries({ queryKey: ['suppressions'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Suppressions</h2>
        <p className="mt-1 text-sm text-slate-600">Suppressed destinations are skipped at send time. A skipped attempt is stored and is not marked sent.</p>
      </div>
      <form className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5 md:grid-cols-3" onSubmit={(event) => { event.preventDefault(); save.mutate() }}>
        <select className="rounded-md border border-slate-300 px-3 py-2" value={form.channel} onChange={(e) => setForm({ ...form, channel: e.target.value })}>
          {['EMAIL', 'SMS', 'WHATSAPP', 'RCS'].map((channel) => <option key={channel}>{channel}</option>)}
        </select>
        <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Destination" value={form.destination} onChange={(e) => setForm({ ...form, destination: e.target.value })} required />
        <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Reason" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} />
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white md:col-span-3">Save suppression</button>
      </form>
      {error && <p className="text-sm text-red-600">{error}</p>}
      <ul className="rounded-xl border border-slate-200 bg-white p-5 text-sm">
        {(items.data ?? []).map((item) => <li key={`${item.channel}-${item.destination}`}>{item.channel} · {item.destination} · {item.reason}</li>)}
        {items.data?.length === 0 && <li className="text-slate-500">No suppressed destinations are stored.</li>}
      </ul>
    </div>
  )
}

export function SubscriptionsPage() {
  const queryClient = useQueryClient()
  const [name, setName] = useState('')
  const groups = useQuery({
    queryKey: ['subscription-groups'],
    queryFn: async () => (await api.get<ApiResponse<{ groupId: string; name: string; channel: string }[]>>('/api/v1/subscription-groups')).data.data,
  })
  const create = useMutation({
    mutationFn: async () => api.post('/api/v1/subscription-groups', { name, channel: 'EMAIL' }),
    onSuccess: () => {
      setName('')
      queryClient.invalidateQueries({ queryKey: ['subscription-groups'] })
    },
  })
  return (
    <div className="space-y-6">
      <h2 className="text-2xl font-semibold">Subscription groups</h2>
      <form className="flex gap-3 rounded-xl border border-slate-200 bg-white p-5" onSubmit={(event) => { event.preventDefault(); create.mutate() }}>
        <input className="flex-1 rounded-md border border-slate-300 px-3 py-2" placeholder="Group name" value={name} onChange={(e) => setName(e.target.value)} required />
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white">Create group</button>
      </form>
      <ul className="rounded-xl border border-slate-200 bg-white p-5 text-sm">
        {(groups.data ?? []).map((group) => <li key={group.groupId}>{group.name} · {group.groupId}</li>)}
        {groups.data?.length === 0 && <li className="text-slate-500">No subscription groups stored.</li>}
      </ul>
    </div>
  )
}

export function PlacementsPage() {
  const queryClient = useQueryClient()
  const { hasPermission } = useAuth()
  const [form, setForm] = useState({ name: '', page: '/', segmentId: '', body: 'Hi {{firstName}}' })
  const placements = useQuery({
    queryKey: ['placements'],
    queryFn: async () => (await api.get<ApiResponse<{ placementId: string; name: string; page: string; body: string }[]>>('/api/v1/personalization/placements')).data.data,
  })
  const segments = useQuery({
    queryKey: ['segments'],
    enabled: hasPermission('segments:read'),
    queryFn: async () => (await api.get<ApiResponse<Segment[]>>('/api/v1/segments')).data.data,
  })
  const create = useMutation({
    mutationFn: async () => api.post('/api/v1/personalization/placements', form),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['placements'] }),
  })
  const customers = useQuery({
    queryKey: ['customers-placements'],
    enabled: hasPermission('customers:read'),
    queryFn: async () => (await api.get<ApiResponse<{ items: CustomerSummary[] }>>('/api/v1/customers?size=50')).data.data.items,
  })
  const [previewCustomerId, setPreviewCustomerId] = useState('')
  const [preview, setPreview] = useState('')
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Website personalization</h2>
        <p className="mt-1 text-sm text-slate-600">Placements render stored copy for a customer. The SDK reads them with an API key.</p>
      </div>
      <form className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5" onSubmit={(event: FormEvent) => { event.preventDefault(); create.mutate() }}>
        <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
        <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Page" value={form.page} onChange={(e) => setForm({ ...form, page: e.target.value })} />
        <select className="rounded-md border border-slate-300 px-3 py-2" value={form.segmentId} onChange={(e) => setForm({ ...form, segmentId: e.target.value })}>
          <option value="">All customers</option>
          {(segments.data ?? []).map((segment) => <option key={segment.segmentId} value={segment.segmentId}>{segment.name}</option>)}
        </select>
        <textarea className="min-h-24 rounded-md border border-slate-300 px-3 py-2" value={form.body} onChange={(e) => setForm({ ...form, body: e.target.value })} required />
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white">Save placement</button>
      </form>
      <select className="w-full rounded-md border border-slate-300 px-3 py-2" value={previewCustomerId} onChange={(e) => setPreviewCustomerId(e.target.value)}>
        <option value="">Preview for a stored customer</option>
        {(customers.data ?? []).map((customer) => <option key={customer.customerId} value={customer.customerId}>{customer.email ?? customer.customerId}</option>)}
      </select>
      {preview && <p className="rounded-xl border border-slate-200 bg-white p-4 text-sm">{preview}</p>}
      <ul className="rounded-xl border border-slate-200 bg-white p-5 text-sm">
        {(placements.data ?? []).map((item) => (
          <li key={item.placementId} className="flex items-center justify-between gap-3 py-1">
            <span>{item.name} · {item.page} · {item.body}</span>
            <button
              className="text-teal-800 hover:underline"
              disabled={!previewCustomerId}
              onClick={async () => {
                const response = await api.get<ApiResponse<{ body: string }>>(`/api/v1/personalization/placements/${item.placementId}/preview`, { params: { customerId: previewCustomerId } })
                setPreview(response.data.data.body)
              }}
            >
              Preview
            </button>
          </li>
        ))}
      </ul>
    </div>
  )
}

export function CopyAssistantPage() {
  const [channel, setChannel] = useState('EMAIL')
  const [goal, setGoal] = useState('reorder')
  const [draft, setDraft] = useState<{ subject?: string; body?: string; source?: string } | null>(null)
  const [error, setError] = useState('')
  async function onDraft(event: FormEvent) {
    event.preventDefault()
    setError('')
    try {
      const response = await api.post<ApiResponse<{ subject?: string; body?: string; source?: string }>>('/api/v1/copy/draft', { channel, goal, tone: 'direct' })
      setDraft(response.data.data)
    } catch (err) {
      setError(apiErrorMessage(err))
    }
  }
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Copy assistant</h2>
        <p className="mt-1 text-sm text-slate-600">Drafts are composed from stored templates for the selected channel, or from personalization tokens when no template exists.</p>
      </div>
      <form className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5 md:grid-cols-2" onSubmit={onDraft}>
        <select className="rounded-md border border-slate-300 px-3 py-2" value={channel} onChange={(e) => setChannel(e.target.value)}>
          {['EMAIL', 'SMS', 'PUSH', 'WHATSAPP', 'IN_APP', 'RCS'].map((item) => <option key={item}>{item}</option>)}
        </select>
        <input className="rounded-md border border-slate-300 px-3 py-2" value={goal} onChange={(e) => setGoal(e.target.value)} />
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white md:col-span-2">Compose draft</button>
      </form>
      {error && <p className="text-sm text-red-600">{error}</p>}
      {draft && (
        <section className="rounded-xl border border-slate-200 bg-white p-5 text-sm">
          <p className="text-slate-500">Source: {draft.source}</p>
          {draft.subject && <p className="mt-2 font-medium">{draft.subject}</p>}
          <p className="mt-2 whitespace-pre-wrap">{draft.body}</p>
        </section>
      )}
    </div>
  )
}

export function AlertsPage() {
  const queryClient = useQueryClient()
  const [form, setForm] = useState({ name: 'Low sends', metric: 'sent', threshold: '1' })
  const alerts = useQuery({
    queryKey: ['alerts'],
    queryFn: async () => (await api.get<ApiResponse<{ alertId: string; name: string; metric: string; value: number; threshold: number; firing: boolean }[]>>('/api/v1/alerts')).data.data,
  })
  const create = useMutation({
    mutationFn: async () => api.post('/api/v1/alerts', { ...form, threshold: Number(form.threshold) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['alerts'] }),
  })
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Alerts</h2>
        <p className="mt-1 text-sm text-slate-600">Alert values come from stored campaign analytics. An alert fires when the stored metric is below the threshold.</p>
      </div>
      <form className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5 md:grid-cols-3" onSubmit={(event) => { event.preventDefault(); create.mutate() }}>
        <input className="rounded-md border border-slate-300 px-3 py-2" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
        <select className="rounded-md border border-slate-300 px-3 py-2" value={form.metric} onChange={(e) => setForm({ ...form, metric: e.target.value })}>
          {['sent', 'opens', 'clicks', 'conversions'].map((metric) => <option key={metric}>{metric}</option>)}
        </select>
        <input className="rounded-md border border-slate-300 px-3 py-2" type="number" value={form.threshold} onChange={(e) => setForm({ ...form, threshold: e.target.value })} />
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white md:col-span-3">Save alert</button>
      </form>
      <ul className="rounded-xl border border-slate-200 bg-white p-5 text-sm">
        {(alerts.data ?? []).map((alert) => (
          <li key={alert.alertId}>{alert.name} · {alert.metric} {alert.value} / {alert.threshold} · {alert.firing ? 'firing' : 'ok'}</li>
        ))}
        {alerts.data?.length === 0 && <li className="text-slate-500">No alert rules stored.</li>}
      </ul>
    </div>
  )
}

export function ExportsPage() {
  const queryClient = useQueryClient()
  const exports = useQuery({
    queryKey: ['exports'],
    queryFn: async () => (await api.get<ApiResponse<{ exportId: string; type: string; recordCount: number }[]>>('/api/v1/exports')).data.data,
  })
  const create = useMutation({
    mutationFn: async (type: string) => api.post('/api/v1/exports', { type }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['exports'] }),
  })
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Data exports</h2>
        <p className="mt-1 text-sm text-slate-600">Exports store the current customer or event records. Counts come from those stored rows.</p>
      </div>
      <div className="flex gap-3">
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white" onClick={() => create.mutate('CUSTOMERS')}>Export customers</button>
        <button className="rounded-md border border-slate-300 px-4 py-2" onClick={() => create.mutate('EVENTS')}>Export events</button>
      </div>
      <ul className="rounded-xl border border-slate-200 bg-white p-5 text-sm">
        {(exports.data ?? []).map((item) => <li key={item.exportId}>{item.type} · {item.recordCount} records · {item.exportId}</li>)}
        {exports.data?.length === 0 && <li className="text-slate-500">No exports stored yet.</li>}
      </ul>
    </div>
  )
}

export function CouponsPage() {
  const queryClient = useQueryClient()
  const [name, setName] = useState('')
  const [codes, setCodes] = useState('SAVE10, SAVE20')
  const [error, setError] = useState('')
  const pools = useQuery({
    queryKey: ['coupons'],
    queryFn: async () => (await api.get<ApiResponse<{ poolId: string; name: string; remaining: number; assigned: number }[]>>('/api/v1/coupons')).data.data,
  })
  const create = useMutation({
    mutationFn: async () => api.post('/api/v1/coupons', { name, codes: codes.split(',').map((item) => item.trim()).filter(Boolean) }),
    onSuccess: () => {
      setName('')
      queryClient.invalidateQueries({ queryKey: ['coupons'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Coupons</h2>
        <p className="mt-1 text-sm text-slate-600">Unique codes are assigned from stored pools. Campaigns skip a send when no codes remain.</p>
      </div>
      <form className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5" onSubmit={(event) => { event.preventDefault(); create.mutate() }}>
        <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Pool name" value={name} onChange={(e) => setName(e.target.value)} required />
        <textarea className="min-h-20 rounded-md border border-slate-300 px-3 py-2" value={codes} onChange={(e) => setCodes(e.target.value)} />
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white">Save pool</button>
      </form>
      {error && <p className="text-sm text-red-600">{error}</p>}
      <ul className="rounded-xl border border-slate-200 bg-white p-5 text-sm">
        {(pools.data ?? []).map((pool) => <li key={pool.poolId}>{pool.name} · {pool.poolId} · {pool.remaining} remaining · {pool.assigned} assigned</li>)}
        {pools.data?.length === 0 && <li className="text-slate-500">No coupon pools stored.</li>}
      </ul>
    </div>
  )
}

export function CalculatedAttributesPage() {
  const queryClient = useQueryClient()
  const [form, setForm] = useState({ key: 'order_count', label: 'Order count', eventName: 'Order Placed', aggregation: 'COUNT', property: 'amount' })
  const [error, setError] = useState('')
  const items = useQuery({
    queryKey: ['calculated-attributes'],
    queryFn: async () => (await api.get<ApiResponse<{ key: string; label: string; eventName: string; aggregation: string; lastComputedAt?: string }[]>>('/api/v1/calculated-attributes')).data.data,
  })
  const save = useMutation({
    mutationFn: async () => api.post('/api/v1/calculated-attributes', form),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['calculated-attributes'] }),
    onError: (err) => setError(apiErrorMessage(err)),
  })
  const recompute = useMutation({
    mutationFn: async (key: string) => api.post(`/api/v1/calculated-attributes/${key}/recompute`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['calculated-attributes'] }),
    onError: (err) => setError(apiErrorMessage(err)),
  })
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Calculated attributes</h2>
        <p className="mt-1 text-sm text-slate-600">Values are written onto customer profiles from stored events. Segment rules can use custom.key after recompute.</p>
      </div>
      <form className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5 md:grid-cols-2" onSubmit={(event) => { event.preventDefault(); save.mutate() }}>
        <input className="rounded-md border border-slate-300 px-3 py-2" value={form.key} onChange={(e) => setForm({ ...form, key: e.target.value })} />
        <input className="rounded-md border border-slate-300 px-3 py-2" value={form.label} onChange={(e) => setForm({ ...form, label: e.target.value })} />
        <input className="rounded-md border border-slate-300 px-3 py-2" value={form.eventName} onChange={(e) => setForm({ ...form, eventName: e.target.value })} />
        <select className="rounded-md border border-slate-300 px-3 py-2" value={form.aggregation} onChange={(e) => setForm({ ...form, aggregation: e.target.value })}>
          <option>COUNT</option>
          <option>SUM</option>
          <option>LAST</option>
        </select>
        <input className="rounded-md border border-slate-300 px-3 py-2" value={form.property} onChange={(e) => setForm({ ...form, property: e.target.value })} />
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white">Save attribute</button>
      </form>
      {error && <p className="text-sm text-red-600">{error}</p>}
      <ul className="rounded-xl border border-slate-200 bg-white p-5 text-sm">
        {(items.data ?? []).map((item) => (
          <li key={item.key} className="flex items-center justify-between gap-3 py-1">
            <span>{item.label} · {item.key} · {item.aggregation} of {item.eventName}{item.lastComputedAt ? ` · computed ${new Date(item.lastComputedAt).toLocaleString()}` : ''}</span>
            <button className="text-teal-800 hover:underline" onClick={() => recompute.mutate(item.key)}>Recompute</button>
          </li>
        ))}
        {items.data?.length === 0 && <li className="text-slate-500">No calculated attributes stored.</li>}
      </ul>
    </div>
  )
}

export function AudienceDestinationsPage() {
  const queryClient = useQueryClient()
  const { hasPermission } = useAuth()
  const [form, setForm] = useState({ name: '', provider: 'CUSTOM', endpoint: '' })
  const [segmentId, setSegmentId] = useState('')
  const [result, setResult] = useState('')
  const [error, setError] = useState('')
  const destinations = useQuery({
    queryKey: ['audience-destinations'],
    queryFn: async () => (await api.get<ApiResponse<{ destinationId: string; name: string; provider: string; lastStatus: string }[]>>('/api/v1/audience-destinations')).data.data,
  })
  const segments = useQuery({
    queryKey: ['segments'],
    enabled: hasPermission('segments:read'),
    queryFn: async () => (await api.get<ApiResponse<Segment[]>>('/api/v1/segments')).data.data,
  })
  const save = useMutation({
    mutationFn: async () => api.post('/api/v1/audience-destinations', form),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['audience-destinations'] }),
    onError: (err) => setError(apiErrorMessage(err)),
  })
  async function sync(destinationId: string) {
    setError('')
    try {
      const response = await api.post<ApiResponse<{ lastStatus: string; recordCount: number; acceptedByProvider: boolean }>>(`/api/v1/audience-destinations/${destinationId}/sync`, { segmentId })
      setResult(`${response.data.data.lastStatus} · ${response.data.data.recordCount} hashed emails · provider accepted: ${response.data.data.acceptedByProvider ? 'yes' : 'no'}`)
      queryClient.invalidateQueries({ queryKey: ['audience-destinations'] })
    } catch (err) {
      setError(apiErrorMessage(err))
    }
  }
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Audience destinations</h2>
        <p className="mt-1 text-sm text-slate-600">Segment emails are hashed before export. A destination is marked synced only when its endpoint accepts the payload.</p>
      </div>
      <form className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5 md:grid-cols-3" onSubmit={(event) => { event.preventDefault(); save.mutate() }}>
        <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
        <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Provider" value={form.provider} onChange={(e) => setForm({ ...form, provider: e.target.value })} />
        <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Endpoint URL (optional)" value={form.endpoint} onChange={(e) => setForm({ ...form, endpoint: e.target.value })} />
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white md:col-span-3">Save destination</button>
      </form>
      <select className="w-full rounded-md border border-slate-300 px-3 py-2" value={segmentId} onChange={(e) => setSegmentId(e.target.value)}>
        <option value="">Select a segment to sync</option>
        {(segments.data ?? []).map((segment) => <option key={segment.segmentId} value={segment.segmentId}>{segment.name}</option>)}
      </select>
      {result && <p className="text-sm text-teal-700">{result}</p>}
      {error && <p className="text-sm text-red-600">{error}</p>}
      <ul className="rounded-xl border border-slate-200 bg-white p-5 text-sm">
        {(destinations.data ?? []).map((item) => (
          <li key={item.destinationId} className="flex items-center justify-between gap-3 py-1">
            <span>{item.name} · {item.provider} · {item.lastStatus}</span>
            <button className="text-teal-800 hover:underline" disabled={!segmentId} onClick={() => sync(item.destinationId)}>Sync segment</button>
          </li>
        ))}
        {destinations.data?.length === 0 && <li className="text-slate-500">No audience destinations stored.</li>}
      </ul>
    </div>
  )
}

export function FeedbackPage() {
  const [form, setForm] = useState({ channel: 'EMAIL', destination: '', type: 'BOUNCE' })
  const [result, setResult] = useState('')
  const [error, setError] = useState('')
  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    setError('')
    try {
      const response = await api.post<ApiResponse<{ destination: string; reason: string }>>('/api/v1/feedback', form)
      setResult(`${response.data.data.destination} suppressed as ${response.data.data.reason}`)
    } catch (err) {
      setError(apiErrorMessage(err))
    }
  }
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Provider feedback</h2>
        <p className="mt-1 text-sm text-slate-600">Bounce, complaint, and unsubscribe notices are stored as suppressions so later sends skip that destination.</p>
      </div>
      <form className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5 md:grid-cols-3" onSubmit={onSubmit}>
        <select className="rounded-md border border-slate-300 px-3 py-2" value={form.channel} onChange={(e) => setForm({ ...form, channel: e.target.value })}>
          {['EMAIL', 'SMS', 'WHATSAPP', 'RCS'].map((channel) => <option key={channel}>{channel}</option>)}
        </select>
        <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Destination" value={form.destination} onChange={(e) => setForm({ ...form, destination: e.target.value })} required />
        <select className="rounded-md border border-slate-300 px-3 py-2" value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })}>
          <option>BOUNCE</option>
          <option>COMPLAINT</option>
          <option>UNSUBSCRIBE</option>
        </select>
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white md:col-span-3">Store feedback</button>
      </form>
      {result && <p className="text-sm text-teal-700">{result}</p>}
      {error && <p className="text-sm text-red-600">{error}</p>}
    </div>
  )
}

export function InboundPage() {
  const { hasPermission } = useAuth()
  const [form, setForm] = useState({ customerId: '', channel: 'SMS', body: '' })
  const [result, setResult] = useState('')
  const [error, setError] = useState('')
  const customers = useQuery({
    queryKey: ['customers-inbound'],
    enabled: hasPermission('customers:read'),
    queryFn: async () => (await api.get<ApiResponse<{ items: CustomerSummary[] }>>('/api/v1/customers?size=50')).data.data.items,
  })
  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    setError('')
    try {
      const response = await api.post('/api/v1/inbound', form)
      setResult(response.data.message)
    } catch (err) {
      setError(apiErrorMessage(err))
    }
  }
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Inbound messages</h2>
        <p className="mt-1 text-sm text-slate-600">Replies are stored as Inbound Message events and can trigger journeys or campaigns that listen for that event name.</p>
      </div>
      <form className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5" onSubmit={onSubmit}>
        <select className="rounded-md border border-slate-300 px-3 py-2" value={form.customerId} onChange={(e) => setForm({ ...form, customerId: e.target.value })} required>
          <option value="">Select a customer</option>
          {(customers.data ?? []).map((customer) => <option key={customer.customerId} value={customer.customerId}>{customer.email ?? customer.customerId}</option>)}
        </select>
        <select className="rounded-md border border-slate-300 px-3 py-2" value={form.channel} onChange={(e) => setForm({ ...form, channel: e.target.value })}>
          {['SMS', 'WHATSAPP', 'RCS', 'EMAIL'].map((channel) => <option key={channel}>{channel}</option>)}
        </select>
        <textarea className="min-h-24 rounded-md border border-slate-300 px-3 py-2" value={form.body} onChange={(e) => setForm({ ...form, body: e.target.value })} required />
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white">Store inbound message</button>
      </form>
      {result && <p className="text-sm text-teal-700">{result}</p>}
      {error && <p className="text-sm text-red-600">{error}</p>}
    </div>
  )
}

export function InformPage() {
  const { hasPermission } = useAuth()
  const [form, setForm] = useState({ customerId: '', channel: 'IN_APP', subject: 'Notice', body: 'Hello {{firstName}}' })
  const [result, setResult] = useState('')
  const [error, setError] = useState('')
  const customers = useQuery({
    queryKey: ['customers-inform'],
    enabled: hasPermission('customers:read'),
    queryFn: async () => (await api.get<ApiResponse<{ items: CustomerSummary[] }>>('/api/v1/customers?size=50')).data.data.items,
  })
  async function onSend(event: FormEvent) {
    event.preventDefault()
    setError('')
    try {
      const response = await api.post<ApiResponse<{ status: string; error?: string }>>('/api/v1/inform/send', form)
      setResult(`${response.data.data.status}${response.data.data.error ? ` · ${response.data.data.error}` : ''}`)
    } catch (err) {
      setError(apiErrorMessage(err))
    }
  }
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Inform</h2>
        <p className="mt-1 text-sm text-slate-600">Inform sends one transactional message. It is marked sent only when the provider or inbox accepts it.</p>
      </div>
      <form className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5" onSubmit={onSend}>
        <select className="rounded-md border border-slate-300 px-3 py-2" value={form.customerId} onChange={(e) => setForm({ ...form, customerId: e.target.value })} required>
          <option value="">Select a customer</option>
          {(customers.data ?? []).map((customer) => <option key={customer.customerId} value={customer.customerId}>{customer.email ?? customer.customerId}</option>)}
        </select>
        <select className="rounded-md border border-slate-300 px-3 py-2" value={form.channel} onChange={(e) => setForm({ ...form, channel: e.target.value })}>
          {['IN_APP', 'EMAIL', 'SMS', 'PUSH', 'WHATSAPP', 'RCS', 'CARDS', 'ON_SITE'].map((channel) => <option key={channel}>{channel}</option>)}
        </select>
        <input className="rounded-md border border-slate-300 px-3 py-2" value={form.subject} onChange={(e) => setForm({ ...form, subject: e.target.value })} />
        <textarea className="min-h-24 rounded-md border border-slate-300 px-3 py-2" value={form.body} onChange={(e) => setForm({ ...form, body: e.target.value })} />
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white">Send</button>
      </form>
      {result && <p className="text-sm text-teal-700">{result}</p>}
      {error && <p className="text-sm text-red-600">{error}</p>}
    </div>
  )
}
