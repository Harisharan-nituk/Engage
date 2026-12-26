import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, IdentityConflict } from '../api/types'
import { useAuth } from '../auth/AuthContext'

export function IdentityConflictsPage() {
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [error, setError] = useState('')
  const conflicts = useQuery({
    queryKey: ['identity-conflicts'],
    queryFn: async () => (await api.get<ApiResponse<IdentityConflict[]>>('/api/v1/identity-conflicts')).data.data,
  })

  const resolve = useMutation({
    mutationFn: async ({ id, action, survivingCustomerId }: { id: string; action: string; survivingCustomerId?: string }) =>
      (await api.post(`/api/v1/identity-conflicts/${id}/resolve`, { action, survivingCustomerId })).data,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['identity-conflicts'] })
      queryClient.invalidateQueries({ queryKey: ['customers'] })
      queryClient.invalidateQueries({ queryKey: ['customer-overview'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })

  return (
    <div className="space-y-6">
      <div>
        <Link to="/customers" className="text-sm text-teal-800 hover:underline">Back to customers</Link>
        <h2 className="mt-2 text-2xl font-semibold">Identity conflicts</h2>
        <p className="mt-1 text-sm text-slate-600">These records appear when incoming identifiers match more than one profile. The platform does not merge them automatically.</p>
      </div>
      {error && <p className="text-sm text-red-600">{error}</p>}
      {(conflicts.data ?? []).map((conflict) => (
        <section key={conflict.id} className="rounded-xl border border-slate-200 bg-white p-5">
          <p className="text-xs uppercase tracking-wide text-slate-500">{conflict.status}</p>
          <p className="mt-1 text-sm text-slate-500">{new Date(conflict.createdAt).toLocaleString()}</p>
          <p className="mt-3 text-sm">Profiles: {conflict.customerIds.map((id) => (
            <Link key={id} to={`/customers/${id}`} className="mr-2 text-teal-800 hover:underline">{id}</Link>
          ))}</p>
          <pre className="mt-3 overflow-x-auto rounded-md bg-slate-50 p-3 text-xs">{JSON.stringify(conflict.incomingIdentities, null, 2)}</pre>
          {hasPermission('customers:write') && (
            <div className="mt-4 flex flex-wrap gap-2">
              {conflict.customerIds.map((id) => (
                <button
                  key={id}
                  className="rounded-md bg-teal-700 px-3 py-2 text-sm text-white"
                  onClick={() => resolve.mutate({ id: conflict.id, action: 'MERGE', survivingCustomerId: id })}
                >
                  Merge into {id}
                </button>
              ))}
              <button
                className="rounded-md border border-slate-300 px-3 py-2 text-sm"
                onClick={() => resolve.mutate({ id: conflict.id, action: 'KEEP_SEPARATE' })}
              >
                Keep separate
              </button>
            </div>
          )}
        </section>
      ))}
      {conflicts.data?.length === 0 && <p className="text-sm text-slate-500">No open identity conflicts.</p>}
    </div>
  )
}
