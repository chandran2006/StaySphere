import api, { unwrap } from './api'

export const reportService = {
  occupancy: (params) => api.get('/reports/occupancy', { params }).then(unwrap),
  revenue: (params) => api.get('/reports/revenue', { params }).then(unwrap),
  bookings: (params) => api.get('/reports/bookings', { params }).then(unwrap),
  inventory: () => api.get('/reports/inventory').then(unwrap),
  housekeeping: (params) => api.get('/reports/housekeeping', { params }).then(unwrap),
  vendors: () => api.get('/reports/vendors').then(unwrap),
}

export const auditService = {
  list: (params) => api.get('/audit-logs', { params }).then(unwrap),
}
