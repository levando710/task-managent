import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  refreshAccessToken,
  setAccessToken,
  setSessionExpiredHandler,
} from '../../api/httpClient'
import { authApi } from '../api/authApi'
import { getUserFromToken } from '../utils/token'
import { AuthContext } from './AuthContext'

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [isRestoring, setIsRestoring] = useState(true)

  const acceptSession = useCallback((token) => {
    setAccessToken(token)
    setUser(getUserFromToken(token))
  }, [])

  const clearSession = useCallback(() => {
    setAccessToken(null)
    setUser(null)
  }, [])

  useEffect(() => {
    // Đồng bộ trạng thái xác thực của React khi interceptor phát hiện phiên đã hết hạn.
    setSessionExpiredHandler(clearSession)
    return () => setSessionExpiredHandler(() => {})
  }, [clearSession])

  useEffect(() => {
    let active = true

    // HttpOnly cookie là nguồn duy nhất để khôi phục phiên sau khi tải lại ứng dụng.
    refreshAccessToken()
      .then((token) => {
        if (active) acceptSession(token)
      })
      .catch(() => {
        if (active) clearSession()
      })
      .finally(() => {
        if (active) setIsRestoring(false)
      })

    return () => {
      // Ngăn effect cũ của StrictMode cập nhật state sau khi đã cleanup.
      active = false
    }
  }, [acceptSession, clearSession])

  const login = useCallback(
    async (credentials) => {
      const { data } = await authApi.login(credentials)
      acceptSession(data.accessToken)
      return data
    },
    [acceptSession],
  )

  const register = useCallback(
    async (credentials) => {
      const { data } = await authApi.register(credentials)
      acceptSession(data.accessToken)
      return data
    },
    [acceptSession],
  )

  const logout = useCallback(async () => {
    try {
      await authApi.logout()
    } finally {
      // Trạng thái xác thực cục bộ luôn phải được xóa kể cả khi cookie đã không còn hợp lệ.
      clearSession()
    }
  }, [clearSession])

  const value = useMemo(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      isRestoring,
      login,
      register,
      logout,
    }),
    [isRestoring, login, logout, register, user],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
