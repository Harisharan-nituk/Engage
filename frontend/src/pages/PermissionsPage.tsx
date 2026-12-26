import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'
import type { ApiResponse, RoleDefinition } from '../api/types'

export function PermissionsPage() {
  const roles = useQuery({
    queryKey: ['roles'],
    queryFn: async () => (await api.get<ApiResponse<RoleDefinition[]>>('/api/v1/roles')).data.data,
  })

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Permissions</h2>
        <p className="mt-1 text-sm text-slate-600">These permissions are stored per organization and enforced by the API.</p>
      </div>
      {(roles.data ?? []).map((role) => (
        <section key={role.role} className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="font-semibold">{role.role.replaceAll('_', ' ')}</h3>
          <div className="mt-3 flex flex-wrap gap-2">
            {role.permissions.map((permission) => (
              <span key={permission} className="rounded-full bg-slate-100 px-2.5 py-1 text-xs text-slate-700">{permission}</span>
            ))}
          </div>
        </section>
      ))}
      {roles.isLoading && <p className="text-sm text-slate-500">Loading roles…</p>}
    </div>
  )
}
