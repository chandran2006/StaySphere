import api, { unwrap } from './api'

export const dashboardService = {
  admin: () => api.get('/dashboard/admin').then(unwrap),
  reception: () => api.get('/dashboard/reception').then(unwrap),
  housekeeping: () => api.get('/dashboard/housekeeping').then(unwrap),
  purchase: () => api.get('/dashboard/purchase').then(unwrap),
}
