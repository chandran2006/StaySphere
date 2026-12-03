import api, { unwrap } from './api'

export const guestService = {
  list: (params) => api.get('/guests', { params }).then(unwrap),
  get: (id) => api.get(`/guests/${id}`).then(unwrap),
  profile: (id) => api.get(`/guests/${id}/profile`).then(unwrap),
  create: (payload) => api.post('/guests', payload).then(unwrap),
  update: (id, payload) => api.put(`/guests/${id}`, payload).then(unwrap),
  deactivate: (id) => api.delete(`/guests/${id}`).then(unwrap),
  bookings: (id) => api.get(`/guests/${id}/bookings`).then(unwrap),
  bills: (id) => api.get(`/guests/${id}/bills`).then(unwrap),
}
