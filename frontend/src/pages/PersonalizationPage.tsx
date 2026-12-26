import { useState, type FormEvent } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, CustomerSummary, MessageTemplate, PersonalizationPreview } from '../api/types'

export function PersonalizationPage() {
  const [customerId, setCustomerId] = useState('')
  const [templateId, setTemplateId] = useState('')
  const [subject, setSubject] = useState('Hello {{firstName}}')
  const [body, setBody] = useState('Hi {{firstName}} from {{city}}')
  const [error, setError] = useState('')
  const customers = useQuery({
    queryKey: ['customers-personalization'],
    queryFn: async () => (await api.get<ApiResponse<{ items: CustomerSummary[] }>>('/api/v1/customers?size=50')).data.data.items,
  })
  const templates = useQuery({
    queryKey: ['templates'],
    queryFn: async () => (await api.get<ApiResponse<MessageTemplate[]>>('/api/v1/templates')).data.data,
  })
  const preview = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<PersonalizationPreview>>('/api/v1/personalization/preview', {
      customerId,
      subject,
      body,
    })).data.data,
    onError: (err) => setError(apiErrorMessage(err)),
  })

  function onPreview(event: FormEvent) {
    event.preventDefault()
    setError('')
    preview.mutate()
  }

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Personalization</h2>
        <p className="mt-1 text-sm text-slate-600">Preview fills tokens from the selected stored profile. Missing tokens are listed and replaced with empty text.</p>
      </div>
      <form onSubmit={onPreview} className="rounded-xl border border-slate-200 bg-white p-5">
        <div className="grid gap-3 md:grid-cols-2">
          <select className="rounded-md border border-slate-300 px-3 py-2" value={customerId} onChange={(e) => setCustomerId(e.target.value)} required>
            <option value="">Select a customer</option>
            {(customers.data ?? []).map((customer) => (
              <option key={customer.customerId} value={customer.customerId}>
                {[customer.firstName, customer.lastName].filter(Boolean).join(' ') || customer.email || customer.customerId}
              </option>
            ))}
          </select>
          <select
            className="rounded-md border border-slate-300 px-3 py-2"
            value={templateId}
            onChange={(e) => {
              const next = e.target.value
              setTemplateId(next)
              const template = templates.data?.find((item) => item.templateId === next)
              if (template) {
                setSubject(template.subject ?? '')
                setBody(template.body)
              }
            }}
          >
            <option value="">Optional stored template</option>
            {(templates.data ?? []).map((template) => (
              <option key={template.templateId} value={template.templateId}>{template.name}</option>
            ))}
          </select>
          <input className="rounded-md border border-slate-300 px-3 py-2 md:col-span-2" value={subject} onChange={(e) => setSubject(e.target.value)} placeholder="Subject" />
          <textarea className="min-h-28 rounded-md border border-slate-300 px-3 py-2 md:col-span-2" value={body} onChange={(e) => setBody(e.target.value)} required />
        </div>
        <button className="mt-4 rounded-md bg-teal-700 px-4 py-2 text-white">Preview</button>
        {error && <p className="mt-2 text-sm text-red-600">{error}</p>}
      </form>
      {preview.data && (
        <section className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="font-semibold">Rendered content</h3>
          {preview.data.subject && <p className="mt-2 text-sm">{preview.data.subject}</p>}
          <p className="mt-2 whitespace-pre-wrap text-sm">{preview.data.body}</p>
          {preview.data.missingTokens.length > 0 && (
            <p className="mt-3 text-sm text-amber-700">Missing tokens: {preview.data.missingTokens.join(', ')}</p>
          )}
        </section>
      )}
    </div>
  )
}
