import { useQuery } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, InAppMessage } from '../api/types'

export function CardsPage({ kind }: { kind: 'cards' | 'onsite' }) {
  const messages = useQuery({
    queryKey: [kind],
    queryFn: async () => (await api.get<ApiResponse<InAppMessage[]>>(`/api/v1/${kind}`)).data.data,
  })
  if (messages.isLoading) return <p className="text-sm text-slate-500">Loading messages…</p>
  if (messages.isError) return <p className="text-sm text-red-600">{apiErrorMessage(messages.error)}</p>
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">{kind === 'cards' ? 'Content cards' : 'On-site messages'}</h2>
        <p className="mt-1 text-sm text-slate-600">These messages were stored only after the internal adapter accepted them.</p>
      </div>
      <section className="overflow-hidden rounded-xl border border-slate-200 bg-white">
        <ul className="divide-y divide-slate-100">
          {(messages.data ?? []).map((message) => (
            <li key={message.messageId} className="px-4 py-3 text-sm">
              <p className="font-medium">{message.title}</p>
              <p className="mt-1 text-slate-600">{message.body}</p>
              <p className="mt-1 text-xs text-slate-500">{message.customerId}</p>
            </li>
          ))}
        </ul>
        {messages.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No messages are stored yet.</p>}
      </section>
    </div>
  )
}
