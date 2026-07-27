import { Link, useRouteError } from 'react-router-dom'
import { RoutePath } from '../../routes/routePath'

export function RouteErrorPage() {
  const error = useRouteError()
  const message = error?.response?.data?.message ?? 'The requested page could not be loaded.'

  return (
    <main className="project-detail-state project-detail-state--error">
      <p>{message}</p>
      <Link className="secondary-button secondary-button--link" to={RoutePath.HOME}>
        Back to projects
      </Link>
    </main>
  )
}
