import { Navigate, Outlet, useLocation, useNavigation } from 'react-router-dom'
import { RoutePath } from '../../routes/routePath'
import { RouteLoading } from '../../shared/components/RouteLoading'
import { useAuth } from '../hooks/useAuth'

export function ProtectedRoute() {
  const { isAuthenticated, isRestoring } = useAuth()
  const location = useLocation()
  const navigation = useNavigation()

  if (isRestoring) {
    return <RouteLoading message="Restoring your session..." />
  }

  if (navigation.state === 'loading') return <RouteLoading />

  return isAuthenticated ? (
    <Outlet />
  ) : (
    <Navigate to={RoutePath.LOGIN} replace state={{ from: location }} />
  )
}
