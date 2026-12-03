import api, { unwrap } from './api'

export const inventoryService = {
  amenities: (params) => api.get('/amenities', { params }).then(unwrap),
  amenity: (id) => api.get(`/amenities/${id}`).then(unwrap),
  createAmenity: (payload) => api.post('/amenities', payload).then(unwrap),
  updateAmenity: (id, payload) => api.put(`/amenities/${id}`, payload).then(unwrap),
  lowStock: () => api.get('/amenities/low-stock').then(unwrap),
  stockIn: (payload) => api.post('/inventory/stock-in', payload).then(unwrap),
  stockOut: (payload) => api.post('/inventory/stock-out', payload).then(unwrap),
  transactions: (params) => api.get('/inventory/transactions', { params }).then(unwrap),
}
