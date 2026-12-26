import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import { api, apiErrorMessage } from '../api/client'
import type { ApiResponse } from '../api/types'

type PreferenceState = {
  customerId: string
  channels: { channel: string; optedOut: boolean }[]
}

export function PreferencesPage() {
  const { token = '' } = useParams()
  const [data, setData] = useState<PreferenceState | null>(null)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')

  useEffect(() => {
    api.get<ApiResponse<PreferenceState>>(`/api/v1/preferences/${token}`)
      .then((response) => setData(response.data.data))
      .catch((err) => setError(apiErrorMessage(err)))
  }, [token])

  async function toggle(channel: string, optedOut: boolean) {
    setError('')
    try {
      const response = await api.put<ApiResponse<PreferenceState>>(`/api/v1/preferences/${token}`, {
        channel,
        status: optedOut ? 'OPTED_IN' : 'OPTED_OUT',
      })
      setData(response.data.data)
      setMessage('Preference saved')
    } catch (err) {
      setError(apiErrorMessage(err))
    }
  }

  if (error) return <div className="flex min-h-screen items-center justify-center text-sm text-red-600">{error}</div>
  if (!data) return <div className="flex min-h-screen items-center justify-center text-sm text-slate-500">Loading preferences…</div>

  return (
    <div className="flex min-h-screen items-center justify-center bg-[#102033] px-4">
      <div className="w-full max-w-lg rounded-2xl bg-white p-8 shadow-xl">
        <p className="text-xs uppercase tracking-[0.2em] text-teal-700">Engage</p>
        <h1 className="mt-2 text-2xl font-semibold">Message preferences</h1>
        <p className="mt-1 text-sm text-slate-500">Choices are stored as consent records for this customer.</p>
        <ul className="mt-6 space-y-3 text-sm">
          {data.channels.map((row) => (
            <li key={row.channel} className="flex items-center justify-between rounded-md border border-slate-200 px-3 py-2">
              <span>{row.channel.replaceAll('_', ' ')}</span>
              <button className="text-teal-800 hover:underline" onClick={() => toggle(row.channel, row.optedOut)}>
                {row.optedOut ? 'Opt in' : 'Opt out'}
              </button>
            </li>
          ))}
        </ul>
        {message && <p className="mt-4 text-sm text-teal-700">{message}</p>}
      </div>
    </div>
  )
}
