import { useLocation, useNavigate } from 'react-router-dom'
import { AuthForm } from '../components/AuthForm'
import { AuthShell } from '../components/AuthShell'
import { useAuth } from '../hooks/useAuth'

export function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()

  const submit = async (credentials) => {
    await login(credentials)
    navigate(location.state?.from?.pathname ?? '/', { replace: true })
  }

  return (
    <AuthShell mode="login">
      <AuthForm mode="login" onSubmit={submit} />
    </AuthShell>
  )
}
