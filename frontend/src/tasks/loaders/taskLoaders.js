import { taskApi } from '../api/taskApi'
import { projectApi } from '../../projects/api/projectApi'
import { requireAuthenticated } from '../../shared/routing/requireAuthenticated'

export async function taskDetailLoader({ params }) {
  requireAuthenticated()
  const { data: task } = await taskApi.findById(params.taskId)
  const { data: project } = await projectApi.findById(task.projectId)
  return { task, project }
}
