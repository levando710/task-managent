import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { DashboardPage } from '../app/DashboardPage'
import { GuestRoute } from '../auth/components/GuestRoute'
import { ProtectedRoute } from '../auth/components/ProtectedRoute'
import { LoginPage } from '../auth/pages/LoginPage'
import { RegisterPage } from '../auth/pages/RegisterPage'
import { RoutePath } from './routePath'

export function AppRoutes() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<GuestRoute />}>
          <Route path={RoutePath.LOGIN} element={<LoginPage />} />
          <Route path={RoutePath.REGISTER} element={<RegisterPage />} />
        </Route>
        <Route element={<ProtectedRoute />}>
          <Route path={RoutePath.HOME} element={<DashboardPage />} />
        </Route>
      </Routes>
    </BrowserRouter>
  )
}
