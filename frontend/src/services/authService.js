import api, { unwrap } from './api'

export const authService = {
  login: (payload) => api.post('/auth/login', payload).then(unwrap),
  me: () => api.get('/auth/me').then(unwrap),
  logout: () => api.post('/auth/logout').then(unwrap),
  changePassword: (payload) => api.put('/auth/password', payload).then(unwrap),
  register: (payload) => api.post('/auth/register', payload).then(unwrap),
  refresh: (refreshToken) => api.post('/auth/refresh', { refreshToken }).then(unwrap),
}

export const userService = {
  list: (params) => api.get('/users', { params }).then(unwrap),
  setActive: (id, active) => api.patch(`/users/${id}/status`, { active }).then(unwrap),
}
