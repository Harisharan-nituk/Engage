import { Link, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, PageResponse, Segment, SegmentMember } from '../api/types'
import { useAuth } from '../auth/AuthContext'

export function SegmentDetailPage() {
  const { segmentId = '' } = useParams()
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()

  const segment = useQuery({
    queryKey: ['segment', segmentId],
    queryFn: async () => (await api.get<ApiResponse<Segment>>(`/api/v1/segments/${segmentId}`)).data.data,
  })
  const members = useQuery({
    queryKey: ['segment-members', segmentId],
    queryFn: async () => (await api.get<ApiResponse<PageResponse<SegmentMember>>>(`/api/v1/segments/${segmentId}/members?page=0&size=50`)).data.data,
  })
  const evaluate = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<Segment>>(`/api/v1/segments/${segmentId}/evaluate`)).data.data,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['segment', segmentId] })
      queryClient.invalidateQueries({ queryKey: ['segment-members', segmentId] })
      queryClient.invalidateQueries({ queryKey: ['segments'] })
    },
  })

  if (segment.isLoading) {
    return <p className="text-sm text-slate-500">Loading segment…</p>
  }
  if (segment.isError || !segment.data) {
    return <p className="text-sm text-red-600">{apiErrorMessage(segment.error) || 'Segment not found'}</p>
  }

  return (
    <div className="space-y-6">
      <div>
        <Link to="/segments" className="text-sm text-teal-800 hover:underline">Back to segments</Link>
        <h2 className="mt-2 text-2xl font-semibold">{segment.data.name}</h2>
        <p className="mt-1 text-sm text-slate-600">{segment.data.memberCount} members from stored profiles and events.</p>
      </div>
      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <h3 className="font-semibold">Rules</h3>
        <p className="mt-1 text-sm text-slate-500">Match {segment.data.match}</p>
        <pre className="mt-3 overflow-x-auto rounded-md bg-slate-50 p-3 text-xs">{JSON.stringify(segment.data.rules, null, 2)}</pre>
        {hasPermission('segments:write') && (
          <button className="mt-4 rounded-md border border-slate-300 px-4 py-2 text-sm" onClick={() => evaluate.mutate()}>
            Recompute membership
          </button>
        )}
        <button
          className="mt-4 ml-3 rounded-md border border-slate-300 px-4 py-2 text-sm"
          onClick={async () => {
            const response = await api.get(`/api/v1/segments/${segmentId}/export`)
            const blob = new Blob([JSON.stringify(response.data.data, null, 2)], { type: 'application/json' })
            const url = URL.createObjectURL(blob)
            const link = document.createElement('a')
            link.href = url
            link.download = `${segmentId}-members.json`
            link.click()
            URL.revokeObjectURL(url)
          }}
        >
          Export members
        </button>
      </section>
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[640px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Customer</th>
              <th className="px-4 py-3">Email</th>
              <th className="px-4 py-3">City</th>
            </tr>
          </thead>
          <tbody>
            {(members.data?.items ?? []).map((member) => (
              <tr key={member.customerId} className="border-t border-slate-100">
                <td className="px-4 py-3">
                  <Link className="text-teal-800 hover:underline" to={`/customers/${member.customerId}`}>
                    {[member.firstName, member.lastName].filter(Boolean).join(' ') || member.customerId}
                  </Link>
                </td>
                <td className="px-4 py-3">{member.email ?? '—'}</td>
                <td className="px-4 py-3">{member.city ?? '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {members.data?.items.length === 0 && <p className="p-4 text-sm text-slate-500">No customers currently match this segment.</p>}
      </section>
    </div>
  )
}
