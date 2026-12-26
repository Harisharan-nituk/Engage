import { useState, type FormEvent } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { api, apiErrorMessage } from '../api/client'
import { AuthCard, Field } from './LoginPage'

export function ResetPasswordPage() {
  const [params] = useSearchParams()
  const [token, setToken] = useState(params.get('token') ?? '')
  const [password, setPassword] = useState('')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setError('')
    setMessage('')
    try {
      const response = await api.post('/api/v1/auth/password-reset/confirm', { token, password })
      setMessage(response.data.message)
    } catch (err) {
      setError(apiErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthCard title="Choose a new password" subtitle="The reset token comes from the password email">
      <form className="space-y-4" onSubmit={onSubmit}>
        <Field label="Reset token" value={token} onChange={setToken} />
        <Field label="New password" type="password" value={password} onChange={setPassword} />
        {error && <p className="text-sm text-red-600">{error}</p>}
        {message && <p className="text-sm text-teal-700">{message}</p>}
        <button disabled={submitting} className="w-full rounded-md bg-teal-700 px-4 py-2 text-white disabled:opacity-60">
          {submitting ? 'Saving…' : 'Update password'}
        </button>
      </form>
      <p className="mt-4 text-sm text-slate-600">
        <Link className="text-teal-700" to="/login">Back to sign in</Link>
      </p>
    </AuthCard>
  )
}
