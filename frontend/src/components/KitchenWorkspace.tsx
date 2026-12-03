import { useEffect, useState } from 'react'
import { apiRequest, jsonBody } from '../api'
import type {
  CustomerOrder,
  DemandReport,
  MealSessionName,
  OrderStatus,
} from '../types'

const sessions: MealSessionName[] = ['BREAKFAST', 'LUNCH', 'DINNER']

function localDate(): string {
  const now = new Date()
  const offset = now.getTimezoneOffset() * 60_000
  return new Date(now.getTime() - offset).toISOString().slice(0, 10)
}

function money(value: number): string {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2,
  }).format(value)
}

export function KitchenWorkspace() {
  const [date, setDate] = useState(localDate)
  const [session, setSession] = useState<MealSessionName>('BREAKFAST')
  const [orders, setOrders] = useState<CustomerOrder[]>([])
  const [demand, setDemand] = useState<DemandReport | null>(null)
  const [demandMessage, setDemandMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [refreshKey, setRefreshKey] = useState(0)
  const preparingCount = orders.filter((order) => order.status === 'PREPARING').length
  const readyCount = orders.filter((order) => order.status === 'READY').length
  const mealCount = orders.reduce(
    (total, order) => total + order.items.reduce((quantity, item) => quantity + item.quantity, 0),
    0,
  )

  useEffect(() => {
    let active = true
    async function load() {
      const query = `date=${encodeURIComponent(date)}&session=${session}`
      const orderResult = apiRequest<CustomerOrder[]>(`/api/kitchen/orders?${query}`)
      const demandResult = apiRequest<DemandReport>(`/api/kitchen/demand?${query}`)
      const [orderResponse, demandResponse] = await Promise.allSettled([
        orderResult,
        demandResult,
      ])
      if (!active) return
      setDemand(null)
      setDemandMessage(null)
      if (orderResponse.status === 'fulfilled') {
        setOrders(orderResponse.value)
        setError(null)
      } else {
        setOrders([])
        setError(
          orderResponse.reason instanceof Error
            ? orderResponse.reason.message
            : 'Unable to load kitchen orders.',
        )
      }
      if (demandResponse.status === 'fulfilled') {
        setDemand(demandResponse.value)
      } else {
        setDemandMessage(
          demandResponse.reason instanceof Error
            ? demandResponse.reason.message
            : 'Final demand is not available yet.',
        )
      }
    }

    void load()
    return () => {
      active = false
    }
  }, [date, refreshKey, session])

  async function updateStatus(order: CustomerOrder, status: OrderStatus) {
    setBusy(true)
    setError(null)
    try {
      const updated = await apiRequest<CustomerOrder>(
        `/api/kitchen/orders/${order.id}/status`,
        { method: 'PATCH', body: jsonBody({ status }) },
      )
      setOrders((current) =>
        current.map((item) => (item.id === updated.id ? updated : item)),
      )
    } catch (requestError) {
      setError(
        requestError instanceof Error
          ? requestError.message
          : 'Unable to update the order status.',
      )
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="workspace kitchen-workspace">
      <div className="workspace-heading">
        <div>
          <p className="eyebrow">KITCHEN VIEW</p>
          <h1>Keep every order moving.</h1>
          <p className="muted">Confirmed orders are listed in the order they came in.</p>
        </div>
        <div className="kitchen-stats">
          <article><span>Active orders</span><strong>{orders.length}</strong><small>For this meal</small></article>
          <article><span>Being prepared</span><strong>{preparingCount}</strong><small>In the kitchen</small></article>
          <article><span>Ready for pickup</span><strong>{readyCount}</strong><small>Awaiting collection</small></article>
          <article><span>Meals to prepare</span><strong>{mealCount}</strong><small>Across active orders</small></article>
        </div>
      </div>
      {error && <div className="notice error" role="alert">{error}</div>}
      <div className="filters panel">
        <label>
          Service date
          <input onChange={(event) => setDate(event.target.value)} type="date" value={date} />
        </label>
        <label>
          Meal
          <select onChange={(event) => setSession(event.target.value as MealSessionName)} value={session}>
            {sessions.map((item) => <option key={item}>{item}</option>)}
          </select>
        </label>
        <button
          className="button secondary"
          onClick={() => {
            setError(null)
            setRefreshKey((current) => current + 1)
          }}
          type="button"
        >
          Refresh
        </button>
      </div>
      <section className="panel">
        <div className="panel-heading">
          <div><p className="eyebrow">LIVE QUEUE</p><h2>{session} orders</h2></div>
          <span className="count-badge">{orders.length} active</span>
        </div>
        {orders.length === 0 ? (
          <p className="empty-state">No confirmed orders are waiting for this meal.</p>
        ) : (
          <div className="kitchen-order-grid">
            {orders.map((order) => (
              <article className="kitchen-order-card" key={order.id}>
                <div className="order-card-heading">
                  <div><p className="eyebrow">ORDER #{order.id}</p><h3>{order.createdAt ? new Date(order.createdAt).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' }) : 'New order'}</h3></div>
                  <span className={`status-pill status-${order.status.toLowerCase()}`}>{order.status}</span>
                </div>
                <div className="kitchen-lines">
                  {order.items.map((item) => (
                    <div className="kitchen-line" key={item.menuItemId}>
                      <strong>{item.quantity}</strong>
                      <span>{item.name}</span>
                    </div>
                  ))}
                </div>
                <div className="order-card-footer">
                  <span>Total <strong>{money(order.totalAmount)}</strong></span>
                  <span className="muted">{order.menuDate}</span>
                </div>
                {order.status === 'CONFIRMED' && (
                  <button
                    className="button primary wide"
                    disabled={busy}
                    onClick={() => void updateStatus(order, 'PREPARING')}
                    type="button"
                  >
                    Start preparing
                  </button>
                )}
                {order.status === 'PREPARING' && (
                  <button
                    className="button primary wide"
                    disabled={busy}
                    onClick={() => void updateStatus(order, 'READY')}
                    type="button"
                  >
                    Mark ready for pickup
                  </button>
                )}
                {order.status === 'READY' && <p className="notice success">Ready for pickup</p>}
              </article>
            ))}
          </div>
        )}
      </section>
      <section className="panel demand-panel">
        <div className="panel-heading">
          <div><p className="eyebrow">FINAL PREPARATION TOTALS</p><h2>Confirmed demand</h2></div>
          {demand && <span className="count-badge">{demand.confirmedOrderCount} orders</span>}
        </div>
        {demand ? (
          demand.items.length === 0 ? (
            <p className="empty-state">No confirmed demand for this meal.</p>
          ) : (
            <div className="demand-list">
              {demand.items.map((item) => (
                <div className="demand-row" key={item.menuItemId}>
                  <span>{item.name}</span>
                  <strong>{item.quantity}</strong>
                  <span className="muted">{money(item.totalValue)}</span>
                </div>
              ))}
            </div>
          )
        ) : (
          <p className="muted">
            {demandMessage
              ? `${demandMessage} Final demand is released after the ordering cutoff and settlement grace period.`
              : 'Loading demand…'}
          </p>
        )}
      </section>
    </div>
  )
}
