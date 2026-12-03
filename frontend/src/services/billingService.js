import api, { unwrap } from './api'

export const billingService = {
  list: (params) => api.get('/bills', { params }).then(unwrap),
  get: (id) => api.get(`/bills/${id}`).then(unwrap),
  create: (payload) => api.post('/bills', payload).then(unwrap),
  invoice: (id) => api.get(`/bills/${id}/invoice`).then(unwrap),
  payments: (id) => api.get(`/bills/${id}/payments`).then(unwrap),
  addPayment: (id, payload) => api.post(`/bills/${id}/payments`, payload).then(unwrap),
}
