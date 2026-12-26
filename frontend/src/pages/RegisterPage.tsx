import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { apiErrorMessage } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { AuthCard, Field } from './LoginPage'

export function RegisterPage() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    password: '',
    organizationName: '',
  })
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setError('')
    try {
      await register(form)
      navigate('/')
    } catch (err) {
      setError(apiErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthCard title="Create organization" subtitle="The first user becomes the organization administrator">
      <form className="space-y-4" onSubmit={onSubmit}>
        <Field label="First name" value={form.firstName} onChange={(firstName) => setForm({ ...form, firstName })} />
        <Field label="Last name" value={form.lastName} onChange={(lastName) => setForm({ ...form, lastName })} />
        <Field label="Work email" type="email" value={form.email} onChange={(email) => setForm({ ...form, email })} />
        <Field label="Password" type="password" value={form.password} onChange={(password) => setForm({ ...form, password })} />
        <Field label="Organization name" value={form.organizationName} onChange={(organizationName) => setForm({ ...form, organizationName })} />
        {error && <p className="text-sm text-red-600">{error}</p>}
        <button disabled={submitting} className="w-full rounded-md bg-teal-700 px-4 py-2 text-white disabled:opacity-60">
          {submitting ? 'Creating…' : 'Create workspace'}
        </button>
      </form>
      <p className="mt-4 text-sm text-slate-600">
        Already registered? <Link className="text-teal-700" to="/login">Sign in</Link>
      </p>
    </AuthCard>
  )
}
