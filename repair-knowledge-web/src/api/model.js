import request from './request'

export function getModelList() {
  return request({ url: '/model/list', method: 'get', silent: true })
}

export function getModelDetail(id) {
  return request({ url: `/model/${id}`, method: 'get', silent: true })
}

export function createModel(data) {
  return request({ url: '/model', method: 'post', data, silent: true })
}

export function updateModel(id, data) {
  return request({ url: `/model/${id}`, method: 'put', data, silent: true })
}

export function deleteModel(id) {
  return request({ url: `/model/${id}`, method: 'delete', silent: true })
}

export function setDefaultModel(id) {
  return request({ url: `/model/${id}/default`, method: 'put', silent: true })
}

export function toggleModelEnabled(id) {
  return request({ url: `/model/${id}/toggle-enabled`, method: 'put', silent: true })
}
