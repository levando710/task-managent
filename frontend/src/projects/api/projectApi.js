import { httpClient } from '../../api/httpClient'

export const projectApi = {
  create: (project) => httpClient.post('/projects', project),
  findMine: () => httpClient.get('/projects'),
  findById: (projectId) => httpClient.get(`/projects/${projectId}`),
  update: (projectId, project) => httpClient.patch(`/projects/${projectId}`, project),
  delete: (projectId) => httpClient.delete(`/projects/${projectId}`),
}
