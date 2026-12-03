import { useState, type FormEvent } from 'react'
import { apiRequest, jsonBody } from '../api'
import type { AuthResponse } from '../types'

interface AuthPanelProps {
  onAuthenticated: (user: AuthResponse) => void
}

export function AuthPanel({ onAuthenticated }: AuthPanelProps) {
  const [mode, setMode] = useState<'login' | 'register'>('login')
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [role, setRole] = useState<'STUDENT' | 'STAFF'>('STUDENT')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      const request =
        mode === 'login'
          ? { email, password }
          : { name, email, password, role }
      const user = await apiRequest<AuthResponse>(
        `/api/auth/${mode === 'login' ? 'login' : 'register'}`,
        { method: 'POST', body: jsonBody(request) },
      )
      sessionStorage.setItem('smartcanteen-token', user.accessToken)
      sessionStorage.setItem('smartcanteen-user', JSON.stringify(user))
      onAuthenticated(user)
      setPassword('')
    } catch (requestError) {
      setError(
        requestError instanceof Error
          ? requestError.message
          : 'Unable to authenticate. Please try again.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-card">
        <div className="brand-mark">SC</div>
        <p className="eyebrow">Campus dining, made simple</p>
        <h1>{mode === 'login' ? 'Welcome back' : 'Create your account'}</h1>
        <p className="muted">
          Sign in to browse the canteen menu and manage your meal orders.
        </p>
        <div className="auth-switch" role="tablist" aria-label="Account action">
          <button
            aria-selected={mode === 'login'}
            className={mode === 'login' ? 'selected' : ''}
            onClick={() => {
              setMode('login')
              setError(null)
            }}
            role="tab"
            type="button"
          >
            Sign in
          </button>
          <button
            aria-selected={mode === 'register'}
            className={mode === 'register' ? 'selected' : ''}
            onClick={() => {
              setMode('register')
              setError(null)
            }}
            role="tab"
            type="button"
          >
            Create account
          </button>
        </div>
        <form className="form-stack" onSubmit={submit}>
          {mode === 'register' && (
            <>
              <label>
                Full name
                <input
                  autoComplete="name"
                  maxLength={120}
                  onChange={(event) => setName(event.target.value)}
                  required
                  value={name}
                />
              </label>
              <label>
                Account type
                <select
                  onChange={(event) => setRole(event.target.value as 'STUDENT' | 'STAFF')}
                  value={role}
                >
                  <option value="STUDENT">Student</option>
                  <option value="STAFF">College staff</option>
                </select>
              </label>
            </>
          )}
          <label>
            Email address
            <input
              autoComplete="email"
              onChange={(event) => setEmail(event.target.value)}
              required
              type="email"
              value={email}
            />
          </label>
          <label>
            Password
            <input
              autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
              minLength={8}
              onChange={(event) => setPassword(event.target.value)}
              required
              type="password"
              value={password}
            />
          </label>
          {error && <p className="notice error" role="alert">{error}</p>}
          <button className="button primary wide" disabled={submitting} type="submit">
            {submitting ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account'}
          </button>
        </form>
        <p className="auth-footnote">
          Administrator, kitchen, and pickup accounts are provisioned by the canteen.
        </p>
        <div className="auth-guide-links">
          <a href="#about">Explore project details</a>
          <a href="#learn">Learn to build it from scratch <span aria-hidden="true">→</span></a>
        </div>
      </section>
    </main>
  )
}
