import { useCallback, useEffect, useMemo, useState } from 'react'
import { authService } from '../services/authService'
import {
  clearSession,
  REFRESH_KEY,
  setRemember,
  storage,
  TOKEN_KEY,
  USER_KEY,
} from '../services/api'
import { ROLE_HOME } from '../constants'
import { AuthContext } from './auth'

const readStoredUser = () => {
  try {
    const raw = storage.get(USER_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(readStoredUser)
  const [token, setToken] = useState(() => storage.get(TOKEN_KEY))
  const [initialising, setInitialising] = useState(Boolean(storage.get(TOKEN_KEY)))

  useEffect(() => {
    if (!storage.get(TOKEN_KEY)) return
    let active = true
    authService
      .me()
      .then((profile) => {
        if (!active) return
        setUser(profile)
        storage.set(USER_KEY, JSON.stringify(profile))
      })
      .catch((err) => {
        if (!active) return
        // Only clear the session on an explicit 401 (token rejected by server).
        // Network errors (backend cold-starting on Render, timeout) must not
        // log the user out — fall back to the stored user profile instead.
        const status = err?.response?.status
        if (status === 401 || status === 403) {
          clearSession()
          setUser(null)
          setToken(null)
        }
        // else: keep the stored user; the app will retry on next navigation
      })
      .finally(() => {
        if (active) setInitialising(false)
      })
    return () => {
      active = false
    }
  }, [])

  const login = useCallback(async (username, password, remember = true) => {
    const data = await authService.login({ username, password })
    // The storage choice must be made before the token is written.
    setRemember(remember)
    storage.set(TOKEN_KEY, data.token)
    storage.set(REFRESH_KEY, data.refreshToken)
    storage.set(USER_KEY, JSON.stringify(data.user))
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
    storage.set(USER_KEY, JSON.stringify(profile))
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
