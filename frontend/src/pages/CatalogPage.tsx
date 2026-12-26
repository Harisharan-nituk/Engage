import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, CatalogItem, CustomerSummary, RankedRecommendation } from '../api/types'
import { useAuth } from '../auth/AuthContext'

export function CatalogPage() {
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [error, setError] = useState('')
  const [customerId, setCustomerId] = useState('')
  const [sku, setSku] = useState('')
  const [form, setForm] = useState({ sku: '', name: '', category: '', price: '' })
  const items = useQuery({
    queryKey: ['catalog'],
    queryFn: async () => (await api.get<ApiResponse<CatalogItem[]>>('/api/v1/catalog')).data.data,
  })
  const customers = useQuery({
    queryKey: ['customers-catalog'],
    enabled: hasPermission('customers:read'),
    queryFn: async () => (await api.get<ApiResponse<{ items: CustomerSummary[] }>>('/api/v1/customers?size=50')).data.data.items,
  })
  const recommendations = useQuery({
    queryKey: ['catalog-recommendations', customerId],
    enabled: Boolean(customerId),
    queryFn: async () => (await api.get<ApiResponse<CatalogItem[]>>(`/api/v1/catalog/recommendations?customerId=${customerId}`)).data.data,
  })
  const similar = useQuery({
    queryKey: ['catalog-similar', sku],
    enabled: Boolean(sku),
    queryFn: async () => (await api.get<ApiResponse<CatalogItem[]>>(`/api/v1/catalog/similar?sku=${encodeURIComponent(sku)}`)).data.data,
  })
  const together = useQuery({
    queryKey: ['catalog-together', sku],
    enabled: Boolean(sku),
    queryFn: async () => (await api.get<ApiResponse<RankedRecommendation[]>>(`/api/v1/catalog/frequently-bought-together?sku=${encodeURIComponent(sku)}`)).data.data,
  })
  const ranked = useQuery({
    queryKey: ['catalog-ranked', customerId],
    enabled: Boolean(customerId),
    queryFn: async () => (await api.get<ApiResponse<RankedRecommendation[]>>(`/api/v1/catalog/recommendations/ranked?customerId=${customerId}`)).data.data,
  })
  const create = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<CatalogItem>>('/api/v1/catalog', {
      sku: form.sku,
      name: form.name,
      category: form.category || undefined,
      price: form.price ? Number(form.price) : undefined,
      available: true,
    })).data.data,
    onSuccess: () => {
      setForm({ sku: '', name: '', category: '', price: '' })
      queryClient.invalidateQueries({ queryKey: ['catalog'] })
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
        <h2 className="text-2xl font-semibold">Catalog</h2>
        <p className="mt-1 text-sm text-slate-600">Recommendations use stored catalog items and events whose properties include sku, itemId, or productId.</p>
      </div>
      {hasPermission('catalog:write') && (
        <form onSubmit={onCreate} className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5 md:grid-cols-2">
          <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="SKU" value={form.sku} onChange={(e) => setForm({ ...form, sku: e.target.value })} required />
          <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
          <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Category" value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} />
          <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Price" value={form.price} onChange={(e) => setForm({ ...form, price: e.target.value })} />
          <button className="rounded-md bg-teal-700 px-4 py-2 text-white md:col-span-2">Add item</button>
          {error && <p className="text-sm text-red-600 md:col-span-2">{error}</p>}
        </form>
      )}
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[560px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">SKU</th>
              <th className="px-4 py-3">Name</th>
              <th className="px-4 py-3">Category</th>
              <th className="px-4 py-3">Available</th>
            </tr>
          </thead>
          <tbody>
            {(items.data ?? []).map((item) => (
              <tr key={item.itemId} className="border-t border-slate-100">
                <td className="px-4 py-3">{item.sku}</td>
                <td className="px-4 py-3">{item.name}</td>
                <td className="px-4 py-3">{item.category ?? '—'}</td>
                <td className="px-4 py-3">{item.available ? 'Yes' : 'No'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {items.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No catalog items stored yet.</p>}
      </section>
      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <h3 className="font-semibold">Category recommendations</h3>
        <select className="mt-3 w-full rounded-md border border-slate-300 px-3 py-2" value={customerId} onChange={(e) => setCustomerId(e.target.value)}>
          <option value="">Select a customer</option>
          {(customers.data ?? []).map((customer) => (
            <option key={customer.customerId} value={customer.customerId}>
              {[customer.firstName, customer.lastName].filter(Boolean).join(' ') || customer.customerId}
            </option>
          ))}
        </select>
        {customerId && recommendations.data?.length === 0 && <p className="mt-3 text-sm text-slate-500">No recommendations yet. Store an event with a catalog sku for this customer first.</p>}
        <ul className="mt-3 space-y-2 text-sm">
          {(recommendations.data ?? []).map((item) => <li key={item.itemId}>{item.name} · {item.sku}</li>)}
        </ul>
        <h3 className="mt-6 font-semibold">Ranked recommendations</h3>
        <p className="mt-1 text-sm text-slate-500">Scores come from stored co-occurrence or popularity of catalog interactions. Nothing is invented when no matching events exist.</p>
        {customerId && ranked.data?.length === 0 && <p className="mt-3 text-sm text-slate-500">No ranked recommendations yet. Store catalog events first.</p>}
        <ul className="mt-3 space-y-2 text-sm">
          {(ranked.data ?? []).map((item) => <li key={item.itemId}>{item.name} · {item.sku} · score {item.score} · {item.strategy}</li>)}
        </ul>
        <h3 className="mt-6 font-semibold">Similar items and frequently bought together</h3>
        <input className="mt-3 w-full rounded-md border border-slate-300 px-3 py-2" placeholder="SKU" value={sku} onChange={(e) => setSku(e.target.value)} />
        <ul className="mt-3 space-y-2 text-sm">
          {(similar.data ?? []).map((item) => <li key={item.itemId}>Similar · {item.name} · {item.sku}</li>)}
          {(together.data ?? []).map((item) => <li key={item.itemId}>Together · {item.name} · {item.sku} · score {item.score}</li>)}
        </ul>
        {sku && similar.data?.length === 0 && together.data?.length === 0 && <p className="mt-3 text-sm text-slate-500">No similar or co-purchased items are stored for this SKU yet.</p>}
      </section>
    </div>
  )
}
