import { useState, type FormEvent, type ReactNode } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { apiErrorMessage } from '../api/client'
import { useAuth } from '../auth/AuthContext'

export function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [totpCode, setTotpCode] = useState('')
  const [needsTotp, setNeedsTotp] = useState(false)
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setError('')
    try {
      await login(email, password, totpCode)
      navigate('/')
    } catch (err) {
      const message = apiErrorMessage(err)
      if (message.includes('Authenticator code required')) {
        setNeedsTotp(true)
      }
      setError(message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthCard title="Sign in" subtitle="Open your organization workspace">
      <form className="space-y-4" onSubmit={onSubmit}>
        <Field label="Email" type="email" value={email} onChange={setEmail} />
        <Field label="Password" type="password" value={password} onChange={setPassword} />
        {needsTotp && <Field label="Authenticator code" value={totpCode} onChange={setTotpCode} />}
        {error && <p className="text-sm text-red-600">{error}</p>}
        <button disabled={submitting} className="w-full rounded-md bg-teal-700 px-4 py-2 text-white disabled:opacity-60">
          {submitting ? 'Signing in…' : 'Sign in'}
        </button>
      </form>
      <p className="mt-4 text-sm text-slate-600">
        Forgot your password? <Link className="text-teal-700" to="/forgot-password">Reset it</Link>
      </p>
      <p className="mt-2 text-sm text-slate-600">
        New organization? <Link className="text-teal-700" to="/register">Create a workspace</Link>
      </p>
      <p className="mt-2 text-sm text-slate-600">
        Have an invitation? <Link className="text-teal-700" to="/accept-invitation">Accept it</Link>
      </p>
    </AuthCard>
  )
}

export function AuthCard({ title, subtitle, children }: { title: string; subtitle: string; children: ReactNode }) {
  return (
    <div className="flex min-h-screen items-center justify-center bg-[#102033] px-4">
      <div className="w-full max-w-md rounded-2xl bg-white p-8 shadow-xl">
        <p className="text-xs uppercase tracking-[0.2em] text-teal-700">Engage</p>
        <h1 className="mt-2 text-2xl font-semibold">{title}</h1>
        <p className="mt-1 text-sm text-slate-500">{subtitle}</p>
        <div className="mt-6">{children}</div>
      </div>
    </div>
  )
}

export function Field({
  label,
  type = 'text',
  value,
  onChange,
}: {
  label: string
  type?: string
  value: string
  onChange: (value: string) => void
}) {
  return (
    <label className="block text-sm">
      <span className="mb-1 block font-medium text-slate-700">{label}</span>
      <input
        className="w-full rounded-md border border-slate-300 px-3 py-2"
        type={type}
        value={value}
        onChange={(event) => onChange(event.target.value)}
        required={type !== 'text' || label !== 'Organization ID'}
      />
    </label>
  )
}
