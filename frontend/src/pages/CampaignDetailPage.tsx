import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse, Campaign, DeliveryLog, Organization } from '../api/types'
import { useAuth } from '../auth/AuthContext'

export function CampaignDetailPage() {
  const { campaignId = '' } = useParams()
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [testCustomerId, setTestCustomerId] = useState('')

  const campaign = useQuery({
    queryKey: ['campaign', campaignId],
    queryFn: async () => (await api.get<ApiResponse<Campaign>>(`/api/v1/campaigns/${campaignId}`)).data.data,
  })
  const organization = useQuery({
    queryKey: ['organization'],
    queryFn: async () => (await api.get<ApiResponse<Organization>>('/api/v1/organizations/current')).data.data,
  })
  const deliveries = useQuery({
    queryKey: ['deliveries', campaignId],
    queryFn: async () => (await api.get<ApiResponse<DeliveryLog[]>>('/api/v1/deliveries', { params: { sourceType: 'CAMPAIGN', sourceId: campaignId } })).data.data,
  })

  const action = useMutation({
    mutationFn: async (path: string) => (await api.post<ApiResponse<Campaign>>(`/api/v1/campaigns/${campaignId}/${path}`)).data,
    onSuccess: (response) => {
      setError('')
      setMessage(response.message)
      queryClient.invalidateQueries({ queryKey: ['campaign', campaignId] })
      queryClient.invalidateQueries({ queryKey: ['campaigns'] })
      queryClient.invalidateQueries({ queryKey: ['campaign-overview'] })
      queryClient.invalidateQueries({ queryKey: ['deliveries', campaignId] })
      queryClient.invalidateQueries({ queryKey: ['inbox'] })
    },
    onError: (err) => {
      setMessage('')
      setError(apiErrorMessage(err))
    },
  })

  if (campaign.isLoading) {
    return <p className="text-sm text-slate-500">Loading campaign…</p>
  }
  if (campaign.isError || !campaign.data) {
    return <p className="text-sm text-red-600">{apiErrorMessage(campaign.error) || 'Campaign not found'}</p>
  }

  const current = campaign.data
  const approvalRequired = organization.data?.campaignApprovalRequired ?? true

  return (
    <div className="space-y-6">
      <div>
        <Link to="/campaigns" className="text-sm text-teal-800 hover:underline">Back to campaigns</Link>
        <h2 className="mt-2 text-2xl font-semibold">{current.name}</h2>
        {hasPermission('campaigns:write') && current.status === 'DRAFT' && (
          <Link to={`/campaigns/${current.campaignId}/editor`} className="mt-2 inline-block text-sm text-teal-800 hover:underline">Edit in visual editor</Link>
        )}
        <p className="mt-1 text-sm text-slate-600">
          {current.status.replaceAll('_', ' ')} · {current.channel.replaceAll('_', ' ')} · {(current.kind ?? 'ONE_TIME').replaceAll('_', ' ')} · {current.audienceCount} treatment customers in {current.segmentName}
          {current.holdoutCount ? ` · ${current.holdoutCount} holdout` : ''}
          {current.conversionEventName ? ` · conversion ${current.conversionEventName}` : ''}
        </p>
      </div>

      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <h3 className="font-semibold">Message</h3>
        {current.subject && <p className="mt-2 text-sm"><span className="text-slate-500">Subject:</span> {current.subject}</p>}
        <p className="mt-3 whitespace-pre-wrap text-sm">{current.body}</p>
        <p className="mt-4 text-sm text-slate-500">
          {current.channelConfigured
            ? (current.deliveryConfigured
              ? 'This channel is ready to send. Publishing attempts delivery for the treatment audience and stores the provider result.'
              : 'Channel settings are stored for this campaign channel, but the channel is not ready to send.')
            : 'Channel settings are not stored for this campaign channel. Publishing records the audience without sending messages.'}
        </p>
      </section>

      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <h3 className="font-semibold">Audience</h3>
        <p className="mt-2 text-sm text-slate-600">
          Audience comes from the current membership of{' '}
          <Link className="text-teal-800 hover:underline" to={`/segments/${current.segmentId}`}>{current.segmentName}</Link>.
        </p>
        <p className="mt-2 text-sm text-slate-500">
          {approvalRequired
            ? 'This organization requires approval before a campaign can be published.'
            : 'This organization allows publish after a draft is submitted.'}
        </p>
        <div className="mt-4 flex flex-wrap gap-2">
          {hasPermission('campaigns:write') && current.status === 'DRAFT' && (
            <button className="rounded-md border border-slate-300 px-4 py-2 text-sm" onClick={() => action.mutate('submit')}>
              Submit
            </button>
          )}
          {hasPermission('campaigns:approve') && current.status === 'PENDING_APPROVAL' && (
            <button className="rounded-md border border-slate-300 px-4 py-2 text-sm" onClick={() => action.mutate('approve')}>
              Approve
            </button>
          )}
          {hasPermission('campaigns:publish') && (current.status === 'APPROVED' || (!approvalRequired && current.status === 'DRAFT')) && (
            <button className="rounded-md bg-teal-700 px-4 py-2 text-sm text-white" onClick={() => action.mutate('publish')}>
              Publish
            </button>
          )}
          {hasPermission('campaigns:publish') && current.status === 'PUBLISHED' && (
            <button className="rounded-md border border-slate-300 px-4 py-2 text-sm" onClick={() => action.mutate('stop')}>
              Stop
            </button>
          )}
          {hasPermission('campaigns:write') && (
            <button className="rounded-md border border-slate-300 px-4 py-2 text-sm" onClick={() => action.mutate('clone')}>
              Clone
            </button>
          )}
        </div>
        {hasPermission('campaigns:publish') && (
          <form
            className="mt-4 flex flex-wrap gap-2"
            onSubmit={async (event) => {
              event.preventDefault()
              setError('')
              try {
                const response = await api.post<ApiResponse<{ status: string; error?: string }>>(`/api/v1/campaigns/${campaignId}/test-send`, null, { params: { customerId: testCustomerId } })
                setMessage(`${response.data.message} · ${response.data.data.status}${response.data.data.error ? ` · ${response.data.data.error}` : ''}`)
                queryClient.invalidateQueries({ queryKey: ['deliveries', campaignId] })
              } catch (err) {
                setError(apiErrorMessage(err))
              }
            }}
          >
            <input className="rounded-md border border-slate-300 px-3 py-2 text-sm" placeholder="Customer ID for test send" value={testCustomerId} onChange={(e) => setTestCustomerId(e.target.value)} required />
            <button className="rounded-md border border-slate-300 px-4 py-2 text-sm">Test send</button>
          </form>
        )}
        {message && <p className="mt-3 text-sm text-teal-700">{message}</p>}
        {error && <p className="mt-3 text-sm text-red-600">{error}</p>}
      </section>

      <section className="overflow-x-auto rounded-xl border border-slate-200 bg-white">
        <h3 className="px-4 pt-4 font-semibold">Delivery log</h3>
        <table className="mt-2 w-full min-w-[640px] text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-4 py-3">Customer</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3">Destination</th>
              <th className="px-4 py-3">Result</th>
            </tr>
          </thead>
          <tbody>
            {(deliveries.data ?? []).map((item) => (
              <tr key={item.deliveryId} className="border-t border-slate-100">
                <td className="px-4 py-3">{item.customerId ?? '—'}</td>
                <td className="px-4 py-3">{item.status}</td>
                <td className="px-4 py-3">{item.destination ?? '—'}</td>
                <td className="px-4 py-3">{item.providerMessageId ?? item.error ?? '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {deliveries.data?.length === 0 && <p className="p-4 text-sm text-slate-500">No delivery attempts are stored for this campaign.</p>}
      </section>
    </div>
  )
}
