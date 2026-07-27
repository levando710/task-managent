import { Navigate, Outlet } from 'react-router-dom'
import { RoutePath } from '../../routes/routePath'
import { RouteLoading } from '../../shared/components/RouteLoading'
import { useAuth } from '../hooks/useAuth'

export function GuestRoute() {
  const { isAuthenticated, isRestoring } = useAuth()

  if (isRestoring) return <RouteLoading message="Restoring your session…" />
  return isAuthenticated ? <Navigate to={RoutePath.HOME} replace /> : <Outlet />
}
