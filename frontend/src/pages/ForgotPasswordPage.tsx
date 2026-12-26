import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { api, apiErrorMessage } from '../api/client'
import { AuthCard, Field } from './LoginPage'

export function ForgotPasswordPage() {
  const [email, setEmail] = useState('')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setError('')
    setMessage('')
    try {
      const response = await api.post('/api/v1/auth/password-reset', { email })
      setMessage(response.data.message)
    } catch (err) {
      setError(apiErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthCard title="Reset password" subtitle="A reset email is sent only when the organization email channel is ready">
      <form className="space-y-4" onSubmit={onSubmit}>
        <Field label="Email" type="email" value={email} onChange={setEmail} />
        {error && <p className="text-sm text-red-600">{error}</p>}
        {message && <p className="text-sm text-teal-700">{message}</p>}
        <button disabled={submitting} className="w-full rounded-md bg-teal-700 px-4 py-2 text-white disabled:opacity-60">
          {submitting ? 'Requesting…' : 'Request reset'}
        </button>
      </form>
      <p className="mt-4 text-sm text-slate-600">
        Remembered it? <Link className="text-teal-700" to="/login">Sign in</Link>
      </p>
    </AuthCard>
  )
}
