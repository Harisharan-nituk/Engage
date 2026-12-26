import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, WebhookAttempt, WebhookEndpoint } from '../api/types'

export function WebhooksPage() {
  const queryClient = useQueryClient()
  const [url, setUrl] = useState('http://127.0.0.1:8099/engage-webhook')
  const [secret, setSecret] = useState('')
  const [error, setError] = useState('')
  const webhooks = useQuery({
    queryKey: ['webhooks'],
    queryFn: async () => (await api.get<ApiResponse<WebhookEndpoint[]>>('/api/v1/webhooks')).data.data,
  })
  const attempts = useQuery({
    queryKey: ['webhook-attempts'],
    queryFn: async () => (await api.get<ApiResponse<WebhookAttempt[]>>('/api/v1/webhooks/attempts')).data.data,
  })
  const create = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<WebhookEndpoint>>('/api/v1/webhooks', { url, enabled: true })).data.data,
    onSuccess: (created) => {
      setSecret(created.secret ?? '')
      queryClient.invalidateQueries({ queryKey: ['webhooks'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Webhooks</h2>
        <p className="mt-1 text-sm text-slate-600">Delivery attempts are stored after the platform posts message events. Failures stay failed; they are not marked delivered.</p>
      </div>
      <form onSubmit={(event: FormEvent) => { event.preventDefault(); setError(''); create.mutate() }} className="flex gap-2">
        <input className="flex-1 rounded-md border border-slate-300 px-3 py-2" value={url} onChange={(e) => setUrl(e.target.value)} required />
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white">Save webhook</button>
      </form>
      {secret && <p className="text-sm text-teal-700">Secret shown once: {secret}</p>}
      {error && <p className="text-sm text-red-600">{error}</p>}
      <ul className="space-y-2 text-sm">
        {(webhooks.data ?? []).map((item) => <li key={item.webhookId}>{item.url} · {item.enabled ? 'enabled' : 'disabled'}</li>)}
      </ul>
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <h3 className="px-4 pt-4 font-semibold">Stored attempts</h3>
        <table className="mt-2 w-full text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Event</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3">HTTP</th>
            </tr>
          </thead>
          <tbody>
            {(attempts.data ?? []).map((item, index) => (
              <tr key={`${item.webhookId}-${index}`} className="border-t border-slate-100">
                <td className="px-4 py-3">{item.eventName}</td>
                <td className="px-4 py-3">{item.status}</td>
                <td className="px-4 py-3">{item.httpStatus ?? item.error ?? '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {attempts.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No webhook attempts are stored yet.</p>}
      </section>
    </div>
  )
}
