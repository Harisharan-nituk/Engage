import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'
import type { ApiResponse, AuditLog, PageResponse } from '../api/types'

export function AuditPage() {
  const logs = useQuery({
    queryKey: ['audit'],
    queryFn: async () => (await api.get<ApiResponse<PageResponse<AuditLog>>>('/api/v1/audit-logs?page=0&size=50')).data.data,
  })

  return (
    <div className="space-y-6">
      <h2 className="text-2xl font-semibold">Audit logs</h2>
      <section className="overflow-hidden rounded-xl border border-slate-200 bg-white">
        <table className="w-full text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Time</th>
              <th className="px-4 py-3">Action</th>
              <th className="px-4 py-3">Resource</th>
            </tr>
          </thead>
          <tbody>
            {(logs.data?.items ?? []).map((item) => (
              <tr key={item.id} className="border-t border-slate-100">
                <td className="px-4 py-3">{new Date(item.createdAt).toLocaleString()}</td>
                <td className="px-4 py-3">{item.action}</td>
                <td className="px-4 py-3">{item.resourceType} {item.resourceId}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {logs.data?.items.length === 0 && <p className="p-4 text-sm text-slate-500">No audit events yet.</p>}
      </section>
    </div>
  )
}
