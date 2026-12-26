import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, CustomerEvent, EventOverview, IngestEventResponse, PageResponse } from '../api/types'
import { useAuth } from '../auth/AuthContext'

export function EventsPage() {
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [eventNameFilter, setEventNameFilter] = useState('')
  const [appliedName, setAppliedName] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [importJson, setImportJson] = useState('[{"eventName":"Order Placed","email":"riya@shop.test","properties":{"amount":40,"sku":"TEA-1"}}]')
  const [form, setForm] = useState({
    eventName: '',
    email: '',
    phone: '',
    externalId: '',
    anonymousId: '',
    customerId: '',
    source: 'dashboard',
  })

  const canIngest = hasPermission('events:write') || hasPermission('customers:write')
  const overview = useQuery({
    queryKey: ['event-overview'],
    queryFn: async () => (await api.get<ApiResponse<EventOverview>>('/api/v1/events/overview')).data.data,
  })
  const events = useQuery({
    queryKey: ['events', appliedName],
    queryFn: async () => (await api.get<ApiResponse<PageResponse<CustomerEvent>>>(`/api/v1/events?page=0&size=50&eventName=${encodeURIComponent(appliedName)}`)).data.data,
  })

  const ingest = useMutation({
    mutationFn: async () => {
      const payload = Object.fromEntries(Object.entries(form).filter(([, value]) => value.trim() !== ''))
      return (await api.post<ApiResponse<IngestEventResponse>>('/api/v1/events', payload)).data
    },
    onSuccess: (response) => {
      if (response.data.conflict) {
        setNotice(`Event stored without a profile. Resolve identity conflict ${response.data.conflictId} first.`)
      } else if (response.data.duplicate) {
        setNotice('Duplicate event ignored.')
      } else {
        setNotice(response.message)
        setForm({ eventName: '', email: '', phone: '', externalId: '', anonymousId: '', customerId: '', source: 'dashboard' })
      }
      queryClient.invalidateQueries({ queryKey: ['events'] })
      queryClient.invalidateQueries({ queryKey: ['event-overview'] })
      queryClient.invalidateQueries({ queryKey: ['customers'] })
      queryClient.invalidateQueries({ queryKey: ['customer-overview'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })

  function onIngest(event: FormEvent) {
    event.preventDefault()
    setError('')
    setNotice('')
    ingest.mutate()
  }

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Events</h2>
        <p className="mt-1 text-sm text-slate-600">Events are stored for this organization and attached to a profile only when identity resolution finds a single match.</p>
      </div>

      <div className="rounded-xl border border-slate-200 bg-white p-5">
        <p className="text-xs uppercase tracking-wide text-slate-500">Stored events</p>
        <p className="mt-2 text-2xl font-semibold">{overview.data?.storedEvents ?? '—'}</p>
      </div>

      {canIngest && (
        <form onSubmit={onIngest} className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="font-semibold">Ingest an event</h3>
          <div className="mt-4 grid gap-3 md:grid-cols-3">
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Event name" value={form.eventName} onChange={(e) => setForm({ ...form, eventName: e.target.value })} required />
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="External ID" value={form.externalId} onChange={(e) => setForm({ ...form, externalId: e.target.value })} />
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Anonymous ID" value={form.anonymousId} onChange={(e) => setForm({ ...form, anonymousId: e.target.value })} />
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Customer ID" value={form.customerId} onChange={(e) => setForm({ ...form, customerId: e.target.value })} />
          </div>
          <button className="mt-4 rounded-md bg-teal-700 px-4 py-2 text-white">Ingest event</button>
          {notice && <p className="mt-2 text-sm text-teal-800">{notice}</p>}
          {error && <p className="mt-2 text-sm text-red-600">{error}</p>}
        </form>
      )}

      {canIngest && (
        <form
          className="rounded-xl border border-slate-200 bg-white p-5"
          onSubmit={async (event) => {
            event.preventDefault()
            setError('')
            try {
              const eventsPayload = JSON.parse(importJson)
              const response = await api.post('/api/v1/events/import', { events: eventsPayload })
              setNotice(response.data.message)
              queryClient.invalidateQueries({ queryKey: ['events'] })
              queryClient.invalidateQueries({ queryKey: ['event-overview'] })
            } catch (err) {
              setError(apiErrorMessage(err))
            }
          }}
        >
          <h3 className="font-semibold">Import events</h3>
          <p className="mt-1 text-sm text-slate-500">Paste a JSON array of warehouse or file events. Identity resolution is the same as a single ingest.</p>
          <textarea className="mt-3 min-h-24 w-full rounded-md border border-slate-300 px-3 py-2 font-mono text-xs" value={importJson} onChange={(e) => setImportJson(e.target.value)} />
          <button className="mt-3 rounded-md bg-teal-700 px-4 py-2 text-white">Import events</button>
        </form>
      )}

      <form
        className="flex gap-3"
        onSubmit={(event) => {
          event.preventDefault()
          setAppliedName(eventNameFilter.trim())
        }}
      >
        <input className="flex-1 rounded-md border border-slate-300 px-3 py-2" placeholder="Filter by event name" value={eventNameFilter} onChange={(e) => setEventNameFilter(e.target.value)} />
        <button className="rounded-md border border-slate-300 px-4 py-2">Filter</button>
      </form>

      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[720px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Time</th>
              <th className="px-4 py-3">Event</th>
              <th className="px-4 py-3">Customer</th>
              <th className="px-4 py-3">Source</th>
            </tr>
          </thead>
          <tbody>
            {(events.data?.items ?? []).map((item) => (
              <tr key={item.eventId} className="border-t border-slate-100">
                <td className="px-4 py-3">{new Date(item.occurredAt).toLocaleString()}</td>
                <td className="px-4 py-3">
                  <p className="font-medium">{item.eventName}</p>
                  <p className="text-xs text-slate-500">{item.eventId}</p>
                </td>
                <td className="px-4 py-3">
                  {item.customerId ? (
                    <Link className="text-teal-800 hover:underline" to={`/customers/${item.customerId}`}>{item.customerId}</Link>
                  ) : (
                    <span className="text-amber-700">Unattached{item.conflictId ? ` · conflict ${item.conflictId}` : ''}</span>
                  )}
                </td>
                <td className="px-4 py-3">{item.source ?? '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {events.isLoading && <p className="p-4 text-sm text-slate-500">Loading events…</p>}
        {events.data?.items.length === 0 && (
          <p className="p-4 text-sm text-slate-500">{appliedName ? 'No events match this filter.' : 'No events stored yet.'}</p>
        )}
      </section>
    </div>
  )
}
