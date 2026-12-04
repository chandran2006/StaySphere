import api, { unwrap } from './api'

export const authService = {
  login: (payload) => api.post('/auth/login', payload).then(unwrap),
  me: () => api.get('/auth/me').then(unwrap),
  logout: () => api.post('/auth/logout').then(unwrap),
  changePassword: (payload) => api.put('/auth/password', payload).then(unwrap),
  register: (payload) => api.post('/auth/register', payload).then(unwrap),
  signup: (payload) => api.post('/auth/signup', payload).then(unwrap),
  refresh: (refreshToken) => api.post('/auth/refresh', { refreshToken }).then(unwrap),
  forgotPassword: (email) => api.post('/auth/forgot-password', { email }).then(unwrap),
  verifyResetToken: (token) =>
    api.get('/auth/reset-password/verify', { params: { token } }).then(unwrap),
  resetPassword: (payload) => api.post('/auth/reset-password', payload).then(unwrap),
}

export const userService = {
  list: (params) => api.get('/users', { params }).then(unwrap),
  setActive: (id, active) => api.patch(`/users/${id}/status`, { active }).then(unwrap),
  pending: (params) => api.get('/admin/users/pending', { params }).then(unwrap),
  approve: (id) => api.patch(`/admin/users/${id}/approve`).then(unwrap),
  reject: (id) => api.patch(`/admin/users/${id}/reject`).then(unwrap),
  setRole: (id, role) => api.patch(`/admin/users/${id}/role`, { role }).then(unwrap),
}
