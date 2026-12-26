import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, ConsentRecord, CustomerSummary } from '../api/types'
import { useAuth } from '../auth/AuthContext'

const CHANNELS = ['EMAIL', 'SMS', 'PUSH', 'WHATSAPP', 'IN_APP', 'WEB_PUSH', 'CARDS', 'ON_SITE', 'RCS'] as const

export function ConsentPage() {
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [error, setError] = useState('')
  const [form, setForm] = useState({ customerId: '', channel: 'EMAIL', status: 'OPTED_OUT' })
  const consents = useQuery({
    queryKey: ['consents'],
    queryFn: async () => (await api.get<ApiResponse<ConsentRecord[]>>('/api/v1/consents')).data.data,
  })
  const customers = useQuery({
    queryKey: ['customers-consent'],
    enabled: hasPermission('customers:read'),
    queryFn: async () => (await api.get<ApiResponse<{ items: CustomerSummary[] }>>('/api/v1/customers?size=50')).data.data.items,
  })
  const save = useMutation({
    mutationFn: async () => (await api.put<ApiResponse<ConsentRecord>>('/api/v1/consents', form)).data.data,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['consents'] }),
    onError: (err) => setError(apiErrorMessage(err)),
  })

  function onSave(event: FormEvent) {
    event.preventDefault()
    setError('')
    save.mutate()
  }

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Consent</h2>
        <p className="mt-1 text-sm text-slate-600">Opted-out customers are removed from campaign audiences and transactional triggers for that channel.</p>
      </div>
      {hasPermission('consent:manage') && (
        <form onSubmit={onSave} className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5 md:grid-cols-3">
          <select className="rounded-md border border-slate-300 px-3 py-2" value={form.customerId} onChange={(e) => setForm({ ...form, customerId: e.target.value })} required>
            <option value="">Select a customer</option>
            {(customers.data ?? []).map((customer) => (
              <option key={customer.customerId} value={customer.customerId}>
                {[customer.firstName, customer.lastName].filter(Boolean).join(' ') || customer.customerId}
              </option>
            ))}
          </select>
          <select className="rounded-md border border-slate-300 px-3 py-2" value={form.channel} onChange={(e) => setForm({ ...form, channel: e.target.value })}>
            {CHANNELS.map((channel) => <option key={channel} value={channel}>{channel.replaceAll('_', ' ')}</option>)}
          </select>
          <select className="rounded-md border border-slate-300 px-3 py-2" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
            <option value="OPTED_IN">Opted in</option>
            <option value="OPTED_OUT">Opted out</option>
          </select>
          <button className="rounded-md bg-teal-700 px-4 py-2 text-white md:col-span-3">Save consent</button>
          {error && <p className="text-sm text-red-600 md:col-span-3">{error}</p>}
        </form>
      )}
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[560px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Customer</th>
              <th className="px-4 py-3">Channel</th>
              <th className="px-4 py-3">Status</th>
            </tr>
          </thead>
          <tbody>
            {(consents.data ?? []).map((consent) => (
              <tr key={`${consent.customerId}-${consent.channel}`} className="border-t border-slate-100">
                <td className="px-4 py-3">{consent.customerId}</td>
                <td className="px-4 py-3">{consent.channel.replaceAll('_', ' ')}</td>
                <td className="px-4 py-3">{consent.status.replaceAll('_', ' ')}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {consents.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No consent records stored yet.</p>}
      </section>
    </div>
  )
}
