import axios from 'axios'

export const TOKEN_KEY = 'ss_token'
export const REFRESH_KEY = 'ss_refresh'
export const USER_KEY = 'ss_user'
export const REMEMBER_KEY = 'ss_remember'

const baseURL = import.meta.env.VITE_API_BASE_URL || '/api'

/**
 * Session storage honours the "remember me" choice: a remembered session lives in
 * localStorage and survives a browser restart, an ordinary one lives in
 * sessionStorage and ends with the tab. Reads check both so a session restored in
 * either store keeps working, including in the refresh interceptor.
 */
export const storage = {
  get(key) {
    return localStorage.getItem(key) ?? sessionStorage.getItem(key)
  },
  set(key, value) {
    const remember = localStorage.getItem(REMEMBER_KEY) === 'true'
    const target = remember ? localStorage : sessionStorage
    const other = remember ? sessionStorage : localStorage
    other.removeItem(key)
    target.setItem(key, value)
  },
  remove(key) {
    localStorage.removeItem(key)
    sessionStorage.removeItem(key)
  },
}

export function setRemember(remember) {
  if (remember) {
    localStorage.setItem(REMEMBER_KEY, 'true')
  } else {
    localStorage.removeItem(REMEMBER_KEY)
  }
}

const api = axios.create({
  baseURL,
  timeout: 60000, // 60 s — Render free tier cold starts can take ~30 s
  headers: { 'Content-Type': 'application/json' },
})

api.interceptors.request.use((config) => {
  const token = storage.get(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

export function clearSession() {
  storage.remove(TOKEN_KEY)
  storage.remove(REFRESH_KEY)
  storage.remove(USER_KEY)
  if (window.location.pathname !== '/login') {
    window.location.assign('/login')
  }
}

let refreshRequest = null

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const { config, response } = error
    const isAuthCall =
      config?.url?.includes('/auth/login') ||
      config?.url?.includes('/auth/refresh') ||
      config?.url?.includes('/auth/signup')
    if (!response || response.status !== 401 || config?._retried || isAuthCall) {
      return Promise.reject(error)
    }
    const refreshToken = storage.get(REFRESH_KEY)
    if (!refreshToken) {
      clearSession()
      return Promise.reject(error)
    }
    try {
      refreshRequest = refreshRequest || axios.post(`${baseURL}/auth/refresh`, { refreshToken })
      const { data } = await refreshRequest
      refreshRequest = null
      storage.set(TOKEN_KEY, data.token)
      storage.set(USER_KEY, JSON.stringify(data.user))
      if (data.refreshToken) storage.set(REFRESH_KEY, data.refreshToken)
      config._retried = true
      config.headers.Authorization = `Bearer ${data.token}`
      return api(config)
    } catch (refreshError) {
      refreshRequest = null
      clearSession()
      return Promise.reject(refreshError)
    }
  },
)

export function apiMessage(error, fallback = 'Something went wrong. Please try again.') {
  if (!error) return fallback
  const data = error.response?.data
  if (data?.fieldErrors && Object.keys(data.fieldErrors).length) {
    return Object.entries(data.fieldErrors)
      .map(([field, message]) => `${field}: ${message}`)
      .join(', ')
  }
  return data?.message || data?.error || error.message || fallback
}

export const unwrap = (response) => response.data

export default api
