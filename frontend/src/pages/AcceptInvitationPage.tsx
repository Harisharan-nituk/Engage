import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { apiErrorMessage } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { AuthCard, Field } from './LoginPage'

export function AcceptInvitationPage() {
  const { acceptInvitation } = useAuth()
  const navigate = useNavigate()
  const [token, setToken] = useState('')
  const [firstName, setFirstName] = useState('')
  const [lastName, setLastName] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setError('')
    try {
      await acceptInvitation({ token, firstName, lastName, password })
      navigate('/')
    } catch (err) {
      setError(apiErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthCard title="Accept invitation" subtitle="Email delivery is not configured yet, so paste the invitation token from your administrator">
      <form className="space-y-4" onSubmit={onSubmit}>
        <Field label="Invitation token" value={token} onChange={setToken} />
        <Field label="First name" value={firstName} onChange={setFirstName} />
        <Field label="Last name" value={lastName} onChange={setLastName} />
        <Field label="Password" type="password" value={password} onChange={setPassword} />
        {error && <p className="text-sm text-red-600">{error}</p>}
        <button disabled={submitting} className="w-full rounded-md bg-teal-700 px-4 py-2 text-white disabled:opacity-60">
          {submitting ? 'Joining…' : 'Join organization'}
        </button>
      </form>
      <p className="mt-4 text-sm text-slate-600">
        <Link className="text-teal-700" to="/login">Back to sign in</Link>
      </p>
    </AuthCard>
  )
}
