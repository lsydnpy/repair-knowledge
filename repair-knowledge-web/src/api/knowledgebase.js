import request from './request'

export function uploadCase(caseData) {
  const body = {
    title: caseData.title,
    deviceModel: caseData.deviceModel,
    faultType: caseData.deviceType || caseData.faultCategory || '',
    faultDesc: caseData.faultDescription || '',
    causeAnalysis: caseData.faultAnalysis || '',
    solution: caseData.solution || '',
    experience: '',
    images: []
  }
  return request({ url: '/case', method: 'post', data: body })
}

export function getMyCases(params) {
  const currentUserId = localStorage.getItem('user_id')
  const backendParams = { ...params, createBy: currentUserId || undefined }
  if (params?.auditStatus !== undefined && params?.auditStatus !== '') {
    backendParams.status = params.auditStatus
    delete backendParams.auditStatus
  }
  return request({ url: '/case/list', method: 'get', params: backendParams })
}

export function getCaseDetail(id) {
  return request({ url: `/case/${id}`, method: 'get' })
}

export function knowledgeBaseList(params) {
  return request({ url: '/knowledge/list', method: 'get', params: { ...params, size: params.pageSize, pageSize: undefined } })
}

export function deleteKnowledgeBase(id) {
  return request({ url: `/knowledge/${id}`, method: 'delete' })
}

export function deleteCase(id) {
  return request({ url: `/case/${id}`, method: 'delete' })
}

export function createKnowledge(data) {
  return request({ url: '/knowledge', method: 'post', data })
}

export function updateKnowledge(id, data) {
  return request({ url: `/knowledge/${id}`, method: 'put', data })
}

export function getAuditList(params) {
  return request({ url: '/case/list', method: 'get', params: { ...params, status: params.status || 1 } })
}

export function submitAudit(data) {
  const action = data.action === 1 ? 'approve' : 'reject'
  return request({ url: `/case/${data.caseId}/review`, method: 'put', data: { action, reviewComment: data.remark } })
}

// AI 审核
export function getAiReview(caseId) {
  return request({ url: `/case/${caseId}/ai-review`, method: 'get' })
}

export function respondAiReview(caseId, data) {
  return request({ url: `/case/${caseId}/ai-review/respond`, method: 'put', data })
}

export function exportPlanPdf(planId) {
  return request({ url: `/plan/${planId}/export`, method: 'get', responseType: 'blob' })
}
