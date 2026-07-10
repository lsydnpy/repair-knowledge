import request from './request'

export function loginApi(data) {
  return request({ url: '/auth/login', method: 'post', data, silent: true })
}

export function registerApi(data) {
  return request({ url: '/auth/register', method: 'post', data })
}

export function getProfileApi() {
  return request({ url: '/user/info', method: 'get', silent: true })
}

export function updateProfileApi(data) {
  return request({ url: '/user/profile', method: 'put', data, silent: true })
}

export function updatePasswordApi(data) {
  return request({ url: '/user/password', method: 'put', data, silent: true })
}

export function uploadFileApi(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({ url: '/file/upload', method: 'post', data: formData, headers: { 'Content-Type': 'multipart/form-data' }, silent: true })
}

export function getUserListApi(params) {
  return request({ url: '/user/list', method: 'get', params })
}

export function updateUserStatusApi(id, status) {
  return request({ url: `/user/${id}/status`, method: 'put', data: { status } })
}
