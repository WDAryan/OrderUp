import { useEffect, useState } from 'react'
import { AdminWorkspace, type AdminView } from './components/AdminWorkspace'
import { AuthPanel } from './components/AuthPanel'
import { KitchenWorkspace } from './components/KitchenWorkspace'
import { PickupWorkspace } from './components/PickupWorkspace'
import { ProjectPages } from './components/ProjectPages'
import { StudentWorkspace } from './components/StudentWorkspace'
import type { AuthResponse, UserRole } from './types'
import './App.css'

function readStoredUser(): AuthResponse | null {
  const token = sessionStorage.getItem('smartcanteen-token')
  const serializedUser = sessionStorage.getItem('smartcanteen-user')
  if (!token || !serializedUser) return null

  try {
    const user = JSON.parse(serializedUser) as AuthResponse
    return user.accessToken === token ? user : null
  } catch {
    return null
  }
}

function getRoute(): string {
  return window.location.hash.replace(/^#\/?/, '')
}

function roleTitle(role: UserRole): string {
  return role.replaceAll('_', ' ').toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase())
}

function App() {
  const [user, setUser] = useState<AuthResponse | null>(() => readStoredUser())
  const [route, setRoute] = useState(getRoute)

  useEffect(() => {
    const handleHashChange = () => setRoute(getRoute())
    const handleUnauthorized = () => setUser(null)
    window.addEventListener('hashchange', handleHashChange)
    window.addEventListener('smartcanteen:unauthorized', handleUnauthorized)
    return () => {
      window.removeEventListener('hashchange', handleHashChange)
      window.removeEventListener('smartcanteen:unauthorized', handleUnauthorized)
    }
  }, [])

  useEffect(() => {
    if (!user) {
      sessionStorage.removeItem('smartcanteen-token')
      sessionStorage.removeItem('smartcanteen-user')
    }
  }, [user])

  function signOut() {
    sessionStorage.removeItem('smartcanteen-token')
    sessionStorage.removeItem('smartcanteen-user')
    setUser(null)
    window.location.hash = ''
  }

  if (route === 'about' || route === 'learn') {
    return <ProjectPages page={route} user={user} />
  }

  if (!user) {
    return <AuthPanel onAuthenticated={setUser} />
  }

  const isCustomer = user.role === 'STUDENT' || user.role === 'STAFF'
  const isAdmin = user.role === 'CANTEEN_ADMIN'
  const isKitchen = user.role === 'KITCHEN_STAFF'
  const requestedAdminView = route.startsWith('admin/')
    ? route.slice('admin/'.length)
    : 'dashboard'
  const adminView = (requestedAdminView === 'operations' ? 'settings' : requestedAdminView) as AdminView
  const validAdminViews: AdminView[] = [
    'dashboard',
    'orders',
    'menus',
    'catalog',
    'demand',
    'users',
    'settings',
  ]
  const activeAdminView = validAdminViews.includes(adminView) ? adminView : 'dashboard'

  return (
    <div className="app-shell">
      <header className="topbar">
        <a
          className="brand"
          href={isAdmin ? '#admin/dashboard' : '#'}
          onClick={(event) => {
            if (!isAdmin) {
              event.preventDefault()
              window.location.hash = ''
            }
          }}
        >
          <span className="brand-mark">SC</span>
          <span>SmartCanteen</span>
        </a>
        <div className="topbar-user">
          <div className="user-avatar" aria-hidden="true">{user.name.slice(0, 1).toUpperCase()}</div>
          <div className="user-info">
            <strong>{user.name}</strong>
            <span>{roleTitle(user.role)}</span>
          </div>
          <button className="button quiet" onClick={signOut} type="button">Sign out</button>
        </div>
      </header>
      <main className="app-main">
        {isCustomer && <StudentWorkspace />}
        {isAdmin && <AdminWorkspace view={activeAdminView} />}
        {isKitchen && <KitchenWorkspace />}
        {user.role === 'PICKUP_STAFF' && <PickupWorkspace />}
      </main>
      <footer className="app-footer">
        <span>SmartCanteen</span>
        <span>Campus dining, made simpler.</span>
      </footer>
    </div>
  )
}

export default App
