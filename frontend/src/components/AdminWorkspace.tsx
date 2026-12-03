import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { apiRequest, jsonBody } from '../api'
import type {
  AdminOrder,
  DailyMenu,
  DashboardData,
  DemandReport,
  FoodItem,
  MealSession,
  MealSessionName,
  OperationalAccount,
  OrderStatus,
} from '../types'

export type AdminView =
  | 'dashboard'
  | 'orders'
  | 'menus'
  | 'catalog'
  | 'demand'
  | 'users'
  | 'settings'

const sessionNames: MealSessionName[] = ['BREAKFAST', 'LUNCH', 'DINNER']
const orderStatuses: OrderStatus[] = [
  'PENDING_PAYMENT',
  'CONFIRMED',
  'PREPARING',
  'READY',
  'COLLECTED',
  'CANCELLED',
  'PAYMENT_FAILED',
]
const adminSections: { id: AdminView; label: string }[] = [
  { id: 'dashboard', label: 'Overview' },
  { id: 'menus', label: 'Menu management' },
  { id: 'orders', label: 'All orders' },
  { id: 'demand', label: 'Demand reports' },
  { id: 'users', label: 'Users' },
  { id: 'settings', label: 'Settings' },
  { id: 'catalog', label: 'Food catalog' },
]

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

function timeInput(value: string | null): string {
  return value?.slice(0, 5) ?? ''
}

function errorText(error: unknown, fallback: string): string {
  return error instanceof Error ? error.message : fallback
}

