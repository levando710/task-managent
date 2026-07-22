import { httpClient } from '../../api/httpClient'

export const authApi = {
  register: (credentials) => httpClient.post('/auth/register', credentials),
  login: (credentials) => httpClient.post('/auth/login', credentials),
  logout: () => httpClient.post('/auth/logout'),
}
