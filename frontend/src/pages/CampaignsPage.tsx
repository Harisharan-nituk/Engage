import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, Campaign, Segment } from '../api/types'
import { useAuth } from '../auth/AuthContext'

const CHANNELS = ['EMAIL', 'SMS', 'PUSH', 'WHATSAPP', 'IN_APP', 'WEB_PUSH', 'CARDS', 'ON_SITE', 'RCS'] as const

export function CampaignsPage() {
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [error, setError] = useState('')
  const [form, setForm] = useState({
    name: '',
    channel: 'EMAIL',
    segmentId: '',
    subject: '',
    body: '',
    holdoutPercent: '0',
    kind: 'ONE_TIME',
    triggerEventName: '',
    intervalHours: '24',
    conversionEventName: '',
    variantBBody: '',
    optimizeSendTime: false,
    displayType: 'INBOX',
    couponPoolId: '',
    localeLanguage: '',
    localeBody: '',
    geofenceLatitude: '18.52',
    geofenceLongitude: '73.85',
    geofenceRadiusMeters: '5000',
  })

  const campaigns = useQuery({
    queryKey: ['campaigns'],
    queryFn: async () => (await api.get<ApiResponse<Campaign[]>>('/api/v1/campaigns')).data.data,
  })
  const segments = useQuery({
    queryKey: ['segments'],
    enabled: hasPermission('segments:read'),
    queryFn: async () => (await api.get<ApiResponse<Segment[]>>('/api/v1/segments')).data.data,
  })

  const create = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<Campaign>>('/api/v1/campaigns', {
      name: form.name,
      channel: form.channel,
      segmentId: form.segmentId,
      subject: form.subject || undefined,
      body: form.body,
      holdoutPercent: Number(form.holdoutPercent) || 0,
      kind: form.kind,
      triggerEventName: form.kind === 'TRIGGERED' || form.kind === 'GEOFENCE' ? (form.triggerEventName || 'Location Updated') : undefined,
      geofenceLatitude: form.kind === 'GEOFENCE' ? Number(form.geofenceLatitude) : undefined,
      geofenceLongitude: form.kind === 'GEOFENCE' ? Number(form.geofenceLongitude) : undefined,
      geofenceRadiusMeters: form.kind === 'GEOFENCE' ? Number(form.geofenceRadiusMeters) : undefined,
      intervalHours: form.kind === 'PERIODIC' ? Number(form.intervalHours) : undefined,
      conversionEventName: form.conversionEventName || undefined,
      variantBBody: form.variantBBody || undefined,
      variantBPercent: form.variantBBody ? 50 : undefined,
      optimizeSendTime: form.optimizeSendTime,
      displayType: form.channel === 'IN_APP' ? form.displayType : undefined,
      couponPoolId: form.couponPoolId || undefined,
      localeBodies: form.localeLanguage && form.localeBody ? { [form.localeLanguage]: form.localeBody } : undefined,
    })).data.data,
    onSuccess: () => {
      setForm({ ...form, name: '', subject: '', body: '', holdoutPercent: '0' })
      queryClient.invalidateQueries({ queryKey: ['campaigns'] })
      queryClient.invalidateQueries({ queryKey: ['campaign-overview'] })
    },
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
        <h2 className="text-2xl font-semibold">Campaigns</h2>
        <p className="mt-1 text-sm text-slate-600">
          Campaigns target a stored segment. Publishing records the audience and sends when the channel is ready.
        </p>
        {hasPermission('campaigns:write') && (
          <Link to="/campaigns/editor" className="mt-3 inline-block rounded-md bg-teal-700 px-4 py-2 text-sm text-white">Open visual editor</Link>
        )}
      </div>

      {hasPermission('campaigns:write') && (
        <form onSubmit={onCreate} className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="font-semibold">Create a draft campaign</h3>
          <div className="mt-4 grid gap-3 md:grid-cols-2">
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Campaign name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
            <select className="rounded-md border border-slate-300 px-3 py-2" value={form.channel} onChange={(e) => setForm({ ...form, channel: e.target.value })}>
              {CHANNELS.map((channel) => (
                <option key={channel} value={channel}>{channel.replaceAll('_', ' ')}</option>
              ))}
            </select>
            <select className="rounded-md border border-slate-300 px-3 py-2 md:col-span-2" value={form.segmentId} onChange={(e) => setForm({ ...form, segmentId: e.target.value })} required>
              <option value="">Select an audience segment</option>
              {(segments.data ?? []).map((segment) => (
                <option key={segment.segmentId} value={segment.segmentId}>
                  {segment.name} · {segment.memberCount} members
                </option>
              ))}
            </select>
            <input className="rounded-md border border-slate-300 px-3 py-2 md:col-span-2" placeholder="Subject (optional)" value={form.subject} onChange={(e) => setForm({ ...form, subject: e.target.value })} />
            <textarea className="min-h-28 rounded-md border border-slate-300 px-3 py-2 md:col-span-2" placeholder="Message body" value={form.body} onChange={(e) => setForm({ ...form, body: e.target.value })} required />
            <input className="rounded-md border border-slate-300 px-3 py-2" type="number" min={0} max={50} placeholder="Holdout percent" value={form.holdoutPercent} onChange={(e) => setForm({ ...form, holdoutPercent: e.target.value })} />
            <select className="rounded-md border border-slate-300 px-3 py-2" value={form.kind} onChange={(e) => setForm({ ...form, kind: e.target.value })}>
              <option value="ONE_TIME">One-time</option>
              <option value="TRIGGERED">Triggered</option>
              <option value="PERIODIC">Periodic</option>
              <option value="GEOFENCE">Geofence</option>
            </select>
            {(form.kind === 'TRIGGERED' || form.kind === 'GEOFENCE') && (
              <input className="rounded-md border border-slate-300 px-3 py-2" placeholder={form.kind === 'GEOFENCE' ? 'Location Updated' : 'Trigger event name'} value={form.triggerEventName} onChange={(e) => setForm({ ...form, triggerEventName: e.target.value })} required={form.kind === 'TRIGGERED'} />
            )}
            {form.kind === 'GEOFENCE' && (
              <>
                <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Latitude" value={form.geofenceLatitude} onChange={(e) => setForm({ ...form, geofenceLatitude: e.target.value })} />
                <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Longitude" value={form.geofenceLongitude} onChange={(e) => setForm({ ...form, geofenceLongitude: e.target.value })} />
                <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Radius meters" value={form.geofenceRadiusMeters} onChange={(e) => setForm({ ...form, geofenceRadiusMeters: e.target.value })} />
              </>
            )}
            {form.kind === 'PERIODIC' && (
              <input className="rounded-md border border-slate-300 px-3 py-2" type="number" min={1} placeholder="Interval hours" value={form.intervalHours} onChange={(e) => setForm({ ...form, intervalHours: e.target.value })} />
            )}
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Conversion event name" value={form.conversionEventName} onChange={(e) => setForm({ ...form, conversionEventName: e.target.value })} />
            <textarea className="min-h-20 rounded-md border border-slate-300 px-3 py-2 md:col-span-2" placeholder="Variant B body (optional A/B test)" value={form.variantBBody} onChange={(e) => setForm({ ...form, variantBBody: e.target.value })} />
            <label className="flex items-center gap-2 text-sm md:col-span-2">
              <input type="checkbox" checked={form.optimizeSendTime} onChange={(e) => setForm({ ...form, optimizeSendTime: e.target.checked })} />
              Queue delivery until the customer's stored best hour
            </label>
            {form.channel === 'IN_APP' && (
              <select className="rounded-md border border-slate-300 px-3 py-2" value={form.displayType} onChange={(e) => setForm({ ...form, displayType: e.target.value })}>
                <option value="INBOX">Inbox</option>
                <option value="BANNER">Banner</option>
                <option value="POPUP">Popup</option>
                <option value="FULLSCREEN">Fullscreen</option>
              </select>
            )}
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Coupon pool ID (optional)" value={form.couponPoolId} onChange={(e) => setForm({ ...form, couponPoolId: e.target.value })} />
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Locale language, e.g. hi" value={form.localeLanguage} onChange={(e) => setForm({ ...form, localeLanguage: e.target.value })} />
            <textarea className="min-h-20 rounded-md border border-slate-300 px-3 py-2 md:col-span-2" placeholder="Localized body for that language" value={form.localeBody} onChange={(e) => setForm({ ...form, localeBody: e.target.value })} />
          </div>
          {(segments.data?.length ?? 0) === 0 && (
            <p className="mt-3 text-sm text-slate-500">Create a segment first so this campaign has a real audience.</p>
          )}
          <button className="mt-4 rounded-md bg-teal-700 px-4 py-2 text-white" disabled={!form.segmentId}>Create draft</button>
          {error && <p className="mt-2 text-sm text-red-600">{error}</p>}
        </form>
      )}

      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[720px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Campaign</th>
              <th className="px-4 py-3">Channel</th>
              <th className="px-4 py-3">Audience</th>
              <th className="px-4 py-3">Status</th>
            </tr>
          </thead>
          <tbody>
            {(campaigns.data ?? []).map((campaign) => (
              <tr key={campaign.campaignId} className="border-t border-slate-100">
                <td className="px-4 py-3">
                  <Link className="font-medium text-teal-800 hover:underline" to={`/campaigns/${campaign.campaignId}`}>{campaign.name}</Link>
                  <p className="text-xs text-slate-500">{campaign.segmentName}</p>
                </td>
                <td className="px-4 py-3">{campaign.channel.replaceAll('_', ' ')}</td>
                <td className="px-4 py-3">{campaign.audienceCount}</td>
                <td className="px-4 py-3">{campaign.status.replaceAll('_', ' ')}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {campaigns.isLoading && <p className="p-4 text-sm text-slate-500">Loading campaigns…</p>}
        {campaigns.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No campaigns created yet.</p>}
      </section>
    </div>
  )
}
