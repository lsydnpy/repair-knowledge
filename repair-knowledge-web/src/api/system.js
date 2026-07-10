import request from './request'

export function getDashboard() {
  return request({ url: '/system/dashboard', method: 'get', silent: true })
}

export function getOperationLogs(params) {
  return request({ url: '/system/log', method: 'get', params, silent: true })
}

export function getUsers(params) {
  return request({ url: '/user/list', method: 'get', params: { ...params, size: params.pageSize, pageSize: undefined }, silent: true })
}

export function updateUserStatus(id, status) {
  return request({ url: `/user/${id}/status`, method: 'put', data: { status }, silent: true })
}

export function deleteUser(id) {
  return request({ url: `/user/${id}`, method: 'delete', silent: true })
}

export function createAdmin(data) {
  return request({ url: '/user', method: 'post', data, silent: true })
}

export function getDevices(params) {
  return request({ url: '/device/list', method: 'get', params: { ...params, size: params.pageSize, pageSize: undefined }, silent: true })
}

export function createDevice(data) {
  return request({ url: '/device', method: 'post', data, silent: true })
}

export function updateDevice(id, data) {
  return request({ url: `/device/${id}`, method: 'put', data, silent: true })
}

export function deleteDevice(id) {
  return request({ url: `/device/${id}`, method: 'delete', silent: true })
}

// ===== 系统配置 =====

export function getSystemConfig() {
  return request({ url: '/system/config', method: 'get', silent: true })
}

export function updateSystemConfig(data) {
  return request({ url: '/system/config', method: 'put', data, silent: true })
}

// ===== 反馈查看 =====

export function getFeedbackList(params) {
  return request({ url: '/feedback/list', method: 'get', params, silent: true })
}
