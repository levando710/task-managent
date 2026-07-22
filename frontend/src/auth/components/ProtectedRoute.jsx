import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { RoutePath } from '../../routes/routePath'
import { useAuth } from '../hooks/useAuth'

export function ProtectedRoute() {
  const { isAuthenticated, isRestoring } = useAuth()
  const location = useLocation()

  if (isRestoring) {
    return (
      <main className="session-loader" aria-live="polite">
        <span className="session-loader__mark" aria-hidden="true" />
        <p>Restoring your session…</p>
      </main>
    )
  }

  return isAuthenticated ? (
    <Outlet />
  ) : (
    <Navigate to={RoutePath.LOGIN} replace state={{ from: location }} />
  )
}
