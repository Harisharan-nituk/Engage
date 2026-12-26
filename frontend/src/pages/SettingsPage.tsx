import { useEffect, useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, Organization, Workspace } from '../api/types'
import { useAuth } from '../auth/AuthContext'

export function SettingsPage() {
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const organization = useQuery({
    queryKey: ['organization'],
    queryFn: async () => (await api.get<ApiResponse<Organization>>('/api/v1/organizations/current')).data.data,
  })
  const workspaces = useQuery({
    queryKey: ['workspaces'],
    queryFn: async () => (await api.get<ApiResponse<Workspace[]>>('/api/v1/workspaces')).data.data,
  })
  const [name, setName] = useState('')
  const [approvalRequired, setApprovalRequired] = useState(true)
  const [frequencyCap, setFrequencyCap] = useState('0')
  const [quietHoursEnabled, setQuietHoursEnabled] = useState(false)
  const [quietStart, setQuietStart] = useState('22')
  const [quietEnd, setQuietEnd] = useState('7')
  const [timezone, setTimezone] = useState('UTC')
  const [allowedIps, setAllowedIps] = useState('')
  const [totpSecret, setTotpSecret] = useState('')
  const [totpCode, setTotpCode] = useState('')
  const [workspaceName, setWorkspaceName] = useState('')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    if (organization.data) {
      setName(organization.data.name)
      setApprovalRequired(organization.data.campaignApprovalRequired)
      setFrequencyCap(String(organization.data.maxMessagesPerCustomerPerDay ?? 0))
      setQuietHoursEnabled(Boolean(organization.data.quietHoursEnabled))
      setQuietStart(String(organization.data.quietHoursStartHour ?? 22))
      setQuietEnd(String(organization.data.quietHoursEndHour ?? 7))
      setTimezone(organization.data.timezone || 'UTC')
      setAllowedIps((organization.data.allowedIps ?? []).join(', '))
    }
  }, [organization.data])

  const save = useMutation({
    mutationFn: async () => api.patch('/api/v1/organizations/current', {
      name,
      campaignApprovalRequired: approvalRequired,
      maxMessagesPerCustomerPerDay: Number(frequencyCap) || 0,
      quietHoursEnabled,
      quietHoursStartHour: Number(quietStart),
      quietHoursEndHour: Number(quietEnd),
      timezone,
      allowedIps: allowedIps.split(',').map((item) => item.trim()).filter(Boolean),
    }),
    onSuccess: () => {
      setMessage('Organization settings saved')
      queryClient.invalidateQueries({ queryKey: ['organization'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })

  const createWorkspace = useMutation({
    mutationFn: async () => api.post('/api/v1/workspaces', { name: workspaceName, environment: 'SANDBOX' }),
    onSuccess: () => {
      setWorkspaceName('')
      queryClient.invalidateQueries({ queryKey: ['workspaces'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })

  function onSave(event: FormEvent) {
    event.preventDefault()
    setError('')
    setMessage('')
    save.mutate()
  }

  return (
    <div className="space-y-6">
      <h2 className="text-2xl font-semibold">Organization settings</h2>
      <form onSubmit={onSave} className="space-y-4 rounded-xl border border-slate-200 bg-white p-5">
        <label className="block text-sm">
          <span className="mb-1 block font-medium">Organization name</span>
          <input className="w-full rounded-md border border-slate-300 px-3 py-2" value={name} onChange={(e) => setName(e.target.value)} disabled={!hasPermission('organization:manage')} />
        </label>
        <label className="flex items-center gap-2 text-sm">
          <input type="checkbox" checked={approvalRequired} onChange={(e) => setApprovalRequired(e.target.checked)} disabled={!hasPermission('organization:manage')} />
          Require approval before campaign launch
        </label>
        <label className="block text-sm">
          <span className="mb-1 block font-medium">Max transactional triggers per customer per day</span>
          <input className="w-40 rounded-md border border-slate-300 px-3 py-2" type="number" min={0} value={frequencyCap} onChange={(e) => setFrequencyCap(e.target.value)} disabled={!hasPermission('organization:manage')} />
          <span className="mt-1 block text-xs text-slate-500">0 means no frequency cap. Caps apply to stored sent deliveries.</span>
        </label>
        <label className="flex items-center gap-2 text-sm">
          <input type="checkbox" checked={quietHoursEnabled} onChange={(e) => setQuietHoursEnabled(e.target.checked)} disabled={!hasPermission('organization:manage')} />
          Quiet hours for campaign and journey sends
        </label>
        <div className="flex gap-3">
          <input className="w-24 rounded-md border border-slate-300 px-3 py-2" type="number" min={0} max={23} value={quietStart} onChange={(e) => setQuietStart(e.target.value)} />
          <input className="w-24 rounded-md border border-slate-300 px-3 py-2" type="number" min={0} max={23} value={quietEnd} onChange={(e) => setQuietEnd(e.target.value)} />
        </div>
        <label className="block text-sm">
          <span className="mb-1 block font-medium">Organization timezone</span>
          <input className="w-64 rounded-md border border-slate-300 px-3 py-2" value={timezone} onChange={(e) => setTimezone(e.target.value)} disabled={!hasPermission('organization:manage')} />
        </label>
        <label className="block text-sm">
          <span className="mb-1 block font-medium">Allowed IP addresses</span>
          <input className="w-full rounded-md border border-slate-300 px-3 py-2" placeholder="Leave blank to allow every address" value={allowedIps} onChange={(e) => setAllowedIps(e.target.value)} disabled={!hasPermission('organization:manage')} />
        </label>
        {hasPermission('organization:manage') && <button className="rounded-md bg-teal-700 px-4 py-2 text-white">Save settings</button>}
        {message && <p className="text-sm text-teal-700">{message}</p>}
        {error && <p className="text-sm text-red-600">{error}</p>}
      </form>
      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <h3 className="font-semibold">Authenticator login</h3>
        <p className="mt-1 text-sm text-slate-500">Setup stores a secret for this user. Login then requires a current authenticator code.</p>
        <div className="mt-3 flex flex-wrap gap-2">
          <button className="rounded-md border border-slate-300 px-4 py-2 text-sm" type="button" onClick={async () => {
            setError('')
            try {
              const response = await api.post<ApiResponse<{ secret: string }>>('/api/v1/auth/2fa/setup')
              setTotpSecret(response.data.data.secret)
            } catch (err) {
              setError(apiErrorMessage(err))
            }
          }}>Create authenticator secret</button>
          <input className="rounded-md border border-slate-300 px-3 py-2 text-sm" placeholder="Current code" value={totpCode} onChange={(e) => setTotpCode(e.target.value)} />
          <button className="rounded-md bg-teal-700 px-4 py-2 text-sm text-white" type="button" onClick={async () => {
            setError('')
            try {
              await api.post('/api/v1/auth/2fa/enable', { code: totpCode })
              setMessage('Authenticator login enabled')
            } catch (err) {
              setError(apiErrorMessage(err))
            }
          }}>Enable authenticator</button>
        </div>
        {totpSecret && <p className="mt-2 text-sm">Secret: <code>{totpSecret}</code></p>}
      </section>
      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <h3 className="font-semibold">Workspaces</h3>
        <ul className="mt-3 space-y-2 text-sm">
          {(workspaces.data ?? []).map((workspace) => (
            <li key={workspace.id}>{workspace.name} · {workspace.environment}{workspace.defaultWorkspace ? ' · default' : ''}</li>
          ))}
        </ul>
        {hasPermission('workspace:manage') && (
          <form
            className="mt-4 flex gap-2"
            onSubmit={(event) => {
              event.preventDefault()
              createWorkspace.mutate()
            }}
          >
            <input className="flex-1 rounded-md border border-slate-300 px-3 py-2" placeholder="New sandbox workspace" value={workspaceName} onChange={(e) => setWorkspaceName(e.target.value)} required />
            <button className="rounded-md border border-slate-300 px-4 py-2">Create</button>
          </form>
        )}
      </section>
    </div>
  )
}
