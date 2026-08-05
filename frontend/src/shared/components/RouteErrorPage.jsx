import { Link, useRevalidator, useRouteError } from 'react-router-dom'
import { RoutePath } from '../../routes/routePath'

function describeError(error) {
  const status = error?.response?.status
  if (status === 404) return { marker: '404', title: 'This work item is no longer here.', canRetry: false }
  if (status === 403) return { marker: '403', title: 'This workstream is outside your access.', canRetry: false }
  if (status >= 500) return { marker: '5xx', title: 'The service needs a moment.', canRetry: true }
  if (!error?.response) return { marker: 'OFF', title: 'Taskline cannot reach the service.', canRetry: true }
  return { marker: String(status ?? 'ERR'), title: 'This page could not be loaded.', canRetry: true }
}

export function RouteErrorPage() {
  const error = useRouteError()
  const revalidator = useRevalidator()
  const description = describeError(error)
  const message = error?.response?.data?.message ?? 'The requested page could not be loaded.'

  return (
    <main className="route-error" role="alert">
      <span className="route-error__marker" aria-hidden="true">{description.marker}</span>
      <p className="eyebrow">Route interrupted</p>
      <h1>{description.title}</h1>
      <p>{message}</p>
      <div className="route-error__actions">
        {description.canRetry && (
          <button
            className="primary-button primary-button--compact"
            type="button"
            disabled={revalidator.state === 'loading'}
            onClick={() => revalidator.revalidate()}
          >
            {revalidator.state === 'loading' ? 'Retrying...' : 'Try again'}
          </button>
        )}
        <Link className="secondary-button secondary-button--link" to={RoutePath.HOME}>
          Back to projects
        </Link>
      </div>
    </main>
  )
}
