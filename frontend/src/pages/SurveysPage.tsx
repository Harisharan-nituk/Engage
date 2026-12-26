import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, CustomerSummary, Survey } from '../api/types'
import { useAuth } from '../auth/AuthContext'

export function SurveysPage() {
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [error, setError] = useState('')
  const [form, setForm] = useState({ name: '', question: '' })
  const [response, setResponse] = useState({ surveyId: '', customerId: '', score: '9', comment: '' })
  const surveys = useQuery({
    queryKey: ['surveys'],
    queryFn: async () => (await api.get<ApiResponse<Survey[]>>('/api/v1/surveys')).data.data,
  })
  const customers = useQuery({
    queryKey: ['customers-surveys'],
    enabled: hasPermission('customers:read'),
    queryFn: async () => (await api.get<ApiResponse<{ items: CustomerSummary[] }>>('/api/v1/customers?size=50')).data.data.items,
  })
  const create = useMutation({
    mutationFn: async () => api.post('/api/v1/surveys', form),
    onSuccess: () => {
      setForm({ name: '', question: '' })
      queryClient.invalidateQueries({ queryKey: ['surveys'] })
    },
    onError: (err) => setError(apiErrorMessage(err)),
  })
  const submit = useMutation({
    mutationFn: async () => api.post(`/api/v1/surveys/${response.surveyId}/responses`, {
      customerId: response.customerId,
      score: Number(response.score),
      comment: response.comment || undefined,
    }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['surveys'] }),
    onError: (err) => setError(apiErrorMessage(err)),
  })

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-semibold">Surveys</h2>
        <p className="mt-1 text-sm text-slate-600">Averages come from stored responses. Surveys with no responses show no average.</p>
      </div>
      {hasPermission('surveys:write') && (
        <form onSubmit={(event: FormEvent) => { event.preventDefault(); setError(''); create.mutate() }} className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5 md:grid-cols-2">
          <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Survey name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
          <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Question" value={form.question} onChange={(e) => setForm({ ...form, question: e.target.value })} required />
          <button className="rounded-md bg-teal-700 px-4 py-2 text-white md:col-span-2">Create survey</button>
        </form>
      )}
      {hasPermission('surveys:write') && (
        <form onSubmit={(event: FormEvent) => { event.preventDefault(); setError(''); submit.mutate() }} className="grid gap-3 rounded-xl border border-slate-200 bg-white p-5 md:grid-cols-2">
          <select className="rounded-md border border-slate-300 px-3 py-2" value={response.surveyId} onChange={(e) => setResponse({ ...response, surveyId: e.target.value })} required>
            <option value="">Select a survey</option>
            {(surveys.data ?? []).map((survey) => <option key={survey.surveyId} value={survey.surveyId}>{survey.name}</option>)}
          </select>
          <select className="rounded-md border border-slate-300 px-3 py-2" value={response.customerId} onChange={(e) => setResponse({ ...response, customerId: e.target.value })} required>
            <option value="">Select a customer</option>
            {(customers.data ?? []).map((customer) => <option key={customer.customerId} value={customer.customerId}>{customer.email ?? customer.customerId}</option>)}
          </select>
          <input className="rounded-md border border-slate-300 px-3 py-2" type="number" min={0} max={10} value={response.score} onChange={(e) => setResponse({ ...response, score: e.target.value })} />
          <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Comment" value={response.comment} onChange={(e) => setResponse({ ...response, comment: e.target.value })} />
          <button className="rounded-md bg-teal-700 px-4 py-2 text-white md:col-span-2">Store response</button>
        </form>
      )}
      {error && <p className="text-sm text-red-600">{error}</p>}
      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[640px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Survey</th>
              <th className="px-4 py-3">Responses</th>
              <th className="px-4 py-3">Average</th>
              <th className="px-4 py-3">NPS</th>
            </tr>
          </thead>
          <tbody>
            {(surveys.data ?? []).map((survey) => (
              <tr key={survey.surveyId} className="border-t border-slate-100">
                <td className="px-4 py-3">{survey.name}<p className="text-xs text-slate-500">{survey.question}</p></td>
                <td className="px-4 py-3">{survey.responses}</td>
                <td className="px-4 py-3">{survey.averageScore ?? '—'}</td>
                <td className="px-4 py-3">{survey.nps ?? '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {surveys.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No surveys are stored yet.</p>}
      </section>
    </div>
  )
}
