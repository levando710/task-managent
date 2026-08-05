import {
  createBrowserRouter,
  createRoutesFromElements,
  Route,
  RouterProvider,
} from 'react-router-dom'
import { GuestRoute } from '../auth/components/GuestRoute'
import { ProtectedRoute } from '../auth/components/ProtectedRoute'
import { LoginPage } from '../auth/pages/LoginPage'
import { RegisterPage } from '../auth/pages/RegisterPage'
import { useAuth } from '../auth/hooks/useAuth'
import { ProjectListPage } from '../projects/pages/ProjectListPage'
import { ProjectDetailPage } from '../projects/pages/ProjectDetailPage'
import { projectDetailLoader, projectListLoader } from '../projects/loaders/projectLoaders'
import { RouteErrorPage } from '../shared/components/RouteErrorPage'
import { RouteLoading } from '../shared/components/RouteLoading'
import { TaskDetailPage } from '../tasks/pages/TaskDetailPage'
import { taskDetailLoader } from '../tasks/loaders/taskLoaders'
import { RoutePath } from './routePath'

const router = createBrowserRouter(
  createRoutesFromElements(
    <>
      <Route element={<GuestRoute />}>
        <Route path={RoutePath.LOGIN} element={<LoginPage />} />
        <Route path={RoutePath.REGISTER} element={<RegisterPage />} />
      </Route>
      <Route element={<ProtectedRoute />} errorElement={<RouteErrorPage />}>
        <Route path={RoutePath.HOME} element={<ProjectListPage />} loader={projectListLoader} />
        <Route
          path={RoutePath.PROJECT_DETAIL}
          element={<ProjectDetailPage />}
          loader={projectDetailLoader}
        />
        <Route path={RoutePath.TASK_DETAIL} element={<TaskDetailPage />} loader={taskDetailLoader} />
      </Route>
    </>,
  ),
)

export function AppRoutes() {
  const { isRestoring } = useAuth()
  if (isRestoring) return <RouteLoading message="Restoring your session..." />

  return <RouterProvider router={router} fallbackElement={<RouteLoading />} />
}
