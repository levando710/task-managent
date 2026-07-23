import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { GuestRoute } from '../auth/components/GuestRoute'
import { ProtectedRoute } from '../auth/components/ProtectedRoute'
import { LoginPage } from '../auth/pages/LoginPage'
import { RegisterPage } from '../auth/pages/RegisterPage'
import { ProjectListPage } from '../projects/pages/ProjectListPage'
import { ProjectDetailPage } from '../projects/pages/ProjectDetailPage'
import { TaskDetailPage } from '../tasks/pages/TaskDetailPage'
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
          <Route path={RoutePath.HOME} element={<ProjectListPage />} />
          <Route path={RoutePath.PROJECT_DETAIL} element={<ProjectDetailPage />} />
          <Route path={RoutePath.TASK_DETAIL} element={<TaskDetailPage />} />
        </Route>
      </Routes>
    </BrowserRouter>
  )
}
