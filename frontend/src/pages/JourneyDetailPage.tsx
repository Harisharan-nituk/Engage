import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, Journey, JourneyEnrollment } from '../api/types'
import { useAuth } from '../auth/AuthContext'

export function JourneyDetailPage() {
  const { journeyId = '' } = useParams()
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')

  const journey = useQuery({
    queryKey: ['journey', journeyId],
    queryFn: async () => (await api.get<ApiResponse<Journey>>(`/api/v1/journeys/${journeyId}`)).data.data,
  })
  const enrollments = useQuery({
    queryKey: ['journey-enrollments', journeyId],
    queryFn: async () => (await api.get<ApiResponse<JourneyEnrollment[]>>(`/api/v1/journeys/${journeyId}/enrollments`)).data.data,
  })

  const publish = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<Journey>>(`/api/v1/journeys/${journeyId}/publish`)).data,
    onSuccess: (response) => {
      setError('')
      setMessage(response.message)
      queryClient.invalidateQueries({ queryKey: ['journey', journeyId] })
      queryClient.invalidateQueries({ queryKey: ['journeys'] })
      queryClient.invalidateQueries({ queryKey: ['journey-overview'] })
    },
    onError: (err) => {
      setMessage('')
      setError(apiErrorMessage(err))
    },
  })

  const execute = useMutation({
    mutationFn: async () => (await api.post<ApiResponse<JourneyEnrollment[]>>(`/api/v1/journeys/${journeyId}/execute`)).data,
    onSuccess: (response) => {
      setError('')
      setMessage(response.message)
      queryClient.invalidateQueries({ queryKey: ['journey', journeyId] })
      queryClient.invalidateQueries({ queryKey: ['journey-enrollments', journeyId] })
      queryClient.invalidateQueries({ queryKey: ['journeys'] })
    },
    onError: (err) => {
      setMessage('')
      setError(apiErrorMessage(err))
    },
  })

  if (journey.isLoading) {
    return <p className="text-sm text-slate-500">Loading journey…</p>
  }
  if (journey.isError || !journey.data) {
    return <p className="text-sm text-red-600">{apiErrorMessage(journey.error) || 'Journey not found'}</p>
  }

  const current = journey.data

  return (
    <div className="space-y-6">
      <div>
        <Link to="/journeys" className="text-sm text-teal-800 hover:underline">Back to journeys</Link>
        <h2 className="mt-2 text-2xl font-semibold">{current.name}</h2>
        {hasPermission('journeys:write') && current.status === 'DRAFT' && (
          <Link to={`/journeys/${current.journeyId}/editor`} className="mt-2 inline-block text-sm text-teal-800 hover:underline">Edit in visual editor</Link>
        )}
        <p className="mt-1 text-sm text-slate-600">
          {current.status} · entry segment{' '}
          <Link className="text-teal-800 hover:underline" to={`/segments/${current.segmentId}`}>{current.segmentName}</Link>
        </p>
      </div>

      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <h3 className="font-semibold">Steps</h3>
        <ol className="mt-3 list-decimal space-y-2 pl-5 text-sm">
          {current.steps.map((step, index) => (
            <li key={`${step.type}-${index}`}>
              {step.type === 'WAIT' && `Wait ${step.waitHours} hours`}
              {step.type === 'CAMPAIGN' && (
                <>
                  Campaign{' '}
                  <Link className="text-teal-800 hover:underline" to={`/campaigns/${step.campaignId}`}>{step.campaignName ?? step.campaignId}</Link>
                </>
              )}
              {step.type === 'EVENT' && `Wait for event ${step.eventName}`}
              {step.type === 'CONDITION' && `Continue if stored event ${step.eventName} exists`}
            </li>
          ))}
        </ol>
        <p className="mt-4 text-sm text-slate-500">
          Publishing stores the definition. Execute enrolls customers currently in the entry segment and advances wait and event steps from stored time and events. Campaign steps send when the channel is ready.
        </p>
        {hasPermission('journeys:publish') && current.status === 'DRAFT' && (
          <button className="mt-4 rounded-md bg-teal-700 px-4 py-2 text-sm text-white" onClick={() => publish.mutate()}>
            Publish without executing
          </button>
        )}
        {hasPermission('journeys:publish') && current.status === 'PUBLISHED' && (
          <button className="mt-4 rounded-md bg-teal-700 px-4 py-2 text-sm text-white" onClick={() => execute.mutate()}>
            Execute from stored records
          </button>
        )}
        {(enrollments.data ?? []).length > 0 && (
          <ul className="mt-4 space-y-2 text-sm">
            {(enrollments.data ?? []).map((enrollment) => (
              <li key={enrollment.enrollmentId}>
                {enrollment.customerId} · {enrollment.status} · step {enrollment.currentStepIndex + 1} · {enrollment.deliveryAttempted ? 'delivery attempted' : 'delivery not attempted'}
              </li>
            ))}
          </ul>
        )}
        {message && <p className="mt-3 text-sm text-teal-700">{message}</p>}
        {error && <p className="mt-3 text-sm text-red-600">{error}</p>}
      </section>
    </div>
  )
}
