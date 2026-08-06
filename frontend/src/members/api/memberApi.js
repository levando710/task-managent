import { httpClient } from '../../api/httpClient'

export const memberApi = {
  findAll: (projectId) => httpClient.get(`/projects/${projectId}/members`),
  add: (projectId, member) => httpClient.post(`/projects/${projectId}/members`, member),
  changeRole: (projectId, userId, role) => (
    httpClient.patch(`/projects/${projectId}/members/${userId}/role`, { role })
  ),
  remove: (projectId, userId) => httpClient.delete(`/projects/${projectId}/members/${userId}`),
}
