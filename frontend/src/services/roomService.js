import api, { unwrap } from './api'

export const roomService = {
  list: (params) => api.get('/rooms', { params }).then(unwrap),
  get: (id) => api.get(`/rooms/${id}`).then(unwrap),
  create: (payload) => api.post('/rooms', payload).then(unwrap),
  update: (id, payload) => api.put(`/rooms/${id}`, payload).then(unwrap),
  setStatus: (id, status) => api.patch(`/rooms/${id}/status`, { status }).then(unwrap),
  availability: (params) => api.get('/rooms/availability', { params }).then(unwrap),
  types: () => api.get('/rooms/types').then(unwrap),
  summary: () => api.get('/rooms/summary').then(unwrap),
}
