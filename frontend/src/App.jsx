import { AuthProvider } from './auth/context/AuthProvider'
import { AppRoutes } from './routes/AppRoutes'
import { ToastProvider } from './shared/toast/ToastProvider'

function App() {
  return (
    <ToastProvider>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </ToastProvider>
  )
}

export default App
