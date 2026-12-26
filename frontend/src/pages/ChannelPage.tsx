import { useEffect, useState, type FormEvent } from 'react'
import { useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, ChannelConfig } from '../api/types'
import { useAuth } from '../auth/AuthContext'

const CHANNELS: Record<string, { type: string; label: string; providers: string[]; senderLabel: string; endpointLabel?: string; credentialLabel: string }> = {
  email: { type: 'EMAIL', label: 'Email', providers: ['SMTP', 'SENDGRID'], senderLabel: 'From address', endpointLabel: 'SMTP host', credentialLabel: 'SMTP password or API key' },
  sms: { type: 'SMS', label: 'SMS', providers: ['TWILIO'], senderLabel: 'Sender ID or from number', endpointLabel: 'Twilio account SID', credentialLabel: 'Twilio auth token' },
  push: { type: 'PUSH', label: 'Push', providers: ['FCM', 'APNS'], senderLabel: 'App identifier or bundle ID', endpointLabel: 'APNS teamId:keyId', credentialLabel: 'FCM service account JSON or APNS private key' },
  whatsapp: { type: 'WHATSAPP', label: 'WhatsApp', providers: ['META'], senderLabel: 'Phone number ID', credentialLabel: 'Access token' },
  'in-app': { type: 'IN_APP', label: 'In-app', providers: ['INTERNAL'], senderLabel: 'Display name', credentialLabel: 'Optional credential' },
  'web-push': { type: 'WEB_PUSH', label: 'Web push', providers: ['VAPID'], senderLabel: 'VAPID public key', credentialLabel: 'VAPID private key' },
  cards: { type: 'CARDS', label: 'Cards', providers: ['INTERNAL'], senderLabel: 'Display name', credentialLabel: 'Optional credential' },
  'on-site': { type: 'ON_SITE', label: 'On-site', providers: ['INTERNAL'], senderLabel: 'Display name', credentialLabel: 'Optional credential' },
  rcs: { type: 'RCS', label: 'RCS', providers: ['TWILIO'], senderLabel: 'RCS sender ID', endpointLabel: 'Twilio account SID', credentialLabel: 'Twilio auth token' },
}

