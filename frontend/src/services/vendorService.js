import api, { unwrap } from './api'

export const vendorService = {
  list: (params) => api.get('/vendors', { params }).then(unwrap),
  active: () => api.get('/vendors/active').then(unwrap),
  get: (id) => api.get(`/vendors/${id}`).then(unwrap),
  create: (payload) => api.post('/vendors', payload).then(unwrap),
  update: (id, payload) => api.put(`/vendors/${id}`, payload).then(unwrap),
  setStatus: (id, status) => api.patch(`/vendors/${id}/status`, { status }).then(unwrap),
  purchaseOrders: (id) => api.get(`/vendors/${id}/purchase-orders`).then(unwrap),
}
