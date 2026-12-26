import { useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, Customer360, CustomerSummary } from '../api/types'
import { useAuth } from '../auth/AuthContext'

export function CustomerDetailPage() {
  const { customerId = '' } = useParams()
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [sourceCustomerId, setSourceCustomerId] = useState('')
  const [error, setError] = useState('')

  const customer = useQuery({
    queryKey: ['customer', customerId],
    queryFn: async () => (await api.get<ApiResponse<Customer360>>(`/api/v1/customers/${customerId}`)).data.data,
  })

  const exportData = useMutation({
    mutationFn: async () => (await api.get(`/api/v1/privacy/customers/${customerId}/export`)).data.data,
    onSuccess: (data) => {
      const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' })
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = `${customerId}-export.json`
      link.click()
      URL.revokeObjectURL(url)
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })
  const erase = useMutation({
    mutationFn: async () => api.post(`/api/v1/privacy/customers/${customerId}/erase`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['customers'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })
  const merge = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<CustomerSummary>>(`/api/v1/customers/${customerId}/merge`, { sourceCustomerId })).data.data,
    onSuccess: () => {
      setSourceCustomerId('')
      queryClient.invalidateQueries({ queryKey: ['customer', customerId] })
      queryClient.invalidateQueries({ queryKey: ['customers'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })

  function onMerge(event: FormEvent) {
    event.preventDefault()
    setError('')
    merge.mutate()
  }

  if (customer.isLoading) {
    return <p className="text-sm text-slate-500">Loading customer…</p>
  }
  if (customer.isError || !customer.data) {
    return <p className="text-sm text-red-600">{apiErrorMessage(customer.error) || 'Customer not found'}</p>
  }

  const profile = customer.data
  const name = [profile.firstName, profile.lastName].filter(Boolean).join(' ') || profile.customerId

  return (
    <div className="space-y-6">
      <div>
        <Link to="/customers" className="text-sm text-teal-800 hover:underline">Back to customers</Link>
        <h2 className="mt-2 text-2xl font-semibold">{name}</h2>
        <p className="mt-1 text-sm text-slate-600">{profile.customerId}</p>
      </div>

      <div className="grid gap-4 md:grid-cols-2">
        <section className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="font-semibold">Profile</h3>
          <dl className="mt-3 grid grid-cols-1 gap-2 text-sm sm:grid-cols-2">
            <dt className="text-slate-500">Email</dt><dd>{profile.email ?? '—'}</dd>
            <dt className="text-slate-500">Phone</dt><dd>{profile.phone ?? '—'}</dd>
            <dt className="text-slate-500">External ID</dt><dd>{profile.externalId ?? '—'}</dd>
            <dt className="text-slate-500">City</dt><dd>{profile.city ?? '—'}</dd>
            <dt className="text-slate-500">Country</dt><dd>{profile.country ?? '—'}</dd>
            <dt className="text-slate-500">Language</dt><dd>{profile.language ?? '—'}</dd>
            <dt className="text-slate-500">Registered</dt><dd>{profile.registrationDate ? new Date(profile.registrationDate).toLocaleString() : '—'}</dd>
            <dt className="text-slate-500">Last active</dt><dd>{profile.lastActiveAt ? new Date(profile.lastActiveAt).toLocaleString() : '—'}</dd>
          </dl>
        </section>
        <section className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="font-semibold">Identities</h3>
          <ul className="mt-3 space-y-2 text-sm">
            {profile.identities.map((identity) => (
              <li key={`${identity.type}-${identity.value}`}>{identity.type}: {identity.value}</li>
            ))}
            {profile.identities.length === 0 && <li className="text-slate-500">No identities attached.</li>}
          </ul>
        </section>
      </div>

      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <h3 className="font-semibold">Custom attributes</h3>
        <pre className="mt-3 overflow-x-auto rounded-md bg-slate-50 p-3 text-xs">{JSON.stringify(profile.customAttributes ?? {}, null, 2)}</pre>
      </section>

      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <h3 className="font-semibold">Recent events</h3>
        <p className="mt-1 text-sm text-slate-500">{profile.eventCount} stored events for this customer.</p>
        {profile.recentEvents.length === 0 ? (
          <p className="mt-3 text-sm text-slate-500">No events are stored for this customer.</p>
        ) : (
          <ul className="mt-3 space-y-2 text-sm">
            {profile.recentEvents.map((event) => (
              <li key={event.eventId}>
                {event.eventName} · {new Date(event.occurredAt).toLocaleString()}
                {event.source ? ` · ${event.source}` : ''}
              </li>
            ))}
          </ul>
        )}
      </section>

      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <h3 className="font-semibold">Segments</h3>
        {profile.segmentMemberships.length === 0 ? (
          <p className="mt-2 text-sm text-slate-500">This customer is not in any evaluated segment.</p>
        ) : (
          <ul className="mt-2 list-disc space-y-1 pl-5 text-sm">
            {profile.segmentMemberships.map((name) => <li key={name}>{name}</li>)}
          </ul>
        )}
        <h3 className="mt-5 font-semibold">Campaigns</h3>
        {profile.campaignHistory.length === 0 ? (
          <p className="mt-2 text-sm text-slate-500">No published campaigns currently include this customer.</p>
        ) : (
          <ul className="mt-2 list-disc space-y-1 pl-5 text-sm">
            {profile.campaignHistory.map((item) => <li key={item}>{item}</li>)}
          </ul>
        )}
        <h3 className="mt-5 font-semibold">Journeys</h3>
        {(profile.journeyHistory ?? []).length === 0 ? (
          <p className="mt-2 text-sm text-slate-500">No published journeys currently include this customer.</p>
        ) : (
          <ul className="mt-2 list-disc space-y-1 pl-5 text-sm">
            {(profile.journeyHistory ?? []).map((item) => <li key={item}>{item}</li>)}
          </ul>
        )}
      </section>

      {hasPermission('customers:read') && (
        <section className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="font-semibold">Privacy</h3>
          <div className="mt-3 flex gap-3">
            <button className="rounded-md border border-slate-300 px-4 py-2 text-sm" onClick={() => exportData.mutate()}>Export stored data</button>
            {hasPermission('customers:write') && (
              <button className="rounded-md border border-red-300 px-4 py-2 text-sm text-red-700" onClick={() => erase.mutate()}>Erase profile</button>
            )}
          </div>
        </section>
      )}

      {hasPermission('customers:write') && (
        <form onSubmit={onMerge} className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="font-semibold">Merge another profile into this customer</h3>
          <div className="mt-3 flex gap-3">
            <input className="flex-1 rounded-md border border-slate-300 px-3 py-2" placeholder="Source customer ID" value={sourceCustomerId} onChange={(e) => setSourceCustomerId(e.target.value)} required />
            <button className="rounded-md bg-teal-700 px-4 py-2 text-white">Merge</button>
          </div>
          {error && <p className="mt-2 text-sm text-red-600">{error}</p>}
        </form>
      )}
    </div>
  )
}
