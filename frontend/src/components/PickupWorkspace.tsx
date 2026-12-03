import { useState, type FormEvent } from 'react'
import { apiRequest, jsonBody } from '../api'
import type { PickupResult } from '../types'

export function PickupWorkspace() {
  const [mode, setMode] = useState<'token' | 'order'>('token')
  const [token, setToken] = useState('')
  const [orderId, setOrderId] = useState('')
  const [result, setResult] = useState<PickupResult | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function verify(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)
    setResult(null)
    setBusy(true)
    try {
      const request =
        mode === 'token'
          ? { token: token.trim() }
          : { orderId: Number(orderId) }
      const verification = await apiRequest<PickupResult>('/api/pickup/verify', {
        method: 'POST',
        body: jsonBody(request),
      })
      setResult(verification)
      setToken('')
      setOrderId('')
    } catch (requestError) {
      setError(
        requestError instanceof Error
          ? requestError.message
          : 'Unable to verify this pickup.',
      )
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="workspace pickup-workspace">
      <div className="workspace-heading">
        <div>
          <p className="eyebrow">PICKUP DESK</p>
          <h1>Hand over with confidence.</h1>
          <p className="muted">Scan a customer QR token or enter the order ID manually.</p>
        </div>
      </div>
      <section className="panel pickup-panel">
        <div className="brand-mark">✓</div>
        <p className="eyebrow">VERIFY COLLECTION</p>
        <h2>One order, one handoff.</h2>
        <div className="section-switch">
          <button
            className={mode === 'token' ? 'selected' : ''}
            onClick={() => {
              setMode('token')
              setError(null)
              setResult(null)
            }}
            type="button"
          >
            QR token
          </button>
          <button
            className={mode === 'order' ? 'selected' : ''}
            onClick={() => {
              setMode('order')
              setError(null)
              setResult(null)
            }}
            type="button"
          >
            Order ID
          </button>
        </div>
        <form className="form-stack" onSubmit={(event) => void verify(event)}>
          {mode === 'token' ? (
            <label>
              Scan or enter pickup token
              <input
                autoComplete="off"
                autoFocus
                onChange={(event) => setToken(event.target.value)}
                placeholder="Paste scanned QR text"
                required
                value={token}
              />
            </label>
          ) : (
            <label>
              Order number
              <input
                min={1}
                onChange={(event) => setOrderId(event.target.value)}
                required
                type="number"
                value={orderId}
              />
            </label>
          )}
          {error && <div className="notice error" role="alert">{error}</div>}
          <button className="button primary wide" disabled={busy} type="submit">
            {busy ? 'Verifying…' : 'Verify and mark collected'}
          </button>
        </form>
        {result && (
          <div className="pickup-success" role="status">
            <span className="success-check">✓</span>
            <p className="eyebrow">COLLECTION VERIFIED</p>
            <h2>Order #{result.orderId} collected</h2>
            <p><strong>{result.customerName}</strong></p>
            <p className="muted">
              Verified by {result.verifiedBy} · {new Date(result.collectedAt).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' })}
            </p>
          </div>
        )}
      </section>
    </div>
  )
}
