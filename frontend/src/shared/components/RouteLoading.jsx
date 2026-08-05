export function RouteLoading({ message = 'Loading workspace...' }) {
  return (
    <main className="session-loader" role="status" aria-live="polite">
      <span className="session-loader__mark" aria-hidden="true" />
      <p>{message}</p>
    </main>
  )
}
