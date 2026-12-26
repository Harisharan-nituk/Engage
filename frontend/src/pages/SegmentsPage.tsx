import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, Segment } from '../api/types'
import { useAuth } from '../auth/AuthContext'

export function SegmentsPage() {
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [error, setError] = useState('')
  const [form, setForm] = useState({
    name: '',
    match: 'ALL',
    type: 'PROFILE',
    field: 'city',
    operator: 'EQUALS',
    value: '',
  })

  const segments = useQuery({
    queryKey: ['segments'],
    queryFn: async () => (await api.get<ApiResponse<Segment[]>>('/api/v1/segments')).data.data,
  })

  const create = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<Segment>>('/api/v1/segments', {
      name: form.name,
      match: form.match,
      rules: [{
        type: form.type,
        field: form.field,
        operator: form.operator,
        value: form.value || undefined,
      }],
    })).data.data,
    onSuccess: () => {
      setForm({ ...form, name: '', value: '' })
      queryClient.invalidateQueries({ queryKey: ['segments'] })
      queryClient.invalidateQueries({ queryKey: ['segment-overview'] })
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
        <h2 className="text-2xl font-semibold">Audience segments</h2>
        <p className="mt-1 text-sm text-slate-600">Membership is computed from stored profiles and events. Counts stay at zero until matching records exist.</p>
      </div>

      {hasPermission('segments:write') && (
        <form onSubmit={onCreate} className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="font-semibold">Create a segment</h3>
          <div className="mt-4 grid gap-3 md:grid-cols-3">
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Segment name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
            <select className="rounded-md border border-slate-300 px-3 py-2" value={form.match} onChange={(e) => setForm({ ...form, match: e.target.value })}>
              <option value="ALL">Match all rules</option>
              <option value="ANY">Match any rule</option>
            </select>
            <select
              className="rounded-md border border-slate-300 px-3 py-2"
              value={form.type}
              onChange={(e) => setForm({
                ...form,
                type: e.target.value,
                field: e.target.value === 'EVENT' ? 'Order Placed' : 'city',
                operator: e.target.value === 'EVENT' ? 'PERFORMED' : 'EQUALS',
              })}
            >
              <option value="PROFILE">Profile rule</option>
              <option value="EVENT">Event rule</option>
            </select>
            {form.type === 'PROFILE' ? (
              <select className="rounded-md border border-slate-300 px-3 py-2" value={form.field} onChange={(e) => setForm({ ...form, field: e.target.value })}>
                <option value="city">City</option>
                <option value="country">Country</option>
                <option value="email">Email</option>
                <option value="phone">Phone</option>
                <option value="language">Language</option>
              </select>
            ) : (
              <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Event name" value={form.field} onChange={(e) => setForm({ ...form, field: e.target.value })} required />
            )}
            <select className="rounded-md border border-slate-300 px-3 py-2" value={form.operator} onChange={(e) => setForm({ ...form, operator: e.target.value })}>
              {form.type === 'PROFILE' ? (
                <>
                  <option value="EQUALS">Equals</option>
                  <option value="CONTAINS">Contains</option>
                  <option value="EXISTS">Exists</option>
                  <option value="NOT_EXISTS">Does not exist</option>
                </>
              ) : (
                <>
                  <option value="PERFORMED">Performed</option>
                  <option value="NOT_PERFORMED">Not performed</option>
                </>
              )}
            </select>
            {form.type === 'PROFILE' && (form.operator === 'EQUALS' || form.operator === 'CONTAINS') && (
              <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Value" value={form.value} onChange={(e) => setForm({ ...form, value: e.target.value })} required />
            )}
          </div>
          <button className="mt-4 rounded-md bg-teal-700 px-4 py-2 text-white">Create segment</button>
          {error && <p className="mt-2 text-sm text-red-600">{error}</p>}
        </form>
      )}

      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[640px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Segment</th>
              <th className="px-4 py-3">Members</th>
              <th className="px-4 py-3">Last evaluated</th>
            </tr>
          </thead>
          <tbody>
            {(segments.data ?? []).map((segment) => (
              <tr key={segment.segmentId} className="border-t border-slate-100">
                <td className="px-4 py-3">
                  <Link className="font-medium text-teal-800 hover:underline" to={`/segments/${segment.segmentId}`}>{segment.name}</Link>
                  <p className="text-xs text-slate-500">{segment.segmentId}</p>
                </td>
                <td className="px-4 py-3">{segment.memberCount}</td>
                <td className="px-4 py-3">{segment.lastEvaluatedAt ? new Date(segment.lastEvaluatedAt).toLocaleString() : '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {segments.isLoading && <p className="p-4 text-sm text-slate-500">Loading segments…</p>}
        {segments.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No segments created yet.</p>}
      </section>
    </div>
  )
}
