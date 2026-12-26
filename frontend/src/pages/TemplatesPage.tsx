import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, MessageTemplate } from '../api/types'
import { useAuth } from '../auth/AuthContext'

const CHANNELS = ['EMAIL', 'SMS', 'PUSH', 'WHATSAPP', 'IN_APP', 'WEB_PUSH', 'CARDS', 'ON_SITE', 'RCS'] as const

export function TemplatesPage() {
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [error, setError] = useState('')
  const [form, setForm] = useState({ name: '', channel: 'EMAIL', subject: '', body: '' })
  const templates = useQuery({
    queryKey: ['templates'],
    queryFn: async () => (await api.get<ApiResponse<MessageTemplate[]>>('/api/v1/templates')).data.data,
  })
  const create = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<MessageTemplate>>('/api/v1/templates', {
      name: form.name,
      channel: form.channel,
      subject: form.subject || undefined,
      body: form.body,
    })).data.data,
    onSuccess: () => {
      setForm({ ...form, name: '', subject: '', body: '' })
      queryClient.invalidateQueries({ queryKey: ['templates'] })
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
        <h2 className="text-2xl font-semibold">Templates</h2>
        <p className="mt-1 text-sm text-slate-600">Templates store reusable message content. Tokens such as {'{{firstName}}'} are rendered from stored profiles on the personalization screen.</p>
      </div>
      {hasPermission('templates:write') && (
        <form onSubmit={onCreate} className="rounded-xl border border-slate-200 bg-white p-5">
          <div className="grid gap-3 md:grid-cols-2">
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Template name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
            <select className="rounded-md border border-slate-300 px-3 py-2" value={form.channel} onChange={(e) => setForm({ ...form, channel: e.target.value })}>
              {CHANNELS.map((channel) => <option key={channel} value={channel}>{channel.replaceAll('_', ' ')}</option>)}
            </select>
            <input className="rounded-md border border-slate-300 px-3 py-2 md:col-span-2" placeholder="Subject (optional)" value={form.subject} onChange={(e) => setForm({ ...form, subject: e.target.value })} />
            <textarea className="min-h-28 rounded-md border border-slate-300 px-3 py-2 md:col-span-2" placeholder="Body" value={form.body} onChange={(e) => setForm({ ...form, body: e.target.value })} required />
          </div>
          <button className="mt-4 rounded-md bg-teal-700 px-4 py-2 text-white">Save template</button>
          {error && <p className="mt-2 text-sm text-red-600">{error}</p>}
        </form>
      )}
      <section className="space-y-3">
        {(templates.data ?? []).map((template) => (
          <article key={template.templateId} className="rounded-xl border border-slate-200 bg-white p-5">
            <h3 className="font-semibold">{template.name}</h3>
            <p className="text-xs text-slate-500">{template.channel.replaceAll('_', ' ')}</p>
            {template.subject && <p className="mt-2 text-sm">{template.subject}</p>}
            <p className="mt-2 whitespace-pre-wrap text-sm text-slate-700">{template.body}</p>
          </article>
        ))}
        {templates.data?.length === 0 && <p className="text-sm text-slate-500">No templates stored yet.</p>}
      </section>
    </div>
  )
}
