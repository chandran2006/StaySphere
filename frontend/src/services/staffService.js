import api, { unwrap } from './api'

export const staffService = {
  list: (params) => api.get('/staff', { params }).then(unwrap),
  active: () => api.get('/staff/active').then(unwrap),
  get: (id) => api.get(`/staff/${id}`).then(unwrap),
  create: (payload) => api.post('/staff', payload).then(unwrap),
  update: (id, payload) => api.put(`/staff/${id}`, payload).then(unwrap),
}
