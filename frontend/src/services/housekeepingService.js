import api, { unwrap } from './api'

export const housekeepingService = {
  tasks: (params) => api.get('/housekeeping/tasks', { params }).then(unwrap),
  task: (id) => api.get(`/housekeeping/tasks/${id}`).then(unwrap),
  createTask: (payload) => api.post('/housekeeping/tasks', payload).then(unwrap),
  updateTask: (id, payload) => api.put(`/housekeeping/tasks/${id}`, payload).then(unwrap),
  startTask: (id) => api.post(`/housekeeping/tasks/${id}/start`).then(unwrap),
  completeTask: (id, notes) => api.post(`/housekeeping/tasks/${id}/complete`, { notes }).then(unwrap),
  staff: () => api.get('/housekeeping/staff').then(unwrap),
  awaitingCleaning: () => api.get('/housekeeping/rooms-awaiting-cleaning').then(unwrap),
  maintenance: (params) => api.get('/housekeeping/maintenance', { params }).then(unwrap),
  reportMaintenance: (payload) => api.post('/housekeeping/maintenance', payload).then(unwrap),
  updateMaintenance: (id, payload) => api.put(`/housekeeping/maintenance/${id}`, payload).then(unwrap),
}
