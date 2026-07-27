import { taskApi } from '../api/taskApi'
import { requireAuthenticated } from '../../shared/routing/requireAuthenticated'

export async function taskDetailLoader({ params }) {
  requireAuthenticated()
  const { data } = await taskApi.findById(params.taskId)
  return data
}
