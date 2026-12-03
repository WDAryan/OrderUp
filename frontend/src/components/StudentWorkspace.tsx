import { useEffect, useRef, useState, type FormEvent } from 'react'
import { QRCodeSVG } from 'qrcode.react'
import { apiRequest, jsonBody } from '../api'
import type {
  CustomerOrder,
  DailyMenu,
  MealSessionName,
  PickupToken,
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

function dateTime(value: string): string {
  return new Intl.DateTimeFormat('en-IN', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(value))
}

export function StudentWorkspace() {
  const [section, setSection] = useState<'menu' | 'orders'>('menu')
  const [date, setDate] = useState(localDate)
  const [session, setSession] = useState<MealSessionName>('BREAKFAST')
  const [menuQuery, setMenuQuery] = useState('')
  const [menuFilter, setMenuFilter] = useState<'all' | 'cart'>('all')
  const [selectedCategory, setSelectedCategory] = useState<string | null>(null)
  const [menu, setMenu] = useState<DailyMenu | null>(null)
  const [orders, setOrders] = useState<CustomerOrder[]>([])
  const [cart, setCart] = useState<Record<number, number>>({})
  const recentOrder = useRef<CustomerOrder | null>(null)
  const [checkoutOpen, setCheckoutOpen] = useState(false)
  const [editingOrder, setEditingOrder] = useState<CustomerOrder | null>(null)
  const [editQuantities, setEditQuantities] = useState<Record<number, number>>({})
  const [pickupToken, setPickupToken] = useState<PickupToken | null>(null)
  const [loadingMenu, setLoadingMenu] = useState(true)
  const [loadingOrders, setLoadingOrders] = useState(false)
  const [refreshKey, setRefreshKey] = useState(0)
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    async function load() {
      try {
        if (section === 'menu') {
          const result = await apiRequest<DailyMenu>(
            `/api/menus?date=${encodeURIComponent(date)}&session=${session}`,
          )
          if (active) setMenu(result)
        } else {
          const result = await apiRequest<CustomerOrder[]>('/api/orders/my')
          if (active) {
            const recentlyPlacedOrder = recentOrder.current
            const missingRecentOrder =
              recentlyPlacedOrder !== null
              && !result.some((order) => order.id === recentlyPlacedOrder.id)
            setOrders(
              missingRecentOrder && recentlyPlacedOrder
                ? [recentlyPlacedOrder, ...result]
                : result,
            )
            if (missingRecentOrder && recentlyPlacedOrder) {
              setError(
                `Order #${recentlyPlacedOrder.id} was accepted, but the order-history API did not return it. It is shown from the confirmation response; refresh to verify it was saved.`,
              )
            } else {
              recentOrder.current = null
              setError(null)
            }
          }
        }
        if (active && section === 'menu') setError(null)
      } catch (requestError) {
        if (active) {
          setError(
            requestError instanceof Error
              ? requestError.message
              : `Unable to load ${section === 'menu' ? 'this menu' : 'your orders'}.`,
          )
        }
      } finally {
        if (active) {
          if (section === 'menu') setLoadingMenu(false)
          else setLoadingOrders(false)
        }
      }
    }

    void load()
    return () => {
      active = false
    }
  }, [date, refreshKey, section, session])

  function changeQuantity(itemId: number, quantity: number) {
    setCart((current) => {
      const next = { ...current }
      if (quantity <= 0) delete next[itemId]
      else next[itemId] = quantity
      return next
    })
  }

  const cartItems =
    menu?.items.filter((item) => item.available && (cart[item.id] ?? 0) > 0) ?? []
  const cartTotal = cartItems.reduce(
    (total, item) => total + item.price * (cart[item.id] ?? 0),
    0,
  )
  const menuCategories = [
    ...new Set(
      (menu?.items ?? [])
        .filter((item) => item.available)
        .map((item) => item.category || 'Uncategorized'),
    ),
  ]
  const visibleMenuItems = (menu?.items ?? []).filter((item) =>
    item.available
    && item.name.toLowerCase().includes(menuQuery.trim().toLowerCase())
    && (selectedCategory === null || (item.category || 'Uncategorized') === selectedCategory)
    && (menuFilter === 'all' || (cart[item.id] ?? 0) > 0),
  )

  async function submitOrder() {
    if (!menu || cartItems.length === 0) return
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      const order = await apiRequest<CustomerOrder>('/api/orders', {
        method: 'POST',
        body: jsonBody({
          menuId: menu.id,
          items: cartItems.map((item) => ({
            menuItemId: item.id,
            quantity: cart[item.id],
          })),
        }),
      })
      recentOrder.current = order
      setOrders((current) => [
        order,
        ...current.filter((existing) => existing.id !== order.id),
      ])
      setCart({})
      setCheckoutOpen(false)
      setNotice(
        `Order #${order.id} was placed. It is ${order.status} until the canteen records your payment received offline. Online payment is not connected yet.`,
      )
      setLoadingOrders(true)
      setSection('orders')
    } catch (requestError) {
      setError(
        requestError instanceof Error
          ? requestError.message
          : 'Unable to place this order.',
      )
    } finally {
      setBusy(false)
    }
  }

  async function cancelOrder(orderId: number) {
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      const updated = await apiRequest<CustomerOrder>(
        `/api/orders/${orderId}/cancel`,
        { method: 'POST' },
      )
      setOrders((current) =>
        current.map((order) => (order.id === updated.id ? updated : order)),
      )
      setNotice(`Order #${orderId} was cancelled.`)
    } catch (requestError) {
      setError(
        requestError instanceof Error
          ? requestError.message
          : 'Unable to cancel this order.',
      )
    } finally {
      setBusy(false)
    }
  }

  function beginEdit(order: CustomerOrder) {
    setEditingOrder(order)
    setEditQuantities(
      Object.fromEntries(order.items.map((item) => [item.menuItemId, item.quantity])),
    )
    setError(null)
    setNotice(null)
  }

  async function saveOrderEdit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!editingOrder) return
    const items = Object.entries(editQuantities)
      .filter(([, quantity]) => quantity > 0)
      .map(([menuItemId, quantity]) => ({ menuItemId: Number(menuItemId), quantity }))
    if (items.length === 0) {
      setError('Keep at least one item, or cancel the order instead.')
      return
    }

    setBusy(true)
    setError(null)
    try {
      const updated = await apiRequest<CustomerOrder>(
        `/api/orders/${editingOrder.id}`,
        {
          method: 'PUT',
          body: jsonBody({ menuId: editingOrder.menuId, items }),
        },
      )
      setOrders((current) =>
        current.map((order) => (order.id === updated.id ? updated : order)),
      )
      setEditingOrder(null)
      setNotice(`Order #${updated.id} was updated using current menu prices.`)
    } catch (requestError) {
      setError(
        requestError instanceof Error
          ? requestError.message
          : 'Unable to update this order.',
      )
    } finally {
      setBusy(false)
    }
  }

  async function requestPickupToken(orderId: number) {
    setBusy(true)
    setError(null)
    setPickupToken(null)
    try {
      setPickupToken(
        await apiRequest<PickupToken>(`/api/orders/${orderId}/pickup-token`, {
          method: 'POST',
        }),
      )
    } catch (requestError) {
      setError(
        requestError instanceof Error
          ? requestError.message
          : 'Unable to create a pickup token.',
      )
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="workspace student-workspace">
      <div className="workspace-heading">
        <div>
          <p className="eyebrow">YOUR CANTEEN</p>
          <h1>Good food, ready when you are.</h1>
          <p className="muted">Choose a meal, place your order, and track its progress.</p>
        </div>
        <div className="section-switch">
          <button
            className={section === 'menu' ? 'selected' : ''}
            onClick={() => {
              setSection('menu')
              setLoadingMenu(true)
              setError(null)
              setNotice(null)
            }}
            type="button"
          >
            Browse menu
          </button>
          <button
            className={section === 'orders' ? 'selected' : ''}
            onClick={() => {
              setSection('orders')
              setLoadingOrders(true)
              setError(null)
              setNotice(null)
            }}
            type="button"
          >
            My orders
          </button>
        </div>
      </div>

      <div className="notice warning student-payment-note">
        Online payment is not connected yet. Orders stay pending until the canteen
        records the payment received offline.
      </div>
      {notice && <div className="notice success" role="status">{notice}</div>}
      {error && <div className="notice error" role="alert">{error}</div>}

      {section === 'menu' ? (
        <section className="panel student-menu-panel">
          <div className="student-menu-toolbar">
            <div className="student-session-tabs" aria-label="Meal session">
              {sessions.map((item) => (
                <button
                  aria-pressed={session === item}
                  className={session === item ? 'selected' : ''}
                  key={item}
                  onClick={() => {
                    setSession(item)
                    setSelectedCategory(null)
                    setCart({})
                    setMenu(null)
                    setLoadingMenu(true)
                    setError(null)
                  }}
                  type="button"
                >
                  {item.charAt(0) + item.slice(1).toLowerCase()}
                </button>
              ))}
            </div>
            <div className="student-menu-tools">
              <label>
                <span className="sr-only">Service date</span>
                <input
                  aria-label="Service date"
                  onChange={(event) => {
                    setDate(event.target.value)
                    setSelectedCategory(null)
                    setCart({})
                    setMenu(null)
                    setLoadingMenu(true)
                    setError(null)
                  }}
                  type="date"
                  value={date}
                />
              </label>
              <label className="student-search">
                <span aria-hidden="true">⌕</span>
                <input
                  aria-label="Search menu"
                  onChange={(event) => setMenuQuery(event.target.value)}
                  placeholder="Search dishes..."
                  value={menuQuery}
                />
              </label>
            </div>
          </div>

          {loadingMenu ? (
            <p className="muted">Loading menu…</p>
          ) : menu && checkoutOpen ? (
            <div className="checkout-review panel-inset">
              <div className="panel-heading">
                <div>
                  <p className="eyebrow">CHECKOUT</p>
                  <h2>Review your bill</h2>
                </div>
                <span className="status-pill status-pending_payment">Not placed yet</span>
              </div>
              <div className="checkout-meta">
                <span>
                  Service date
                  <strong>{new Date(`${menu.menuDate}T00:00:00`).toLocaleDateString('en-IN')}</strong>
                </span>
                <span>
                  Meal
                  <strong>{menu.session.toLowerCase()}</strong>
                </span>
              </div>
              <div className="order-items checkout-items">
                {cartItems.map((item) => {
                  const quantity = cart[item.id] ?? 0
                  return (
                    <div className="order-item" key={item.id}>
                      <span>
                        {quantity} × {item.name}
                        <small className="checkout-unit-price">{money(item.price)} each</small>
                      </span>
                      <strong>{money(item.price * quantity)}</strong>
                    </div>
                  )
                })}
              </div>
              <div className="checkout-total">
                <span>Total due</span>
                <strong>{money(cartTotal)}</strong>
              </div>
              <p className="notice warning">
                No online payment will be taken. After confirming, pay at the canteen;
                staff will record the payment offline.
              </p>
              <div className="button-row">
                <button
                  className="button secondary"
                  disabled={busy}
                  onClick={() => setCheckoutOpen(false)}
                  type="button"
                >
                  Back to menu
                </button>
                <button
                  className="button primary"
                  disabled={busy || cartItems.length === 0}
                  onClick={() => void submitOrder()}
                  type="button"
                >
                  {busy ? 'Confirming order…' : 'Confirm order'}
                </button>
              </div>
            </div>
          ) : menu ? (
            <div className="student-menu-layout">
              <div className="student-menu-results">
                <div className="student-menu-section-heading">
                  <div>
                    <p className="eyebrow">{menu.session} · {new Date(`${menu.menuDate}T00:00:00`).toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long' })}</p>
                    <h2>Today’s menu</h2>
                  </div>
                  <div className="student-menu-view-tabs">
                    <button className={menuFilter === 'all' ? 'selected' : ''} onClick={() => setMenuFilter('all')} type="button">All dishes</button>
                    <button className={menuFilter === 'cart' ? 'selected' : ''} onClick={() => setMenuFilter('cart')} type="button">In your cart</button>
                  </div>
                </div>
                <div className="student-category-tabs" aria-label="Filter menu by category">
                  <button
                    aria-pressed={selectedCategory === null}
                    className={selectedCategory === null ? 'selected' : ''}
                    onClick={() => setSelectedCategory(null)}
                    type="button"
                  >
                    All
                  </button>
                  {menuCategories.map((category) => (
                    <button
                      aria-pressed={selectedCategory === category}
                      className={selectedCategory === category ? 'selected' : ''}
                      key={category}
                      onClick={() => setSelectedCategory(category)}
                      type="button"
                    >
                      {category}
                    </button>
                  ))}
                </div>
                {visibleMenuItems.length ? (
                  <div className="menu-grid student-menu-grid">
                    {visibleMenuItems.map((item, index) => (
                      <article className="menu-card student-menu-card" key={item.id}>
                        <div className={`food-art food-art-${index % 4}`} aria-hidden="true">
                          <span>{['✦', '◉', '❋', '✿'][index % 4]}</span>
                          <small>FRESHLY PREPARED</small>
                        </div>
                        <div className="student-menu-card-body">
                          <div className="student-item-heading">
                            <h3>{item.name}</h3>
                            <span className="price">{money(item.price)}</span>
                          </div>
                          <p className="muted">{item.description || 'Freshly prepared for your meal.'}</p>
                          <div className="student-card-footer">
                            <span className="available-label"><i /> Available today</span>
                            <div className="quantity-control">
                              <button
                                aria-label={`Remove one ${item.name}`}
                                disabled={!cart[item.id]}
                                onClick={() => changeQuantity(item.id, (cart[item.id] ?? 0) - 1)}
                                type="button"
                              >
                                −
                              </button>
                              <span>{cart[item.id] ?? 0}</span>
                              <button
                                aria-label={`Add one ${item.name}`}
                                onClick={() => changeQuantity(item.id, (cart[item.id] ?? 0) + 1)}
                                type="button"
                              >
                                +
                              </button>
                            </div>
                          </div>
                        </div>
                      </article>
                    ))}
                  </div>
                ) : (
                  <p className="empty-state">
                    {menu.items.every((item) => !item.available)
                      ? 'There are no available items on this menu right now.'
                      : menuFilter === 'cart'
                        ? 'Add a dish to your cart to see it here.'
                        : 'No dishes match your search.'}
                  </p>
                )}
              </div>
              <aside className="student-cart">
                <div className="student-cart-heading">
                  <div><p className="eyebrow">YOUR ORDER</p><h2>My cart</h2></div>
                  <span className="count-badge">{cartItems.reduce((sum, item) => sum + cart[item.id], 0)}</span>
                </div>
                {cartItems.length ? (
                  <>
                    <div className="student-cart-items">
                      {cartItems.map((item) => (
                        <div className="student-cart-item" key={item.id}>
                          <div className="student-cart-item-icon" aria-hidden="true">✦</div>
                          <div className="student-cart-item-info">
                            <strong>{item.name}</strong>
                            <span>{money(item.price)} each</span>
                            <div className="quantity-control">
                              <button aria-label={`Remove one ${item.name}`} onClick={() => changeQuantity(item.id, (cart[item.id] ?? 0) - 1)} type="button">−</button>
                              <span>{cart[item.id] ?? 0}</span>
                              <button aria-label={`Add one ${item.name}`} onClick={() => changeQuantity(item.id, (cart[item.id] ?? 0) + 1)} type="button">+</button>
                            </div>
                          </div>
                          <strong className="student-cart-line-total">{money(item.price * (cart[item.id] ?? 0))}</strong>
                        </div>
                      ))}
                    </div>
                    <div className="student-cart-total">
                      <span>Subtotal</span><strong>{money(cartTotal)}</strong>
                    </div>
                    <p className="student-cart-offline">Payment is made offline at the canteen after you place the order.</p>
                    <button
                      className="button primary wide"
                      disabled={busy}
                      onClick={() => setCheckoutOpen(true)}
                      type="button"
                    >
                      Continue to checkout <span aria-hidden="true">→</span>
                    </button>
                  </>
                ) : (
                  <div className="student-cart-empty">
                    <span aria-hidden="true">＋</span>
                    <strong>Your cart is empty</strong>
                    <p>Add dishes from today’s menu to get started.</p>
                  </div>
                )}
                {menu && (
                  <p className="student-cutoff">Ordering closes {dateTime(menu.orderingCutoffAt)}</p>
                )}
              </aside>
            </div>
          ) : (
            !loadingMenu && (
              <div className="empty-state">
                <span className="empty-icon">☀</span>
                <h2>No published menu yet</h2>
                <p className="muted">Try another date or meal session.</p>
              </div>
            )
          )}
        </section>
      ) : (
        <section className="panel">
          <div className="panel-heading">
            <div>
              <p className="eyebrow">ORDER HISTORY</p>
              <h2>Your orders</h2>
            </div>
            <button
              className="button secondary"
              onClick={() => {
                setLoadingOrders(true)
                setError(null)
                setRefreshKey((current) => current + 1)
              }}
              type="button"
            >
              Refresh
            </button>
          </div>
          {loadingOrders ? (
            <p className="muted">Loading orders…</p>
          ) : orders.length === 0 ? (
            <p className="empty-state">Your order history will appear here.</p>
          ) : (
            <div className="order-list">
              {orders.map((order) => {
                const canEdit = order.status === 'PENDING_PAYMENT'
                return (
                  <article className="order-card" key={order.id}>
                    <div className="order-card-heading">
                      <div>
                        <p className="eyebrow">ORDER #{order.id} · {order.session}</p>
                        <h3>{new Date(`${order.menuDate}T00:00:00`).toLocaleDateString('en-IN')}</h3>
                      </div>
                      <span className={`status-pill status-${order.status.toLowerCase()}`}>
                        {order.status.replaceAll('_', ' ')}
                      </span>
                    </div>
                    <div className="order-items">
                      {order.items.map((item) => (
                        <div className="order-item" key={item.menuItemId}>
                          <span>{item.quantity} × {item.name}</span>
                          <span>{money(item.lineTotal)}</span>
                        </div>
                      ))}
                    </div>
                    <div className="order-card-footer">
                      <span>Total <strong>{money(order.totalAmount)}</strong></span>
                      <span className="muted">Cutoff {dateTime(order.orderingCutoffAt)}</span>
                    </div>
                    {canEdit && (
                      <div className="button-row">
                        <button className="button secondary" onClick={() => beginEdit(order)} type="button">
                          Edit order
                        </button>
                        <button
                          className="button danger-outline"
                          disabled={busy}
                          onClick={() => void cancelOrder(order.id)}
                          type="button"
                        >
                          Cancel order
                        </button>
                      </div>
                    )}
                    {['CONFIRMED', 'PREPARING', 'READY'].includes(order.status) && (
                      <button
                        className="button secondary"
                        disabled={busy}
                        onClick={() => void requestPickupToken(order.id)}
                        type="button"
                      >
                        Show pickup QR
                      </button>
                    )}
                  </article>
                )
              })}
            </div>
          )}
          {editingOrder && (
            <form className="edit-order panel-inset" onSubmit={(event) => void saveOrderEdit(event)}>
              <div className="panel-heading">
                <h3>Edit order #{editingOrder.id}</h3>
                <button
                  className="icon-button"
                  onClick={() => setEditingOrder(null)}
                  type="button"
                  aria-label="Close order editor"
                >
                  ×
                </button>
              </div>
              {editingOrder.items.map((item) => (
                <label className="edit-line" key={item.menuItemId}>
                  <span>{item.name}</span>
                  <input
                    aria-label={`${item.name} quantity`}
                    min={0}
                    onChange={(event) =>
                      setEditQuantities((current) => ({
                        ...current,
                        [item.menuItemId]: Number(event.target.value),
                      }))
                    }
                    type="number"
                    value={editQuantities[item.menuItemId] ?? 0}
                  />
                </label>
              ))}
              <p className="muted">Set quantity to 0 to remove an item. Current menu prices will be used.</p>
              <button className="button primary" disabled={busy} type="submit">
                Save changes
              </button>
            </form>
          )}
          {pickupToken && (
            <div className="pickup-qr modal-panel">
              <button
                className="icon-button close-modal"
                onClick={() => setPickupToken(null)}
                type="button"
                aria-label="Close pickup QR"
              >
                ×
              </button>
              <p className="eyebrow">PICKUP TOKEN</p>
              <h2>Order #{pickupToken.orderId}</h2>
              <QRCodeSVG value={pickupToken.token} size={220} />
              <code>{pickupToken.token}</code>
              <p className="muted">Show this QR to pickup staff. It can only be used once.</p>
            </div>
          )}
        </section>
      )}
    </div>
  )
}
