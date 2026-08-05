import { taskApi } from '../../tasks/api/taskApi'
import { requireAuthenticated } from '../../shared/routing/requireAuthenticated'
import { projectApi } from '../api/projectApi'

export async function projectListLoader() {
  requireAuthenticated()
  const { data } = await projectApi.findMine()
  return data
}

export async function projectDetailLoader({ params, request }) {
  requireAuthenticated()
  const url = new URL(request.url)
  const taskQuery = Object.fromEntries(url.searchParams.entries())
  const [projectResponse, tasksResponse] = await Promise.all([
    projectApi.findById(params.projectId),
    taskApi.findAll(params.projectId, taskQuery),
  ])

  return {
    project: projectResponse.data,
    taskPage: tasksResponse.data,
  }
}
