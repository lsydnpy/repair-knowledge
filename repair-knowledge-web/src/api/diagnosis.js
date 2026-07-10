import request from './request'

export function uploadDiagnosis(images, deviceModel) {
  const formData = new FormData()
  for (const img of images) {
    formData.append('images', img)
  }
  if (deviceModel) formData.append('deviceModel', deviceModel)
  return request({ url: '/diagnosis/upload', method: 'post', data: formData, headers: { 'Content-Type': 'multipart/form-data' }, timeout: 120000 })
}

export function getDiagnosisDetail(id) {
  return request({ url: `/diagnosis/${id}`, method: 'get' })
}

export function getDiagnosisHistory(page = 1, size = 10) {
  return request({ url: '/diagnosis/history', method: 'get', params: { page, size } })
}

// 二维码手机上传 - 会话管理
export function createUploadSession() {
  return request({ url: '/diagnosis/session/create', method: 'post' })
}

export function uploadMobilePhoto(sessionId, file) {
  const formData = new FormData()
  formData.append('image', file)
  return request({
    url: `/diagnosis/session/${sessionId}/upload`,
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function getSessionPhotos(sessionId) {
  return request({ url: `/diagnosis/session/${sessionId}/photos`, method: 'get' })
}
