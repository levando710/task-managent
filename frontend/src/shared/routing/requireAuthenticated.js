import { redirect } from 'react-router-dom'
import { hasAccessToken } from '../../api/httpClient'
import { RoutePath } from '../../routes/routePath'

export function requireAuthenticated() {
  if (!hasAccessToken()) throw redirect(RoutePath.LOGIN)
}
