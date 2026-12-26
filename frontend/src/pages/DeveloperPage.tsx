import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiKey, ApiResponse } from '../api/types'

export function DeveloperPage() {
  const queryClient = useQueryClient()
  const [name, setName] = useState('')
  const [secret, setSecret] = useState('')
  const [error, setError] = useState('')
  const keys = useQuery({
    queryKey: ['api-keys'],
    queryFn: async () => (await api.get<ApiResponse<ApiKey[]>>('/api/v1/api-keys')).data.data,
  })
  const create = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<ApiKey>>('/api/v1/api-keys', { name })).data.data,
    onSuccess: (created) => {
      setName('')
      setSecret(created.secret ?? '')
      queryClient.invalidateQueries({ queryKey: ['api-keys'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })
  const revoke = useMutation({
    mutationFn: async (keyId: string) => api.post(`/api/v1/api-keys/${keyId}/revoke`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['api-keys'] }),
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
        <h2 className="text-2xl font-semibold">Developer portal</h2>
        <p className="mt-1 text-sm text-slate-600">API keys can identify customers, ingest events, save devices and push tokens, read inbox or cards, and send Inform messages with the X-Api-Key header. The secret is shown only once.</p>
        <pre className="overflow-x-auto rounded-xl border border-slate-200 bg-white p-4 text-xs">{`SDK collection
POST /api/v1/sdk/identify
POST /api/v1/sdk/events
PUT /api/v1/sdk/push
PUT /api/v1/sdk/customers/{customerId}/devices
GET /api/v1/sdk/inbox?customerId=
GET /api/v1/sdk/cards?customerId=
GET /api/v1/sdk/onsite?customerId=
GET /api/v1/sdk/personalization?customerId=&page=
POST /api/v1/inform/send
Browser SDK: /engage-sdk.js
iOS SDK: sdks/ios
Android SDK: sdks/android
new Engage({ apiKey, baseUrl }).track({ eventName, email })`}</pre>
      </div>
      <form onSubmit={onCreate} className="flex gap-3 rounded-xl border border-slate-200 bg-white p-5">
        <input className="flex-1 rounded-md border border-slate-300 px-3 py-2" placeholder="Key name" value={name} onChange={(e) => setName(e.target.value)} required />
        <button className="rounded-md bg-teal-700 px-4 py-2 text-white">Create key</button>
      </form>
      {secret && <p className="rounded-md bg-amber-50 p-3 text-sm">Copy this secret now: <code>{secret}</code></p>}
      {error && <p className="text-sm text-red-600">{error}</p>}
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[560px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Name</th>
              <th className="px-4 py-3">Prefix</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3"></th>
            </tr>
          </thead>
          <tbody>
            {(keys.data ?? []).map((key) => (
              <tr key={key.keyId} className="border-t border-slate-100">
                <td className="px-4 py-3">{key.name}</td>
                <td className="px-4 py-3">{key.prefix}</td>
                <td className="px-4 py-3">{key.revoked ? 'Revoked' : 'Active'}</td>
                <td className="px-4 py-3">
                  {!key.revoked && <button className="text-teal-800 hover:underline" onClick={() => revoke.mutate(key.keyId)}>Revoke</button>}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        {keys.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No API keys stored yet.</p>}
      </section>
    </div>
  )
}
