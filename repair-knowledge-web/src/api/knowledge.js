import request from './request'
import { ElMessage } from 'element-plus'

export function searchKnowledge(params) {
  return request({
    url: '/search/keyword',
    method: 'get',
    silent: true,
    params: {
      keyword: params.keyword,
      deviceModel: params.deviceType || undefined,
      page: params.page || 1,
      size: params.pageSize || 10
    }
  })
}

export function getKnowledgeDetail(id) {
  return request({ url: `/knowledge/${id}`, method: 'get', silent: true })
}

export function getHotKeywords() {
  return request({ url: '/knowledge/hot-keywords', method: 'get', silent: true })
}

export function buildFileDownloadUrl(filePath) {
  if (!filePath) return ''
  if (/^https?:\/\//i.test(filePath) || filePath.startsWith('/api/')) return filePath
  return `/api/file/download/${filePath}`
}

export function buildFilePreviewUrl(filePath) {
  if (!filePath) return ''
  if (/^https?:\/\//i.test(filePath) || filePath.startsWith('/api/')) return filePath.replace('/download/', '/preview/')
  return `/api/file/preview/${filePath}`
}

export function downloadKnowledgeFile(filePath, fileName = '文档') {
  const url = buildFileDownloadUrl(filePath)
  if (!url) {
    return Promise.reject(new Error('文件地址不存在'))
  }
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  link.target = '_blank'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  ElMessage.success('已开始下载')
  return Promise.resolve({ code: 200, message: '下载已触发' })
}

export function getDevices() {
  return request({ url: '/device/types', method: 'get', silent: true })
}

export function getCategories() {
  return [
    { value: '', label: '全部分类' },
    { value: 'manual', label: '维修手册' },
    { value: 'case', label: '检修案例' },
    { value: 'spec', label: '技术规范' },
    { value: 'other', label: '其他' }
  ]
}

export function caseAnalyze(data) {
  return request({
    url: '/knowledge/case-analyze',
    method: 'post',
    data
  })
}
