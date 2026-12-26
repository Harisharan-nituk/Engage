import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, Campaign, Journey, Segment } from '../api/types'
import { useAuth } from '../auth/AuthContext'

type StepForm = {
  type: 'WAIT' | 'CAMPAIGN' | 'EVENT' | 'CONDITION'
  waitHours: string
  campaignId: string
  eventName: string
}

const emptyStep = (): StepForm => ({ type: 'WAIT', waitHours: '24', campaignId: '', eventName: '' })

export function JourneysPage() {
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [error, setError] = useState('')
  const [name, setName] = useState('')
  const [segmentId, setSegmentId] = useState('')
  const [steps, setSteps] = useState<StepForm[]>([emptyStep()])

  const journeys = useQuery({
    queryKey: ['journeys'],
    queryFn: async () => (await api.get<ApiResponse<Journey[]>>('/api/v1/journeys')).data.data,
  })
  const segments = useQuery({
    queryKey: ['segments'],
    enabled: hasPermission('segments:read'),
    queryFn: async () => (await api.get<ApiResponse<Segment[]>>('/api/v1/segments')).data.data,
  })
  const campaigns = useQuery({
    queryKey: ['campaigns'],
    enabled: hasPermission('campaigns:read'),
    queryFn: async () => (await api.get<ApiResponse<Campaign[]>>('/api/v1/campaigns')).data.data,
  })

  const create = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<Journey>>('/api/v1/journeys', {
      name,
      segmentId,
      steps: steps.map((step) => ({
        type: step.type,
        waitHours: step.type === 'WAIT' ? Number(step.waitHours) : undefined,
        campaignId: step.type === 'CAMPAIGN' ? step.campaignId : undefined,
        eventName: step.type === 'EVENT' || step.type === 'CONDITION' ? step.eventName : undefined,
      })),
    })).data.data,
    onSuccess: () => {
      setName('')
      setSteps([emptyStep()])
      queryClient.invalidateQueries({ queryKey: ['journeys'] })
      queryClient.invalidateQueries({ queryKey: ['journey-overview'] })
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
        <h2 className="text-2xl font-semibold">Journeys</h2>
        <p className="mt-1 text-sm text-slate-600">
          Journeys store an entry segment and ordered steps. Publishing saves the definition. Execute enrolls current segment members from stored records.
        </p>
        {hasPermission('journeys:write') && (
          <Link to="/journeys/editor" className="mt-3 inline-block rounded-md bg-teal-700 px-4 py-2 text-sm text-white">Open visual editor</Link>
        )}
      </div>

      {hasPermission('journeys:write') && (
        <form onSubmit={onCreate} className="rounded-xl border border-slate-200 bg-white p-5">
          <h3 className="font-semibold">Create a draft journey</h3>
          <div className="mt-4 grid gap-3 md:grid-cols-2">
            <input className="rounded-md border border-slate-300 px-3 py-2" placeholder="Journey name" value={name} onChange={(e) => setName(e.target.value)} required />
            <select className="rounded-md border border-slate-300 px-3 py-2" value={segmentId} onChange={(e) => setSegmentId(e.target.value)} required>
              <option value="">Select an entry segment</option>
              {(segments.data ?? []).map((segment) => (
                <option key={segment.segmentId} value={segment.segmentId}>{segment.name} · {segment.memberCount} members</option>
              ))}
            </select>
          </div>
          <div className="mt-4 space-y-3">
            {steps.map((step, index) => (
              <div key={index} className="grid gap-3 rounded-md border border-slate-200 p-3 md:grid-cols-4">
                <select
                  className="rounded-md border border-slate-300 px-3 py-2"
                  value={step.type}
                  onChange={(e) => setSteps(steps.map((item, itemIndex) => itemIndex === index ? { ...item, type: e.target.value as StepForm['type'] } : item))}
                >
                  <option value="WAIT">Wait</option>
                  <option value="CAMPAIGN">Campaign</option>
                  <option value="EVENT">Event</option>
                  <option value="CONDITION">Condition</option>
                </select>
                {step.type === 'WAIT' && (
                  <input className="rounded-md border border-slate-300 px-3 py-2" type="number" min={1} value={step.waitHours} onChange={(e) => setSteps(steps.map((item, itemIndex) => itemIndex === index ? { ...item, waitHours: e.target.value } : item))} required />
                )}
                {step.type === 'CAMPAIGN' && (
                  <select className="rounded-md border border-slate-300 px-3 py-2 md:col-span-2" value={step.campaignId} onChange={(e) => setSteps(steps.map((item, itemIndex) => itemIndex === index ? { ...item, campaignId: e.target.value } : item))} required>
                    <option value="">Select a stored campaign</option>
                    {(campaigns.data ?? []).map((campaign) => (
                      <option key={campaign.campaignId} value={campaign.campaignId}>{campaign.name}</option>
                    ))}
                  </select>
                )}
                {(step.type === 'EVENT' || step.type === 'CONDITION') && (
                  <input className="rounded-md border border-slate-300 px-3 py-2 md:col-span-2" placeholder="Event name" value={step.eventName} onChange={(e) => setSteps(steps.map((item, itemIndex) => itemIndex === index ? { ...item, eventName: e.target.value } : item))} required />
                )}
                {steps.length > 1 && (
                  <button type="button" className="rounded-md border border-slate-300 px-3 py-2 text-sm" onClick={() => setSteps(steps.filter((_, itemIndex) => itemIndex !== index))}>
                    Remove step
                  </button>
                )}
              </div>
            ))}
          </div>
          <div className="mt-4 flex gap-2">
            <button type="button" className="rounded-md border border-slate-300 px-4 py-2 text-sm" onClick={() => setSteps([...steps, emptyStep()])}>Add step</button>
            <button className="rounded-md bg-teal-700 px-4 py-2 text-white" disabled={!segmentId}>Create draft</button>
          </div>
          {error && <p className="mt-2 text-sm text-red-600">{error}</p>}
        </form>
      )}

      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <table className="w-full min-w-[720px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Journey</th>
              <th className="px-4 py-3">Entry segment</th>
              <th className="px-4 py-3">Steps</th>
              <th className="px-4 py-3">Status</th>
            </tr>
          </thead>
          <tbody>
            {(journeys.data ?? []).map((journey) => (
              <tr key={journey.journeyId} className="border-t border-slate-100">
                <td className="px-4 py-3">
                  <Link className="font-medium text-teal-800 hover:underline" to={`/journeys/${journey.journeyId}`}>{journey.name}</Link>
                  <p className="text-xs text-slate-500">{journey.journeyId}</p>
                </td>
                <td className="px-4 py-3">{journey.segmentName}</td>
                <td className="px-4 py-3">{journey.steps.length}</td>
                <td className="px-4 py-3">{journey.status}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {journeys.isLoading && <p className="p-4 text-sm text-slate-500">Loading journeys…</p>}
        {journeys.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No journeys created yet.</p>}
      </section>
    </div>
  )
}
