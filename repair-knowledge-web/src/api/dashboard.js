import request from './request'

export function getOverview() {
  return request({ url: '/dashboard/overview', method: 'get' })
}

export function getDeviceList(params) {
  return request({ url: '/device/list', method: 'get', params })
}

export function getDeviceDetail(id) {
  return request({ url: `/device/${id}`, method: 'get' })
}

export function createDevice(data) {
  return request({ url: '/device', method: 'post', data })
}

export function updateDevice(id, data) {
  return request({ url: `/device/${id}`, method: 'put', data })
}

export function deleteDevice(id) {
  return request({ url: `/device/${id}`, method: 'delete' })
}

export function refreshScores() {
  return request({ url: '/device/refresh-score', method: 'post' })
}
