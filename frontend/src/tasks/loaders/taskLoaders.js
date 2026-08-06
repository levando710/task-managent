import { taskApi } from '../api/taskApi'
import { commentApi } from '../../comments/api/commentApi'
import { projectApi } from '../../projects/api/projectApi'
import { memberApi } from '../../members/api/memberApi'
import { attachmentApi } from '../../attachments/api/attachmentApi'
import { requireAuthenticated } from '../../shared/routing/requireAuthenticated'

export async function taskDetailLoader({ params }) {
  requireAuthenticated()
  const { data: task } = await taskApi.findById(params.taskId)
  const [{ data: project }, { data: comments }, { data: members }, { data: attachments }] = await Promise.all([
    projectApi.findById(task.projectId),
    commentApi.findAll(task.id),
    memberApi.findAll(task.projectId),
    attachmentApi.findAll(task.id),
  ])
  return { task, project, comments, members, attachments }
}
