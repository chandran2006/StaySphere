import api, { unwrap } from './api'

export const bookingService = {
  list: (params) => api.get('/bookings', { params }).then(unwrap),
  get: (id) => api.get(`/bookings/${id}`).then(unwrap),
  create: (payload) => api.post('/bookings', payload).then(unwrap),
  modify: (id, payload) => api.put(`/bookings/${id}`, payload).then(unwrap),
  cancel: (id, reason) => api.post(`/bookings/${id}/cancel`, { reason }).then(unwrap),
  calendar: (params) => api.get('/bookings/calendar', { params }).then(unwrap),
  quote: (params) => api.get('/bookings/quote', { params }).then(unwrap),
}

export const frontDeskService = {
  checkIn: (payload) => api.post('/check-ins', payload).then(unwrap),
  checkIns: (params) => api.get('/check-ins', { params }).then(unwrap),
  checkOut: (payload) => api.post('/check-outs', payload).then(unwrap),
  checkOuts: () => api.get('/check-outs').then(unwrap),
}
