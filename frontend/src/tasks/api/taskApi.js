import { httpClient } from '../../api/httpClient'

export const taskApi = {
  create: (projectId, task) => httpClient.post(`/projects/${projectId}/tasks`, task),
  findAll: (projectId) => httpClient.get(`/projects/${projectId}/tasks`),
  findById: (taskId) => httpClient.get(`/tasks/${taskId}`),
}
