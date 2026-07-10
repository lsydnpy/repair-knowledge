import request from './request'

export function getProcessList(params) {
  return request({ url: '/workflow/process/list', method: 'get', params, silent: true })
}

export function getProcess(params) {
  return request({ url: '/workflow/process', method: 'get', params, silent: true })
}

export function createRecord(data) {
  return request({ url: '/workflow/record', method: 'post', data, silent: true })
}

export function confirmStep(recordId, data) {
  return request({ url: `/workflow/record/${recordId}/confirm`, method: 'post', data, silent: true })
}

export function abortRecord(recordId, data) {
  return request({ url: `/workflow/record/${recordId}/abort`, method: 'post', data, silent: true })
}

export function getMyRecords(params) {
  return request({ url: '/workflow/record/my', method: 'get', params, silent: true })
}

export function getRecordDetail(id) {
  return request({ url: `/workflow/record/${id}`, method: 'get', silent: true })
}

export function getProcessDetail(id) {
  return request({ url: `/workflow/process/${id}`, method: 'get', silent: true })
}

export function createProcess(data) {
  return request({ url: '/workflow/process', method: 'post', data, silent: true })
}

export function updateProcess(id, data) {
  return request({ url: `/workflow/process/${id}`, method: 'put', data, silent: true })
}

export function deleteProcess(id) {
  return request({ url: `/workflow/process/${id}`, method: 'delete', silent: true })
}
