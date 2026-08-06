import { httpClient } from '../../api/httpClient'

export const taskApi = {
  create: (projectId, task) => httpClient.post(`/projects/${projectId}/tasks`, task),
  findAll: (projectId, params = {}) => httpClient.get(`/projects/${projectId}/tasks`, { params }),
  findById: (taskId) => httpClient.get(`/tasks/${taskId}`),
  update: (taskId, task) => httpClient.patch(`/tasks/${taskId}`, task),
  updateStatus: (taskId, status, version) => httpClient.patch(`/tasks/${taskId}/status`, { status, version }),
  updateAssignee: (taskId, assigneeId, version) => (
    httpClient.patch(`/tasks/${taskId}/assignee`, { assigneeId, version })
  ),
  watch: (taskId) => httpClient.post(`/tasks/${taskId}/watch`),
  unwatch: (taskId) => httpClient.delete(`/tasks/${taskId}/watch`),
  delete: (taskId) => httpClient.delete(`/tasks/${taskId}`),
}
