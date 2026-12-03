import axios from 'axios'

export const TOKEN_KEY = 'ss_token'
export const REFRESH_KEY = 'ss_refresh'
export const USER_KEY = 'ss_user'

const baseURL = import.meta.env.VITE_API_BASE_URL || '/api'

const api = axios.create({
  baseURL,
  timeout: 60000, // 60 s — Render free tier cold starts can take ~30 s
  headers: { 'Content-Type': 'application/json' },
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(REFRESH_KEY)
  localStorage.removeItem(USER_KEY)
  if (window.location.pathname !== '/login') {
    window.location.assign('/login')
  }
}

let refreshRequest = null

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const { config, response } = error
    const isAuthCall = config?.url?.includes('/auth/login') || config?.url?.includes('/auth/refresh')
    if (!response || response.status !== 401 || config?._retried || isAuthCall) {
      return Promise.reject(error)
    }
    const refreshToken = localStorage.getItem(REFRESH_KEY)
    if (!refreshToken) {
      clearSession()
      return Promise.reject(error)
    }
    try {
      refreshRequest = refreshRequest || axios.post(`${baseURL}/auth/refresh`, { refreshToken })
      const { data } = await refreshRequest
      refreshRequest = null
      localStorage.setItem(TOKEN_KEY, data.token)
      localStorage.setItem(USER_KEY, JSON.stringify(data.user))
      if (data.refreshToken) localStorage.setItem(REFRESH_KEY, data.refreshToken)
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