export function AdminWorkspace({ view }: { view: AdminView }) {
  const [date, setDate] = useState(localDate)
  const [dashboard, setDashboard] = useState<DashboardData | null>(null)
  const [orders, setOrders] = useState<AdminOrder[]>([])
  const [orderSession, setOrderSession] = useState<MealSessionName | ''>('')
  const [orderStatus, setOrderStatus] = useState<OrderStatus | ''>('')
  const [orderSearch, setOrderSearch] = useState('')
  const [demandSession, setDemandSession] = useState<MealSessionName>('BREAKFAST')
  const [demand, setDemand] = useState<DemandReport | null>(null)
  const [accounts, setAccounts] = useState<OperationalAccount[]>([])
  const [menus, setMenus] = useState<DailyMenu[]>([])
  const [foodItems, setFoodItems] = useState<FoodItem[]>([])
  const [mealSessions, setMealSessions] = useState<MealSession[]>([])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [menuSession, setMenuSession] = useState<MealSessionName>('BREAKFAST')
  const [serviceStartTime, setServiceStartTime] = useState('')
  const [catalogName, setCatalogName] = useState('')
  const [catalogDescription, setCatalogDescription] = useState('')
  const [catalogCategory, setCatalogCategory] = useState('Uncategorized')
  const [staffName, setStaffName] = useState('')
  const [staffEmail, setStaffEmail] = useState('')
  const [staffPassword, setStaffPassword] = useState('')
  const [staffRole, setStaffRole] = useState<'KITCHEN_STAFF' | 'PICKUP_STAFF'>('KITCHEN_STAFF')
  const [createdAccount, setCreatedAccount] = useState<OperationalAccount | null>(null)
  const [dashboardLoading, setDashboardLoading] = useState(true)

  const loadDashboard = useCallback(async () => {
    setDashboardLoading(true)
    try {
      setDashboard(
        await apiRequest<DashboardData>(`/api/admin/dashboard?date=${encodeURIComponent(date)}`),
      )
      setError(null)
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to load the dashboard.'))
    } finally {
      setDashboardLoading(false)
    }
  }, [date])

  const loadOrders = useCallback(async () => {
    try {
      const params = new URLSearchParams({ date })
      if (orderSession) params.set('session', orderSession)
      if (orderStatus) params.set('status', orderStatus)
      setOrders(await apiRequest<AdminOrder[]>(`/api/admin/orders?${params}`))
      setError(null)
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to load orders.'))
    }
  }, [date, orderSession, orderStatus])

  const loadMenus = useCallback(async () => {
    try {
      setMenus(
        await apiRequest<DailyMenu[]>(
          `/api/admin/menus?date=${encodeURIComponent(date)}`,
        ),
      )
      setError(null)
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to load daily menus.'))
    }
  }, [date])

  const loadFoodItems = useCallback(async () => {
    try {
      setFoodItems(await apiRequest<FoodItem[]>('/api/admin/food-items'))
      setError(null)
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to load the food catalog.'))
    }
  }, [])

  const loadMealSessions = useCallback(async () => {
    try {
      setMealSessions(await apiRequest<MealSession[]>('/api/meal-sessions'))
      setError(null)
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to load meal sessions.'))
    }
  }, [])

  useEffect(() => {
    let active = true
    async function load() {
      try {
        if (view === 'dashboard') {
          setDashboardLoading(true)
          const loadedDashboard = await apiRequest<DashboardData>(
            `/api/admin/dashboard?date=${encodeURIComponent(date)}`,
          )
          if (active) {
            setDashboard(loadedDashboard)
            setDashboardLoading(false)
          }
        } else if (view === 'orders') {
          const params = new URLSearchParams({ date })
          if (orderSession) params.set('session', orderSession)
          if (orderStatus) params.set('status', orderStatus)
          const loadedOrders = await apiRequest<AdminOrder[]>(`/api/admin/orders?${params}`)
          if (active) setOrders(loadedOrders)
        } else if (view === 'demand') {
          setDemand(null)
          const loadedDemand = await apiRequest<DemandReport>(
            `/api/kitchen/demand?date=${encodeURIComponent(date)}&session=${demandSession}`,
          )
          if (active) setDemand(loadedDemand)
        } else if (view === 'users') {
          const loadedAccounts = await apiRequest<OperationalAccount[]>('/api/admin/accounts')
          if (active) setAccounts(loadedAccounts)
        } else if (view === 'menus') {
          const [loadedMenus, loadedFoodItems] = await Promise.all([
            apiRequest<DailyMenu[]>(
              `/api/admin/menus?date=${encodeURIComponent(date)}`,
            ),
            apiRequest<FoodItem[]>('/api/admin/food-items'),
          ])
          if (active) {
            setMenus(loadedMenus)
            setFoodItems(loadedFoodItems)
          }
        } else if (view === 'catalog') {
          const loadedFoodItems = await apiRequest<FoodItem[]>('/api/admin/food-items')
          if (active) setFoodItems(loadedFoodItems)
        } else {
          const loadedSessions = await apiRequest<MealSession[]>('/api/meal-sessions')
          if (active) setMealSessions(loadedSessions)
        }
        if (active) setError(null)
      } catch (requestError) {
        if (active) {
          setError(errorText(requestError, `Unable to load ${view}.`))
          if (view === 'dashboard') setDashboardLoading(false)
        }
      }
    }

    void load()
    return () => {
      active = false
    }
  }, [date, demandSession, orderSession, orderStatus, view])

  async function confirmOfflinePayment(orderId: number) {
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      await apiRequest(
        `/api/admin/orders/${orderId}/confirm-offline-payment`,
        { method: 'POST' },
      )
      setOrders((current) =>
        current.map((order) =>
          order.id === orderId ? { ...order, status: 'CONFIRMED' } : order,
        ),
      )
      setNotice(`Offline payment for order #${orderId} was recorded and the order is confirmed.`)
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to confirm this payment.'))
    } finally {
      setBusy(false)
    }
  }

  async function createMenu(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      await apiRequest<DailyMenu>('/api/admin/menus', {
        method: 'POST',
        body: jsonBody({
          menuDate: date,
          session: menuSession,
          serviceStartTime: serviceStartTime ? `${serviceStartTime}:00` : null,
        }),
      })
      setServiceStartTime('')
      setNotice(`${menuSession} menu draft created for ${date}.`)
      await loadMenus()
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to create the menu.'))
    } finally {
      setBusy(false)
    }
  }

  async function addMenuItem(menuId: number, event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const formData = new FormData(event.currentTarget)
    const foodItemId = Number(formData.get('foodItemId'))
    const price = Number(formData.get('price'))
    if (!foodItemId || !Number.isFinite(price) || price <= 0) {
      setError('Choose a food item and enter a price greater than zero.')
      return
    }
    setBusy(true)
    setError(null)
    try {
      await apiRequest(`/api/admin/menus/${menuId}/items`, {
        method: 'POST',
        body: jsonBody({ foodItemId, price }),
      })
      setNotice('Item added to the draft menu.')
      await loadMenus()
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to add this menu item.'))
    } finally {
      setBusy(false)
    }
  }

  async function publishMenu(menuId: number) {
    setBusy(true)
    setError(null)
    try {
      await apiRequest(`/api/admin/menus/${menuId}/publish`, { method: 'POST' })
      setNotice('Menu published and available to customers.')
      await loadMenus()
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to publish this menu.'))
    } finally {
      setBusy(false)
    }
  }

  async function removeMenuItem(menu: DailyMenu, menuItemId: number) {
    setBusy(true)
    setError(null)
    try {
      await apiRequest(`/api/admin/menus/${menu.id}/items/${menuItemId}`, {
        method: 'DELETE',
      })
      setNotice('Item removed from the draft menu.')
      await loadMenus()
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to remove this menu item.'))
    } finally {
      setBusy(false)
    }
  }

  async function changeAvailability(menuItemId: number, available: boolean) {
    setBusy(true)
    setError(null)
    try {
      await apiRequest(`/api/admin/menu-items/${menuItemId}`, {
        method: 'PATCH',
        body: jsonBody({ available }),
      })
      setNotice(available ? 'Item is available again.' : 'Item marked unavailable.')
      await loadMenus()
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to update item availability.'))
    } finally {
      setBusy(false)
    }
  }

  async function changePrice(menuItemId: number, event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const formData = new FormData(event.currentTarget)
    const price = Number(formData.get('price'))
    if (!Number.isFinite(price) || price <= 0) {
      setError('Enter a price greater than zero.')
      return
    }
    setBusy(true)
    setError(null)
    try {
      await apiRequest(`/api/admin/menu-items/${menuItemId}/price`, {
        method: 'PATCH',
        body: jsonBody({ price }),
      })
      setNotice('Menu price updated.')
      await loadMenus()
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to update this price.'))
    } finally {
      setBusy(false)
    }
  }

  async function createFoodItem(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      await apiRequest('/api/admin/food-items', {
        method: 'POST',
        body: jsonBody({
          name: catalogName,
          description: catalogDescription || null,
          category: catalogCategory,
        }),
      })
      setCatalogName('')
      setCatalogDescription('')
      setCatalogCategory('Uncategorized')
      setNotice('Food item added to the catalog.')
      await loadFoodItems()
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to create this food item.'))
    } finally {
      setBusy(false)
    }
  }

  async function toggleFoodItem(food: FoodItem) {
    setBusy(true)
    setError(null)
    try {
      await apiRequest(`/api/admin/food-items/${food.id}`, {
        method: 'PUT',
        body: jsonBody({
          name: food.name,
          description: food.description,
          category: food.category,
          active: !food.active,
        }),
      })
      setNotice(food.active ? 'Food item deactivated.' : 'Food item reactivated.')
      await loadFoodItems()
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to update this food item.'))
    } finally {
      setBusy(false)
    }
  }

  async function updateFoodCategory(food: FoodItem, event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const formData = new FormData(event.currentTarget)
    const category = String(formData.get('category') ?? '').trim()
    if (!category) {
      setError('Enter a category name.')
      return
    }
    setBusy(true)
    setError(null)
    try {
      await apiRequest(`/api/admin/food-items/${food.id}`, {
        method: 'PUT',
        body: jsonBody({
          name: food.name,
          description: food.description,
          category,
          active: food.active,
        }),
      })
      setNotice(`Category updated for ${food.name}.`)
      await loadFoodItems()
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to update this category.'))
    } finally {
      setBusy(false)
    }
  }

  async function createOperationalAccount(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      const account = await apiRequest<OperationalAccount>('/api/admin/accounts', {
        method: 'POST',
        body: jsonBody({
          name: staffName,
          email: staffEmail,
          password: staffPassword,
          role: staffRole,
        }),
      })
      setCreatedAccount(account)
      setStaffName('')
      setStaffEmail('')
      setStaffPassword('')
      setNotice(`${account.role.replaceAll('_', ' ')} account created.`)
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to create this account.'))
    } finally {
      setBusy(false)
    }
  }

  async function updateSessionTimes(
    sessionId: number,
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault()
    const formData = new FormData(event.currentTarget)
    const start = String(formData.get('defaultStartTime') ?? '')
    const end = String(formData.get('defaultEndTime') ?? '')
    if (!start || !end) {
      setError('Set both the start and end time.')
      return
    }
    setBusy(true)
    setError(null)
    try {
      await apiRequest(`/api/admin/meal-sessions/${sessionId}/timing`, {
        method: 'PUT',
        body: jsonBody({
          defaultStartTime: `${start}:00`,
          defaultEndTime: `${end}:00`,
        }),
      })
      setNotice('Meal session timing updated.')
      await loadMealSessions()
    } catch (requestError) {
      setError(errorText(requestError, 'Unable to update meal timings.'))
    } finally {
      setBusy(false)
    }
  }

  function renderDashboard() {
    const collectionRate = dashboard && dashboard.totalOrders > 0
      ? Math.round((dashboard.collectedOrders / dashboard.totalOrders) * 100)
      : 0
    return (
      <>
        <div className="admin-filter-row">
          <label>
            Report date
            <input onChange={(event) => setDate(event.target.value)} type="date" value={date} />
          </label>
          <span className="muted">Daily performance across all meal sessions</span>
        </div>
        {dashboard ? (
          <>
            <div className="metric-grid">
              <article className="metric-card"><span>Total orders</span><strong>{dashboard.totalOrders}</strong><small>Today's orders</small></article>
              <article className="metric-card metric-revenue"><span>Revenue collected</span><strong>{money(dashboard.confirmedRevenue)}</strong><small>Confirmed payments</small></article>
              <article className="metric-card"><span>Meals served</span><strong>{dashboard.mealsServed}</strong><small>Picked up today</small></article>
              <article className="metric-card"><span>Collection rate</span><strong>{collectionRate}%</strong><small>{dashboard.collectedOrders} orders collected</small></article>
            </div>
            <div className="panel-heading subsection-heading">
              <div><p className="eyebrow">SERVICE OVERVIEW</p><h2>Orders by meal</h2></div>
            </div>
            <div className="session-summary-grid">
              {dashboard.sessions.map((summary) => (
                <article className="summary-card" key={summary.session}>
                  <div className="summary-card-top">
                    <p className="eyebrow">{summary.session}</p>
                    <span className="summary-dot" aria-hidden="true">●</span>
                  </div>
                  <strong>{summary.totalOrders} <small>orders</small></strong>
                  <span>{summary.confirmedOrders} confirmed · {summary.collectedOrders} collected</span>
                </article>
              ))}
            </div>
          </>
        ) : dashboardLoading ? (
          <p className="muted">Loading dashboard summary…</p>
        ) : (
          <div className="empty-state">
            <h2>Dashboard summary unavailable</h2>
            <p className="muted">Check the backend connection and refresh to load live canteen metrics.</p>
          </div>
        )}
      </>
    )
  }

  function renderOrders() {
    const normalizedQuery = orderSearch.trim().toLowerCase()
    const filteredOrders = orders.filter((order) =>
      !normalizedQuery
      || order.customerName.toLowerCase().includes(normalizedQuery)
      || order.customerEmail.toLowerCase().includes(normalizedQuery)
      || String(order.id).includes(normalizedQuery),
    )
    return (
      <>
        <div className="admin-filter-row admin-orders-filter">
          <label>
            Order date
            <input onChange={(event) => setDate(event.target.value)} type="date" value={date} />
          </label>
          <label>
            Meal session
            <select onChange={(event) => setOrderSession(event.target.value as MealSessionName | '')} value={orderSession}>
              <option value="">All sessions</option>
              {sessionNames.map((session) => <option key={session} value={session}>{session}</option>)}
            </select>
          </label>
          <label>
            Status
            <select onChange={(event) => setOrderStatus(event.target.value as OrderStatus | '')} value={orderStatus}>
              <option value="">All statuses</option>
              {orderStatuses.map((status) => <option key={status} value={status}>{status.replaceAll('_', ' ')}</option>)}
            </select>
          </label>
          <label className="admin-search">
            Search
            <input onChange={(event) => setOrderSearch(event.target.value)} placeholder="Order, customer, email" value={orderSearch} />
          </label>
        </div>
        <p className="admin-result-count">{filteredOrders.length} orders</p>
        {filteredOrders.length === 0 ? (
          <p className="empty-state">No orders match these filters.</p>
        ) : (
          <div className="admin-table-wrap">
            <table className="admin-table">
              <thead>
                <tr><th>Order</th><th>Customer</th><th>Meal</th><th>Items</th><th>Total</th><th>Status</th><th>Action</th></tr>
              </thead>
              <tbody>
                {filteredOrders.map((order) => (
                  <tr key={order.id}>
                    <td><strong>#{order.id}</strong><small>{order.menuDate}</small></td>
                    <td><strong>{order.customerName}</strong><small>{order.customerEmail}</small></td>
                    <td>{order.session}</td>
                    <td>{order.items.reduce((quantity, item) => quantity + item.quantity, 0)} items</td>
                    <td>{money(order.totalAmount)}</td>
                    <td><span className={`status-pill status-${order.status.toLowerCase()}`}>{order.status.replaceAll('_', ' ')}</span></td>
                    <td>
                      {order.status === 'PENDING_PAYMENT' ? (
                        <button className="button small primary" disabled={busy} onClick={() => void confirmOfflinePayment(order.id)} type="button">
                          Record payment
                        </button>
                      ) : <span className="muted">—</span>}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </>
    )
  }

  function renderDemand() {
    const maxQuantity = Math.max(1, ...(demand?.items.map((item) => item.quantity) ?? []))
    return (
      <>
        <div className="admin-filter-row">
          <label>
            Service date
            <input onChange={(event) => setDate(event.target.value)} type="date" value={date} />
          </label>
          <label>
            Meal session
            <select onChange={(event) => setDemandSession(event.target.value as MealSessionName)} value={demandSession}>
              {sessionNames.map((session) => <option key={session} value={session}>{session}</option>)}
            </select>
          </label>
          <span className="muted">Finalized totals appear after the ordering cutoff and settlement window.</span>
        </div>
        {demand ? (
          <>
            <div className="demand-summary">
              <strong>{demand.confirmedOrderCount}</strong>
              <span>confirmed orders</span>
              <span className="demand-generated">Updated {new Date(demand.generatedAt).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' })}</span>
            </div>
            {demand.items.length ? (
              <div className="admin-demand-list">
                {demand.items.map((item) => (
                  <div className="admin-demand-row" key={item.menuItemId}>
                    <span>{item.name}</span>
                    <div className="demand-track"><span style={{ width: `${(item.quantity / maxQuantity) * 100}%` }} /></div>
                    <strong>{item.quantity}</strong>
                    <span className="muted">{money(item.totalValue)}</span>
                  </div>
                ))}
              </div>
            ) : <p className="empty-state">No confirmed demand for this meal.</p>}
          </>
        ) : (
          <div className="empty-state">
            <h2>Demand report is not ready</h2>
            <p className="muted">Choose a published meal session. Final demand becomes available after its settlement window.</p>
          </div>
        )}
      </>
    )
  }

  function renderUsers() {
    return (
      <>
        <div className="admin-filter-row">
          <p className="muted">Registered student, staff, and administrator accounts</p>
          <button className="button secondary" onClick={() => {
            void apiRequest<OperationalAccount[]>('/api/admin/accounts')
              .then(setAccounts)
              .catch((requestError: unknown) => setError(errorText(requestError, 'Unable to load users.')))
          }} type="button">Refresh users</button>
        </div>
        {accounts.length ? (
          <div className="admin-table-wrap">
            <table className="admin-table">
              <thead><tr><th>Name</th><th>Email</th><th>Role</th></tr></thead>
              <tbody>
                {accounts.map((account) => (
                  <tr key={account.id}>
                    <td><span className="account-avatar">{account.name.slice(0, 1).toUpperCase()}</span><strong>{account.name}</strong></td>
                    <td>{account.email}</td>
                    <td>{account.role.replaceAll('_', ' ')}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : <p className="empty-state">No user accounts have been created yet.</p>}
      </>
    )
  }

  function renderMenus() {
    return (
      <>
        <div className="filters">
          <label>
            Menu date
            <input onChange={(event) => setDate(event.target.value)} type="date" value={date} />
          </label>
        </div>
        <form className="inline-create-form" onSubmit={(event) => void createMenu(event)}>
          <label>
            Meal session
            <select onChange={(event) => setMenuSession(event.target.value as MealSessionName)} value={menuSession}>
              {sessionNames.map((name) => <option key={name}>{name}</option>)}
            </select>
          </label>
          <label>
            Service starts (optional)
            <input
              onChange={(event) => setServiceStartTime(event.target.value)}
              type="time"
              value={serviceStartTime}
            />
          </label>
          <button className="button primary" disabled={busy} type="submit">Create draft</button>
        </form>
        {menus.length === 0 ? (
          <p className="empty-state">No menus are scheduled for this date.</p>
        ) : (
          <div className="admin-menu-list">
            {menus.map((menu) => (
              <article className="admin-menu-card" key={menu.id}>
                <div className="order-card-heading">
                  <div>
                    <p className="eyebrow">MENU · {menu.menuDate}</p>
                    <h3>{menu.session}</h3>
                    <p className="muted">
                      Service {new Date(menu.serviceStartAt).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' })}
                      {' · '}Cutoff {new Date(menu.orderingCutoffAt).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' })}
                    </p>
                  </div>
                  <span className={`status-pill status-${menu.status.toLowerCase()}`}>{menu.status}</span>
                </div>
                <div className="admin-menu-items">
                  {menu.items.map((item) => (
                    <div className="admin-menu-item" key={item.id}>
                      <div>
                        <strong>{item.name}</strong>
                        <span className={item.available ? 'availability available' : 'availability unavailable'}>
                          {item.available ? 'Available' : 'Unavailable'}
                        </span>
                      </div>
                      <form className="price-form" onSubmit={(event) => void changePrice(item.id, event)}>
                        <label className="sr-only" htmlFor={`price-${item.id}`}>Price for {item.name}</label>
                        <input defaultValue={item.price} id={`price-${item.id}`} min="0.01" name="price" step="0.01" type="number" />
                        <button className="button small secondary" disabled={busy} type="submit">Save price</button>
                      </form>
                      <button
                        className="button small secondary"
                        disabled={busy}
                        onClick={() => void changeAvailability(item.id, !item.available)}
                        type="button"
                      >
                        Mark {item.available ? 'unavailable' : 'available'}
                      </button>
                      {menu.status === 'DRAFT' && (
                        <button
                          className="icon-button"
                          disabled={busy}
                          onClick={() => void removeMenuItem(menu, item.id)}
                          type="button"
                          aria-label={`Remove ${item.name} from draft`}
                        >
                          ×
                        </button>
                      )}
                    </div>
                  ))}
                </div>
                {menu.status === 'DRAFT' && (
                  <>
                    <form className="add-menu-item-form" onSubmit={(event) => void addMenuItem(menu.id, event)}>
                      <label>
                        Add catalog item
                        <select name="foodItemId" required defaultValue="">
                          <option disabled value="">Select food</option>
                          {foodItems.filter((food) => food.active && !menu.items.some((item) => item.foodItemId === food.id)).map((food) => (
                            <option key={food.id} value={food.id}>{food.name}</option>
                          ))}
                        </select>
                      </label>
                      <label>
                        Price (₹)
                        <input min="0.01" name="price" required step="0.01" type="number" />
                      </label>
                      <button className="button secondary" disabled={busy} type="submit">Add item</button>
                    </form>
                    <button
                      className="button primary"
                      disabled={busy || menu.items.every((item) => !item.available)}
                      onClick={() => void publishMenu(menu.id)}
                      type="button"
                    >
                      Publish menu
                    </button>
                  </>
                )}
              </article>
            ))}
          </div>
        )}
      </>
    )
  }

  function renderCatalog() {
    return (
      <>
        <form className="catalog-create-form" onSubmit={(event) => void createFoodItem(event)}>
          <label>
            Food name
            <input maxLength={120} onChange={(event) => setCatalogName(event.target.value)} required value={catalogName} />
          </label>
          <label>
            Category
            <input maxLength={60} onChange={(event) => setCatalogCategory(event.target.value)} required value={catalogCategory} />
          </label>
          <label>
            Description
            <input maxLength={2000} onChange={(event) => setCatalogDescription(event.target.value)} value={catalogDescription} />
          </label>
          <button className="button primary" disabled={busy} type="submit">Add food</button>
        </form>
        <div className="catalog-list">
          {foodItems.map((food) => (
            <article className="catalog-item" key={food.id}>
              <div>
                <h3>{food.name}</h3>
                <p className="muted">{food.category} · {food.description || 'No description'}</p>
              </div>
              <form className="catalog-category-form" onSubmit={(event) => void updateFoodCategory(food, event)}>
                <label className="sr-only" htmlFor={`category-${food.id}`}>Category for {food.name}</label>
                <input defaultValue={food.category} id={`category-${food.id}`} maxLength={60} name="category" required />
                <button className="button small secondary" disabled={busy} type="submit">Save category</button>
              </form>
              <span className={`status-pill ${food.active ? 'status-confirmed' : 'status-cancelled'}`}>
                {food.active ? 'ACTIVE' : 'INACTIVE'}
              </span>
              <button
                className="button small secondary"
                disabled={busy}
                onClick={() => void toggleFoodItem(food)}
                type="button"
              >
                {food.active ? 'Deactivate' : 'Reactivate'}
              </button>
            </article>
          ))}
          {foodItems.length === 0 && <p className="empty-state">The food catalog is empty.</p>}
        </div>
      </>
    )
  }

  function renderOperations() {
    return (
      <div className="operations-grid">
        <section className="panel-inset">
          <p className="eyebrow">MEAL SCHEDULE</p>
          <h2>Default service times</h2>
          <div className="timing-list">
            {mealSessions.map((session) => (
              <form className="timing-row" key={session.id} onSubmit={(event) => void updateSessionTimes(session.id, event)}>
                <strong>{session.name}</strong>
                <label>
                  Starts
                  <input defaultValue={timeInput(session.defaultStartTime)} name="defaultStartTime" required type="time" />
                </label>
                <label>
                  Ends
                  <input defaultValue={timeInput(session.defaultEndTime)} name="defaultEndTime" required type="time" />
                </label>
                <button className="button small secondary" disabled={busy} type="submit">Save</button>
              </form>
            ))}
          </div>
        </section>
        <section className="panel-inset">
          <p className="eyebrow">STAFF ACCESS</p>
          <h2>Create a canteen account</h2>
          <p className="muted">Provision kitchen or pickup accounts. Passwords are stored as secure hashes.</p>
          <form className="form-stack" onSubmit={(event) => void createOperationalAccount(event)}>
            <label>
              Full name
              <input autoComplete="name" maxLength={120} onChange={(event) => setStaffName(event.target.value)} required value={staffName} />
            </label>
            <label>
              Email
              <input autoComplete="email" onChange={(event) => setStaffEmail(event.target.value)} required type="email" value={staffEmail} />
            </label>
            <label>
              Role
              <select onChange={(event) => setStaffRole(event.target.value as typeof staffRole)} value={staffRole}>
                <option value="KITCHEN_STAFF">Kitchen staff</option>
                <option value="PICKUP_STAFF">Pickup staff</option>
              </select>
            </label>
            <label>
              Account password
              <input autoComplete="new-password" minLength={8} onChange={(event) => setStaffPassword(event.target.value)} required type="password" value={staffPassword} />
            </label>
            <button className="button primary" disabled={busy} type="submit">Create staff account</button>
          </form>
          {createdAccount && (
            <p className="notice success">
              Created {createdAccount.name} ({createdAccount.email}) as {createdAccount.role.replaceAll('_', ' ')}.
            </p>
          )}
        </section>
      </div>
    )
  }

  const currentLabel = adminSections.find((section) => section.id === view)?.label ?? 'Overview'
  const adminPageTitle: Record<AdminView, string> = {
    dashboard: 'Good morning, Admin',
    menus: 'Menu management',
    orders: 'All orders',
    demand: 'Demand reports',
    users: 'Users',
    settings: 'Settings',
    catalog: 'Food catalog',
  }
  const adminIcons: Record<AdminView, string> = {
    dashboard: '◫',
    menus: '▦',
    orders: '▤',
    demand: '◔',
    users: '♙',
    settings: '⚙',
    catalog: '◇',
  }

  return (
    <div className="workspace admin-workspace">
      <aside className="admin-sidebar">
        <a className="admin-brand" href="#admin/dashboard">
          <span className="brand-mark">SC</span>
          <span>SmartCanteen<small>ADMIN PANEL</small></span>
        </a>
        <p className="admin-nav-label">WORKSPACE</p>
        <nav className="admin-nav" aria-label="Administration">
          {adminSections.map((section) => (
            <a
              aria-current={section.id === view ? 'page' : undefined}
              className={section.id === view ? 'selected' : ''}
              href={`#admin/${section.id}`}
              key={section.id}
              onClick={(event) => {
                event.preventDefault()
                window.location.hash = `admin/${section.id}`
              }}
            >
              <span aria-hidden="true">{adminIcons[section.id]}</span>
              {section.label}
            </a>
          ))}
        </nav>
        <div className="admin-sidebar-note">
          <span className="admin-online-dot" />
          <span>Admin workspace<small>Campus canteen system</small></span>
        </div>
      </aside>
      <div className="admin-main">
        <header className="admin-page-heading">
          <div>
            <p className="eyebrow">CANTEEN MANAGEMENT</p>
            <h1>{adminPageTitle[view]}</h1>
            <p className="muted">Manage your campus dining operations in one place.</p>
          </div>
          <div className="admin-heading-actions">
            <span className="admin-date-label">TODAY <strong>{new Date(`${date}T00:00:00`).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' })}</strong></span>
            {view !== 'settings' && view !== 'catalog' && view !== 'menus' && (
            <button
              className="button secondary"
              onClick={() => {
                if (view === 'dashboard') void loadDashboard()
                if (view === 'orders') void loadOrders()
                if (view === 'users') {
                  void apiRequest<OperationalAccount[]>('/api/admin/accounts')
                    .then(setAccounts)
                    .catch((requestError: unknown) => setError(errorText(requestError, 'Unable to load users.')))
                }
                if (view === 'demand') {
                  void apiRequest<DemandReport>(`/api/kitchen/demand?date=${encodeURIComponent(date)}&session=${demandSession}`)
                    .then(setDemand)
                    .catch((requestError: unknown) => setError(errorText(requestError, 'Unable to load demand report.')))
                }
              }}
              type="button"
            >
              Refresh
            </button>
          )}
          </div>
        </header>
        {notice && <div className="notice success" role="status">{notice}</div>}
        {error && <div className="notice error" role="alert">{error}</div>}
        <section className="panel admin-content">
          <div className="panel-heading">
            <div><p className="eyebrow">WORKSPACE</p><h2>{currentLabel}</h2></div>
          </div>
          {view === 'dashboard' && renderDashboard()}
          {view === 'orders' && renderOrders()}
          {view === 'demand' && renderDemand()}
          {view === 'users' && renderUsers()}
          {view === 'menus' && renderMenus()}
          {view === 'catalog' && renderCatalog()}
          {view === 'settings' && renderOperations()}
        </section>
      </div>
    </div>
  )
}
