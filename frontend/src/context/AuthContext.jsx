import { useCallback, useEffect, useMemo, useState } from 'react'
import { authService } from '../services/authService'
import { clearSession, REFRESH_KEY, TOKEN_KEY, USER_KEY } from '../services/api'
import { ROLE_HOME } from '../constants'
import { AuthContext } from './auth'

const readStoredUser = () => {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(readStoredUser)
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY))
  const [initialising, setInitialising] = useState(Boolean(localStorage.getItem(TOKEN_KEY)))

  useEffect(() => {
    if (!localStorage.getItem(TOKEN_KEY)) return
    let active = true
    authService
      .me()
      .then((profile) => {
        if (!active) return
        setUser(profile)
        localStorage.setItem(USER_KEY, JSON.stringify(profile))
      })
      .catch(() => {
        if (!active) return
        clearSession()
        setUser(null)
        setToken(null)
      })
      .finally(() => {
        if (active) setInitialising(false)
      })
    return () => {
      active = false
    }
  }, [])

  const login = useCallback(async (username, password) => {
    const data = await authService.login({ username, password })
    localStorage.setItem(TOKEN_KEY, data.token)
    localStorage.setItem(REFRESH_KEY, data.refreshToken)
    localStorage.setItem(USER_KEY, JSON.stringify(data.user))
    setToken(data.token)
    setUser(data.user)
    return data.user
  }, [])

  const logout = useCallback(async () => {
    try {
      await authService.logout()
    } catch {
      // Signing out locally must succeed even when the audit call fails.
    }
    clearSession()
    setUser(null)
    setToken(null)
  }, [])

  const refreshProfile = useCallback(async () => {
    const profile = await authService.me()
    setUser(profile)
    localStorage.setItem(USER_KEY, JSON.stringify(profile))
    return profile
  }, [])

  const roles = useMemo(() => user?.roles || [], [user])
  const primaryRole = roles[0] || null

  const hasRole = useCallback((...allowed) => {
    if (!allowed || allowed.length === 0) return true
    return roles.some((role) => allowed.includes(role))
  }, [roles])

  const value = useMemo(
    () => ({
      user,
      token,
      roles,
      primaryRole,
      initialising,
      isAuthenticated: Boolean(token && user),
      login,
      logout,
      refreshProfile,
      hasRole,
      homePath: primaryRole ? ROLE_HOME[primaryRole] || '/login' : '/login',
    }),
    [user, token, roles, primaryRole, initialising, login, logout, refreshProfile, hasRole],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
