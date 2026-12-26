import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, InAppMessage } from '../api/types'

export function InboxPage() {
  const queryClient = useQueryClient()
  const inbox = useQuery({
    queryKey: ['inbox'],
    queryFn: async () => (await api.get<ApiResponse<InAppMessage[]>>('/api/v1/inbox')).data.data,
  })
  const markRead = useMutation({
    mutationFn: async (messageId: string) => api.post(`/api/v1/inbox/${messageId}/read`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['inbox'] }),
  })

  if (inbox.isLoading) return <p className="text-sm text-slate-500">Loading in-app inbox…</p>
  if (inbox.isError) return <p className="text-sm text-red-600">{apiErrorMessage(inbox.error)}</p>

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">In-app inbox</h2>
        <p className="mt-1 text-sm text-slate-600">
          These messages were stored by the in-app adapter after a campaign, journey, or transactional send.
        </p>
      </div>
      <section className="overflow-hidden rounded-xl border border-slate-200 bg-white">
        <ul className="divide-y divide-slate-100">
          {(inbox.data ?? []).map((message) => (
            <li key={message.messageId} className="px-4 py-3 text-sm">
              <p className="font-medium">{message.title}</p>
              <p className="mt-1 text-slate-600">{message.body}</p>
              <p className="mt-1 text-xs text-slate-500">{message.customerId} · {message.displayType ?? 'INBOX'} · {new Date(message.createdAt).toLocaleString()} · {message.read ? 'opened' : 'unread'}</p>
              {!message.read && (
                <button className="mt-2 rounded-md border border-slate-300 px-3 py-1 text-xs" onClick={() => markRead.mutate(message.messageId)}>
                  Mark opened
                </button>
              )}
            </li>
          ))}
        </ul>
        {inbox.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No in-app messages are stored yet.</p>}
      </section>
    </div>
  )
}
