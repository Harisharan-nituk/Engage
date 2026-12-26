import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, TransactionalMessage, TransactionalTrigger } from '../api/types'
import { useAuth } from '../auth/AuthContext'

const CHANNELS = ['EMAIL', 'SMS', 'PUSH', 'WHATSAPP', 'IN_APP', 'WEB_PUSH'] as const

export function TransactionalPage() {
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [form, setForm] = useState({ name: '', eventName: '', channel: 'EMAIL', subject: '', body: '' })
  const messages = useQuery({
    queryKey: ['transactional'],
    queryFn: async () => (await api.get<ApiResponse<TransactionalMessage[]>>('/api/v1/transactional')).data.data,
  })
  const triggers = useQuery({
    queryKey: ['transactional-triggers'],
    queryFn: async () => (await api.get<ApiResponse<TransactionalTrigger[]>>('/api/v1/transactional/triggers')).data.data,
  })
  const create = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<TransactionalMessage>>('/api/v1/transactional', {
      name: form.name,
      eventName: form.eventName,
      channel: form.channel,
      subject: form.subject || undefined,
      body: form.body,
    })).data.data,
    onSuccess: () => {
      setForm({ ...form, name: '', eventName: '', subject: '', body: '' })
      queryClient.invalidateQueries({ queryKey: ['transactional'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })
  const publish = useMutation({
    mutationFn: async (messageId: string) => (await api.post<ApiResponse<TransactionalMessage>>(`/api/v1/transactional/${messageId}/publish`)).data,
    onSuccess: (response) => {
      setMessage(response.message)
      queryClient.invalidateQueries({ queryKey: ['transactional'] })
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
        <h2 className="text-2xl font-semibold">Transactional</h2>
        <p className="mt-1 text-sm text-slate-600">Published transactional messages create trigger records when a matching stored event arrives, and send when the channel is ready.</p>
      </div>
      {hasPermission('transactional:write') && (
        <form onSubmit={onCreate} className="rounded-xl border border-slate-200 bg-white p-5">
          <div className="grid gap-3 md:grid-cols-2">
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Trigger event name" value={form.eventName} onChange={(e) => setForm({ ...form, eventName: e.target.value })} required />
            <select className="rounded-md border border-slate-300 px-3 py-2" value={form.channel} onChange={(e) => setForm({ ...form, channel: e.target.value })}>
              {CHANNELS.map((channel) => <option key={channel} value={channel}>{channel.replaceAll('_', ' ')}</option>)}
            </select>
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Subject (optional)" value={form.subject} onChange={(e) => setForm({ ...form, subject: e.target.value })} />
            <textarea className="min-h-24 rounded-md border border-slate-300 px-3 py-2 md:col-span-2" placeholder="Body" value={form.body} onChange={(e) => setForm({ ...form, body: e.target.value })} required />
          </div>
          <button className="mt-4 rounded-md bg-teal-700 px-4 py-2 text-white">Create draft</button>
        </form>
      )}
      {message && <p className="text-sm text-teal-700">{message}</p>}
      {error && <p className="text-sm text-red-600">{error}</p>}
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[640px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Message</th>
              <th className="px-4 py-3">Event</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3"></th>
            </tr>
          </thead>
          <tbody>
            {(messages.data ?? []).map((item) => (
              <tr key={item.messageId} className="border-t border-slate-100">
                <td className="px-4 py-3">{item.name}</td>
                <td className="px-4 py-3">{item.eventName}</td>
                <td className="px-4 py-3">{item.status}</td>
                <td className="px-4 py-3">
                  {hasPermission('transactional:write') && item.status === 'DRAFT' && (
                    <button className="text-teal-800 hover:underline" onClick={() => publish.mutate(item.messageId)}>Publish</button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <h3 className="px-4 pt-4 font-semibold">Stored triggers</h3>
        <table className="mt-2 w-full min-w-[640px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Message</th>
              <th className="px-4 py-3">Customer</th>
              <th className="px-4 py-3">Delivery attempted</th>
              <th className="px-4 py-3">Skipped</th>
            </tr>
          </thead>
          <tbody>
            {(triggers.data ?? []).map((trigger) => (
              <tr key={trigger.triggerId} className="border-t border-slate-100">
                <td className="px-4 py-3">{trigger.messageName}</td>
                <td className="px-4 py-3">{trigger.customerId}</td>
                <td className="px-4 py-3">{trigger.deliveryAttempted ? 'Yes' : 'No'}</td>
                <td className="px-4 py-3">{trigger.skippedDueToConsent ? 'Consent' : trigger.skippedDueToFrequencyCap ? 'Frequency cap' : '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {triggers.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No transactional triggers stored yet.</p>}
      </section>
    </div>
  )
}