export function ChannelPage() {
  const { channelSlug = '' } = useParams()
  const channel = CHANNELS[channelSlug]
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [form, setForm] = useState({
    provider: channel?.providers[0] ?? '',
    senderIdentity: '',
    endpoint: '',
    credential: '',
    enabled: true,
  })

  const config = useQuery({
    queryKey: ['channel', channel?.type],
    enabled: Boolean(channel),
    queryFn: async () => (await api.get<ApiResponse<ChannelConfig>>(`/api/v1/channels/${channel.type}`)).data.data,
  })

  useEffect(() => {
    if (!channel) {
      return
    }
    setForm({
      provider: config.data?.provider ?? channel.providers[0],
      senderIdentity: config.data?.senderIdentity ?? '',
      endpoint: config.data?.endpoint ?? '',
      credential: '',
      enabled: config.data?.configured ? config.data.enabled : true,
    })
  }, [channel, config.data])

  const save = useMutation({
    mutationFn: async () => (await api.put<ApiResponse<ChannelConfig>>(`/api/v1/channels/${channel.type}`, {
      provider: form.provider,
      senderIdentity: form.senderIdentity || undefined,
      endpoint: form.endpoint || undefined,
      credential: form.credential || undefined,
      enabled: form.enabled,
    })).data,
    onSuccess: (response) => {
      setError('')
      setMessage(response.message)
      setForm((current) => ({ ...current, credential: '' }))
      queryClient.invalidateQueries({ queryKey: ['channel', channel.type] })
      queryClient.invalidateQueries({ queryKey: ['channels'] })
      queryClient.invalidateQueries({ queryKey: ['channel-overview'] })
    },
    onError: (err) => {
      setMessage('')
      setError(apiErrorMessage(err))
    },
  })

  function onSave(event: FormEvent) {
    event.preventDefault()
    setError('')
    setMessage('')
    save.mutate()
  }

  if (!channel) {
    return <p className="text-sm text-red-600">Unknown channel.</p>
  }
  if (config.isLoading) {
    return <p className="text-sm text-slate-500">Loading channel settings…</p>
  }
  if (config.isError) {
    return <p className="text-sm text-red-600">{apiErrorMessage(config.error)}</p>
  }

  const current = config.data

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">{channel.label} channel</h2>
        <p className="mt-1 text-sm text-slate-600">
          Settings are stored for this organization. When the channel is ready, campaigns, journeys, and transactional messages send through the configured provider.
        </p>
      </div>

      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <h3 className="font-semibold">Status</h3>
        <dl className="mt-3 grid grid-cols-1 gap-2 text-sm sm:grid-cols-2">
          <dt className="text-slate-500">Settings stored</dt><dd>{current?.configured ? 'Yes' : 'No'}</dd>
          <dt className="text-slate-500">Enabled</dt><dd>{current?.enabled ? 'Yes' : 'No'}</dd>
          <dt className="text-slate-500">Credential stored</dt><dd>{current?.credentialPresent ? 'Yes' : 'No'}</dd>
          <dt className="text-slate-500">Delivery adapter</dt><dd>{current?.deliveryAdapterAvailable ? 'Connected' : 'Not connected'}</dd>
          <dt className="text-slate-500">Ready to send</dt><dd>{current?.deliveryReady ? 'Yes' : 'No'}</dd>
        </dl>
      </section>

      {hasPermission('channels:configure') ? (
        <form onSubmit={onSave} className="space-y-4 rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="font-semibold">Provider settings</h3>
          <label className="block text-sm">
            <span className="mb-1 block font-medium">Provider</span>
            <select className="w-full rounded-md border border-slate-300 px-3 py-2" value={form.provider} onChange={(e) => setForm({ ...form, provider: e.target.value })}>
              {channel.providers.map((provider) => <option key={provider} value={provider}>{provider}</option>)}
            </select>
          </label>
          <label className="block text-sm">
            <span className="mb-1 block font-medium">{channel.senderLabel}</span>
            <input className="w-full rounded-md border border-slate-300 px-3 py-2" value={form.senderIdentity} onChange={(e) => setForm({ ...form, senderIdentity: e.target.value })} />
          </label>
          {channel.endpointLabel && (form.provider === 'SMTP' || form.provider === 'TWILIO' || form.provider === 'APNS') && (
            <label className="block text-sm">
              <span className="mb-1 block font-medium">{channel.endpointLabel}</span>
              <input className="w-full rounded-md border border-slate-300 px-3 py-2" value={form.endpoint} onChange={(e) => setForm({ ...form, endpoint: e.target.value })} />
            </label>
          )}
          <label className="block text-sm">
            <span className="mb-1 block font-medium">{channel.credentialLabel}</span>
            <input
              type="password"
              className="w-full rounded-md border border-slate-300 px-3 py-2"
              value={form.credential}
              onChange={(e) => setForm({ ...form, credential: e.target.value })}
              placeholder={current?.credentialPresent ? 'Leave blank to keep the stored credential' : ''}
            />
          </label>
          <label className="flex items-center gap-2 text-sm">
            <input type="checkbox" checked={form.enabled} onChange={(e) => setForm({ ...form, enabled: e.target.checked })} />
            Mark these settings as enabled
          </label>
          <button className="rounded-md bg-teal-700 px-4 py-2 text-white">Save settings</button>
          {message && <p className="text-sm text-teal-700">{message}</p>}
          {error && <p className="text-sm text-red-600">{error}</p>}
        </form>
      ) : (
        <p className="text-sm text-slate-500">You can view channel status. Changing provider settings requires channel configuration permission.</p>
      )}
    </div>
  )
}
