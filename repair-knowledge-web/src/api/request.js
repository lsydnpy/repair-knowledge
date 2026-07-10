import axios from 'axios'
import { ElMessage } from 'element-plus'
import { getToken, removeToken } from '@/utils/auth'
import { useUserStore } from '@/stores/user'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' }
})

request.interceptors.request.use(config => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  response => {
    const res = response.data
    if (res.code !== 200) {
      if (!response.config.silent) {
        ElMessage.error(res.message || '请求失败')
      }
      return Promise.reject(new Error(res.message))
    }
    return res
  },
  error => {
    const userStore = useUserStore()

    // 网络错误/后端未连接：不受 silent 控制，始终提示
    if (!error.response) {
      ElMessage.error('服务端未连接，请检查后端服务是否启动')
      removeToken()
      userStore.logout()
      window.location.href = '/login'
      return Promise.reject(error)
    }

    // 代理返回 500（后端未启动），Vite 代理返回 text/plain 而非 JSON
    // 此时 response.data 不是 { code, message } 格式
    const contentType = error.response.headers?.['content-type'] || ''
    if (error.response.status === 500 && contentType.includes('text/plain')) {
      ElMessage.error('服务端未连接，请检查后端服务是否启动')
      removeToken()
      userStore.logout()
      window.location.href = '/login'
      return Promise.reject(error)
    }

    // 静默请求不弹全局错误
    if (error.config?.silent) {
      return Promise.reject(error)
    }

    if (error.response?.status === 401) {
      removeToken()
      userStore.logout()
      ElMessage.warning('登录已过期，请重新登录')
      window.location.href = '/login'
      return Promise.reject(error)
    }

    ElMessage.error(error.message || '网络错误')
    return Promise.reject(error)
  }
)

export default request
