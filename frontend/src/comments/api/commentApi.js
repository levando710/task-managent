import { httpClient } from '../../api/httpClient'

export const commentApi = {
  findAll: (taskId) => httpClient.get(`/tasks/${taskId}/comments`),
  create: (taskId, content) => httpClient.post(`/tasks/${taskId}/comments`, { content }),
  reply: (commentId, content) => httpClient.post(`/comments/${commentId}/replies`, { content }),
  update: (commentId, content) => httpClient.patch(`/comments/${commentId}`, { content }),
  delete: (commentId) => httpClient.delete(`/comments/${commentId}`),
}
