export const RoutePath = Object.freeze({
  HOME: '/',
  LOGIN: '/login',
  REGISTER: '/register',
  PROJECT_DETAIL: '/projects/:projectId',
})

export function buildProjectDetailPath(projectId) {
  return `/projects/${projectId}`
}
