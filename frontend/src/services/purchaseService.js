import api, { unwrap } from './api'

export const purchaseService = {
  list: (params) => api.get('/purchase-orders', { params }).then(unwrap),
  get: (id) => api.get(`/purchase-orders/${id}`).then(unwrap),
  create: (payload) => api.post('/purchase-orders', payload).then(unwrap),
  submit: (id) => api.post(`/purchase-orders/${id}/submit`).then(unwrap),
  approve: (id) => api.post(`/purchase-orders/${id}/approve`).then(unwrap),
  order: (id) => api.post(`/purchase-orders/${id}/order`).then(unwrap),
  receive: (id, payload) => api.post(`/purchase-orders/${id}/receive`, payload).then(unwrap),
  cancel: (id) => api.post(`/purchase-orders/${id}/cancel`).then(unwrap),
}
