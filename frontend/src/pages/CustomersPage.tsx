import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, CustomerOverview, CustomerSummary, CustomAttribute, PageResponse, UpsertCustomerResponse } from '../api/types'
import { useAuth } from '../auth/AuthContext'

export function CustomersPage() {
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [q, setQ] = useState('')
  const [search, setSearch] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [form, setForm] = useState({
    email: '',
    phone: '',
    externalId: '',
    firstName: '',
    lastName: '',
    city: '',
    country: '',
  })
  const [attribute, setAttribute] = useState({ key: '', label: '', dataType: 'STRING' })
  const [importJson, setImportJson] = useState('[{"email":"import@shop.test","firstName":"Imported","city":"Pune"}]')

  const overview = useQuery({
    queryKey: ['customer-overview'],
    queryFn: async () => (await api.get<ApiResponse<CustomerOverview>>('/api/v1/customers/overview')).data.data,
  })
  const customers = useQuery({
    queryKey: ['customers', search],
    queryFn: async () => (await api.get<ApiResponse<PageResponse<CustomerSummary>>>(`/api/v1/customers?page=0&size=50&q=${encodeURIComponent(search)}`)).data.data,
  })
  const attributes = useQuery({
    queryKey: ['custom-attributes'],
    queryFn: async () => (await api.get<ApiResponse<CustomAttribute[]>>('/api/v1/custom-attributes')).data.data,
  })

  const create = useMutation({
    mutationFn: async () => {
      const payload = Object.fromEntries(Object.entries(form).filter(([, value]) => value.trim() !== ''))
      return (await api.post<ApiResponse<UpsertCustomerResponse>>('/api/v1/customers', payload)).data
    },
    onSuccess: (response) => {
      if (response.data.conflict) {
        setNotice(`Identity conflict ${response.data.conflictId} was recorded. Profiles were not merged.`)
      } else {
        setNotice(response.message)
        setForm({ email: '', phone: '', externalId: '', firstName: '', lastName: '', city: '', country: '' })
      }
      queryClient.invalidateQueries({ queryKey: ['customers'] })
      queryClient.invalidateQueries({ queryKey: ['customer-overview'] })
      queryClient.invalidateQueries({ queryKey: ['identity-conflicts'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })

  const createAttribute = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<CustomAttribute>>('/api/v1/custom-attributes', attribute)).data.data,
    onSuccess: () => {
      setAttribute({ key: '', label: '', dataType: 'STRING' })
      queryClient.invalidateQueries({ queryKey: ['custom-attributes'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })

  function onSearch(event: FormEvent) {
    event.preventDefault()
    setSearch(q.trim())
  }

  function onCreate(event: FormEvent) {
    event.preventDefault()
    setError('')
    setNotice('')
    create.mutate()
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h2 className="text-2xl font-semibold">Customer profiles</h2>
          <p className="mt-1 text-sm text-slate-600">Profiles are stored for this organization only. Identity conflicts are recorded instead of being merged automatically.</p>
        </div>
        <Link to="/customers/conflicts" className="rounded-md border border-slate-300 px-3 py-2 text-sm hover:bg-white">
          Open conflicts ({overview.data?.openConflicts ?? 0})
        </Link>
      </div>

      <div className="grid gap-4 md:grid-cols-2">
        <div className="rounded-xl border border-slate-200 bg-white p-5">
          <p className="text-xs uppercase tracking-wide text-slate-500">Active profiles</p>
          <p className="mt-2 text-2xl font-semibold">{overview.data?.activeProfiles ?? '—'}</p>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-5">
          <p className="text-xs uppercase tracking-wide text-slate-500">Open identity conflicts</p>
          <p className="mt-2 text-2xl font-semibold">{overview.data?.openConflicts ?? '—'}</p>
        </div>
      </div>

      {hasPermission('customers:write') && (
        <form onSubmit={onCreate} className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="font-semibold">Create or update a customer</h3>
          <p className="mt-1 text-sm text-slate-500">Matching email, phone, or external ID updates the existing profile. If those identifiers belong to different people, a conflict is opened.</p>
          <div className="mt-4 grid gap-3 md:grid-cols-3">
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="External ID" value={form.externalId} onChange={(e) => setForm({ ...form, externalId: e.target.value })} />
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="First name" value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} />
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Last name" value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} />
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="City" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} />
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Country" value={form.country} onChange={(e) => setForm({ ...form, country: e.target.value })} />
          </div>
          <button className="mt-4 rounded-md bg-teal-700 px-4 py-2 text-white">Save customer</button>
          {notice && <p className="mt-2 text-sm text-teal-800">{notice}</p>}
          {error && <p className="mt-2 text-sm text-red-600">{error}</p>}
        </form>
      )}

      <form onSubmit={onSearch} className="flex gap-3">
        <input className="flex-1 rounded-md border border-slate-300 px-3 py-2" placeholder="Search by name, email, phone, or ID" value={q} onChange={(e) => setQ(e.target.value)} />
        <button className="rounded-md border border-slate-300 px-4 py-2">Search</button>
      </form>

      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[640px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Customer</th>
              <th className="px-4 py-3">Email</th>
              <th className="px-4 py-3">Phone</th>
              <th className="px-4 py-3">Location</th>
            </tr>
          </thead>
          <tbody>
            {(customers.data?.items ?? []).map((customer) => (
              <tr key={customer.customerId} className="border-t border-slate-100">
                <td className="px-4 py-3">
                  <Link className="font-medium text-teal-800 hover:underline" to={`/customers/${customer.customerId}`}>
                    {[customer.firstName, customer.lastName].filter(Boolean).join(' ') || customer.customerId}
                  </Link>
                  <p className="text-xs text-slate-500">{customer.customerId}</p>
                </td>
                <td className="px-4 py-3">{customer.email ?? '—'}</td>
                <td className="px-4 py-3">{customer.phone ?? '—'}</td>
                <td className="px-4 py-3">{[customer.city, customer.country].filter(Boolean).join(', ') || '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {customers.isLoading && <p className="p-4 text-sm text-slate-500">Loading customers…</p>}
        {customers.data?.items.length === 0 && (
          <p className="p-4 text-sm text-slate-500">
            {search ? 'No customers match this search.' : 'No customer profiles stored yet.'}
          </p>
        )}
      </section>

      {hasPermission('customers:write') && (
        <form
          className="rounded-xl border border-slate-200 bg-white p-5"
          onSubmit={async (event) => {
            event.preventDefault()
            setError('')
            try {
              const customersPayload = JSON.parse(importJson)
              const response = await api.post('/api/v1/customers/import', { customers: customersPayload })
              setNotice(response.data.message)
              queryClient.invalidateQueries({ queryKey: ['customers'] })
              queryClient.invalidateQueries({ queryKey: ['customer-overview'] })
            } catch (err) {
              setError(apiErrorMessage(err))
            }
          }}
        >
          <h3 className="font-semibold">Import customers</h3>
          <p className="mt-1 text-sm text-slate-500">Paste a JSON array of customer records. Identity conflicts are recorded and not merged automatically.</p>
          <textarea className="mt-3 min-h-24 w-full rounded-md border border-slate-300 px-3 py-2 font-mono text-xs" value={importJson} onChange={(e) => setImportJson(e.target.value)} />
          <button className="mt-3 rounded-md bg-teal-700 px-4 py-2 text-white">Import</button>
        </form>
      )}

      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <h3 className="font-semibold">Custom attributes</h3>
        <ul className="mt-3 space-y-1 text-sm">
          {(attributes.data ?? []).map((item) => (
            <li key={item.key}>{item.label} · {item.key} · {item.dataType}</li>
          ))}
          {attributes.data?.length === 0 && <li className="text-slate-500">No custom attributes defined.</li>}
        </ul>
        {hasPermission('customers:write') && (
          <form
            className="mt-4 grid gap-3 md:grid-cols-[1fr_1fr_160px_auto]"
            onSubmit={(event) => {
              event.preventDefault()
              setError('')
              createAttribute.mutate()
            }}
          >
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="key_name" value={attribute.key} onChange={(e) => setAttribute({ ...attribute, key: e.target.value })} required />
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Label" value={attribute.label} onChange={(e) => setAttribute({ ...attribute, label: e.target.value })} required />
            <select className="rounded-md border border-slate-300 px-3 py-2" value={attribute.dataType} onChange={(e) => setAttribute({ ...attribute, dataType: e.target.value })}>
              <option>STRING</option>
              <option>NUMBER</option>
              <option>BOOLEAN</option>
              <option>DATE</option>
            </select>
            <button className="rounded-md border border-slate-300 px-4 py-2">Add</button>
          </form>
        )}
      </section>
    </div>
  )
}
