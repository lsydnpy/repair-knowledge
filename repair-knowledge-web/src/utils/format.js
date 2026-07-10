export function formatDate(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  const h = String(date.getHours()).padStart(2, '0')
  const min = String(date.getMinutes()).padStart(2, '0')
  return `${y}-${m}-${d} ${h}:${min}`
}

export function formatFileSize(bytes) {
  if (bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

export function formatRole(role) {
  return role === 1 ? '管理员' : '普通用户'
}

export function formatAuditStatus(status) {
  const map = { 0: '待审核', 1: '已通过', 2: '已拒绝' }
  return map[status] || '未知'
}

export function formatRepairLevel(level) {
  const map = { regular: '日常检修', overhaul: '大修', emergency: '应急检修' }
  return map[level] || level
}

export function formatFaultCategory(cat) {
  const map = { mechanical: '机械故障', electrical: '电气故障', software: '软件故障', other: '其他' }
  return map[cat] || cat
}
