import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, Invitation, Member, Role } from '../api/types'
import { useAuth } from '../auth/AuthContext'

const ROLES: Role[] = ['ORGANIZATION_ADMIN', 'MARKETING_MANAGER', 'CAMPAIGN_MANAGER', 'ANALYST', 'DEVELOPER', 'VIEWER']

export function TeamPage() {
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [email, setEmail] = useState('')
  const [role, setRole] = useState<Role>('VIEWER')
  const [createdToken, setCreatedToken] = useState('')
  const [error, setError] = useState('')

  const members = useQuery({
    queryKey: ['members'],
    queryFn: async () => (await api.get<ApiResponse<Member[]>>('/api/v1/team/members')).data.data,
  })
  const invitations = useQuery({
    queryKey: ['invitations'],
    enabled: hasPermission('team:manage'),
    queryFn: async () => (await api.get<ApiResponse<Invitation[]>>('/api/v1/team/invitations')).data.data,
  })

  const invite = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<Invitation>>('/api/v1/team/invitations', { email, role })).data.data,
    onSuccess: (invitation) => {
      setCreatedToken(invitation.invitationToken ?? '')
      setEmail('')
      queryClient.invalidateQueries({ queryKey: ['invitations'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })

  function onInvite(event: FormEvent) {
    event.preventDefault()
    setError('')
    invite.mutate()
  }

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Team</h2>
        <p className="mt-1 text-sm text-slate-600">Invite colleagues and assign organization roles.</p>
      </div>
      {hasPermission('team:manage') && (
        <form onSubmit={onInvite} className="rounded-xl border border-slate-200 bg-white p-5">
          <div className="grid gap-3 md:grid-cols-[1fr_220px_auto]">
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Email" value={email} onChange={(e) => setEmail(e.target.value)} required />
            <select className="rounded-md border border-slate-300 px-3 py-2" value={role} onChange={(e) => setRole(e.target.value as Role)}>
              {ROLES.map((item) => <option key={item}>{item}</option>)}
            </select>
            <button className="rounded-md bg-teal-700 px-4 py-2 text-white">Invite</button>
          </div>
          <p className="mt-3 text-sm text-slate-500">If the email channel is ready, the invitation is sent. The token is also shown here so it can be shared if mail is not ready.</p>
          {createdToken && <p className="mt-2 break-all rounded-md bg-slate-50 p-3 text-sm">Invitation token: {createdToken}</p>}
          {error && <p className="mt-2 text-sm text-red-600">{error}</p>}
        </form>
      )}
      <section className="overflow-hidden rounded-xl border border-slate-200 bg-white">
        <table className="w-full text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Name</th>
              <th className="px-4 py-3">Email</th>
              <th className="px-4 py-3">Role</th>
              <th className="px-4 py-3">Status</th>
            </tr>
          </thead>
          <tbody>
            {(members.data ?? []).map((member) => (
              <tr key={member.membershipId} className="border-t border-slate-100">
                <td className="px-4 py-3">{member.firstName} {member.lastName}</td>
                <td className="px-4 py-3">{member.email}</td>
                <td className="px-4 py-3">{member.role}</td>
                <td className="px-4 py-3">{member.status}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {members.isLoading && <p className="p-4 text-sm text-slate-500">Loading members…</p>}
      </section>
      {hasPermission('team:manage') && (
        <section className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="font-semibold">Pending invitations</h3>
          <ul className="mt-3 space-y-2 text-sm">
            {(invitations.data ?? []).map((invitation) => (
              <li key={invitation.id}>{invitation.email} · {invitation.role} · expires {new Date(invitation.expiresAt).toLocaleString()}</li>
            ))}
            {invitations.data?.length === 0 && <li className="text-slate-500">No pending invitations.</li>}
          </ul>
        </section>
      )}
    </div>
  )
}
