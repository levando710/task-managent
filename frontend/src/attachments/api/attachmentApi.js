import { httpClient } from '../../api/httpClient'

export const attachmentApi = {
  findAll: (taskId) => httpClient.get(`/tasks/${taskId}/attachments`),
  upload: (taskId, file) => {
    const formData = new FormData()
    formData.append('file', file)
    return httpClient.post(`/tasks/${taskId}/attachments`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },
  download: (attachmentId) => (
    httpClient.get(`/attachments/${attachmentId}/download`, { responseType: 'blob' })
  ),
  delete: (attachmentId) => httpClient.delete(`/attachments/${attachmentId}`),
}
