import { useNavigate } from 'react-router-dom'
import { AuthForm } from '../components/AuthForm'
import { AuthShell } from '../components/AuthShell'
import { AuthMode } from '../constants/authMode'
import { useAuth } from '../hooks/useAuth'

export function RegisterPage() {
  const { register } = useAuth()
  const navigate = useNavigate()

  const submit = async (credentials) => {
    await register(credentials)
    navigate('/', { replace: true })
  }

  return (
    <AuthShell mode={AuthMode.REGISTER}>
      <AuthForm mode={AuthMode.REGISTER} onSubmit={submit} />
    </AuthShell>
  )
}
