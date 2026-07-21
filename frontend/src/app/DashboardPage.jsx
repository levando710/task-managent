import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/hooks/useAuth'
import { RoutePath } from '../routes/routePath'

export function DashboardPage() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const signOut = async () => {
    await logout()
    navigate(RoutePath.LOGIN, { replace: true })
  }

  return (
    <main className="dashboard-shell">
      <header className="dashboard-header">
        <div className="brand brand--dark">
          <span className="brand__mark">T</span>
          <span>Taskline</span>
        </div>
        <button className="secondary-button" onClick={signOut} type="button">
          Sign out
        </button>
      </header>
      <section className="dashboard-welcome">
        <p className="eyebrow">Your session is ready</p>
        <h1>Welcome back.</h1>
        <p>
          Account #{user?.id} is authenticated. The Projects workspace will be
          connected here in the next vertical slice.
        </p>
      </section>
    </main>
  )
}
