import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from '../hooks/useAuth'

export function GuestRoute() {
  const { isAuthenticated, isRestoring } = useAuth()

  if (isRestoring) return <div className="session-loader" aria-label="Loading" />
  return isAuthenticated ? <Navigate to="/" replace /> : <Outlet />
}
