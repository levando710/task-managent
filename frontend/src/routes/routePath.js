export const RoutePath = Object.freeze({
  HOME: '/',
  LOGIN: '/login',
  REGISTER: '/register',
  PROJECT_DETAIL: '/projects/:projectId',
  TASK_DETAIL: '/tasks/:taskId',
})

export function buildProjectDetailPath(projectId) {
  return `/projects/${projectId}`
}

export function buildTaskDetailPath(taskId) {
  return `/tasks/${taskId}`
}
