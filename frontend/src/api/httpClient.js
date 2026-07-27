import axios from 'axios'
import { HttpStatus } from './httpStatus'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api/v1'

// Access token chỉ tồn tại trong bộ nhớ của module, không được lưu vào browser storage.
let accessToken = null
let refreshPromise = null
let onSessionExpired = () => {}

export const httpClient = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: { 'Content-Type': 'application/json' },
})

// Client riêng giúp request refresh không đi vào vòng lặp của interceptor xử lý lỗi 401.
const refreshClient = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: { 'Content-Type': 'application/json' },
})

export function setAccessToken(token) {
  accessToken = token
}

export function hasAccessToken() {
  return Boolean(accessToken)
}

export function setSessionExpiredHandler(handler) {
  onSessionExpired = handler
}

export function refreshAccessToken() {
  // Các lỗi 401 đồng thời dùng chung một request rotation vì refresh token chỉ được dùng một lần.
  if (!refreshPromise) {
    refreshPromise = refreshClient
      .post('/auth/refresh')
      .then(({ data }) => {
        setAccessToken(data.accessToken)
        return data.accessToken
      })
      .finally(() => {
        refreshPromise = null
      })
  }

  return refreshPromise
}

httpClient.interceptors.request.use((config) => {
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`
  }
  return config
})

httpClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const request = error.config
    const isAuthRequest = request?.url?.startsWith('/auth/')

    // Lỗi từ Auth API được trả trực tiếp, còn request được bảo vệ chỉ được thử lại một lần.
    if (
      error.response?.status !== HttpStatus.UNAUTHORIZED ||
      request?._retried ||
      isAuthRequest
    ) {
      return Promise.reject(error)
    }

    request._retried = true
    try {
      const token = await refreshAccessToken()
      request.headers.Authorization = `Bearer ${token}`
      return httpClient(request)
    } catch (refreshError) {
      setAccessToken(null)
      onSessionExpired()
      return Promise.reject(refreshError)
    }
  },
)
