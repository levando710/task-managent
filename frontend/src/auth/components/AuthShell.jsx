import { Link } from 'react-router-dom'
import { RoutePath } from '../../routes/routePath'
import { AuthMode } from '../constants/authMode'

export function AuthShell({ mode, children }) {
  const isLogin = mode === AuthMode.LOGIN

  return (
    <main className="auth-shell">
      <section className="auth-story" aria-label="Product introduction">
        <Link className="brand" to={RoutePath.HOME}>
          <span className="brand__mark" aria-hidden="true">
            T
          </span>
          <span>Taskline</span>
        </Link>

        <div className="auth-story__copy">
          <p className="eyebrow">A focused workspace</p>
          <h1>
            Turn every plan into
            <span> visible momentum.</span>
          </h1>
          <p className="auth-story__lead">
            Bring projects, tasks, and conversations into one clear flow so your
            team always knows what comes next.
          </p>
        </div>

        <div className="work-rhythm" aria-hidden="true">
          <span className="work-rhythm__label">Today&apos;s rhythm</span>
          <div className="work-rhythm__line">
            <i className="is-done" />
            <i className="is-active" />
            <i />
            <i />
          </div>
          <div className="work-rhythm__task">
            <span>02</span>
            <p>Complete authentication flow</p>
            <strong>In progress</strong>
          </div>
        </div>
      </section>

      <section className="auth-panel">
        <div className="auth-panel__inner">
          <div className="auth-heading">
            <p className="eyebrow">{isLogin ? 'Welcome back' : 'Start here'}</p>
            <h2>{isLogin ? 'Continue your work' : 'Create your workspace'}</h2>
            <p>
              {isLogin
                ? 'Sign in to return to the projects already in motion.'
                : 'One account is all you need to start managing projects.'}
            </p>
          </div>

          {children}

          <p className="auth-switch">
            {isLogin ? 'New to Taskline?' : 'Already have an account?'}{' '}
            <Link to={isLogin ? RoutePath.REGISTER : RoutePath.LOGIN}>
              {isLogin ? 'Create an account' : 'Sign in'}
            </Link>
          </p>
        </div>
      </section>
    </main>
  )
}
