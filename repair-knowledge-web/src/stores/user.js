import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { loginApi, registerApi, getProfileApi } from '@/api/user'
import { setToken, removeToken, getToken } from '@/utils/auth'
import { useThemeStore } from './theme'

/** 角色常量：与后端 RoleEnum 对齐 */
export const ROLE = { ADMIN: 0, SUPERVISOR: 1, WORKER: 2 }
export const ROLE_NAMES = { [ROLE.ADMIN]: '管理员', [ROLE.SUPERVISOR]: '班组长', [ROLE.WORKER]: '检修员' }

export const useUserStore = defineStore('user', () => {
  const token = ref(getToken() || '')
  const userInfo = ref(null)

  const isLoggedIn = computed(() => !!token.value)

  /** 管理员: role===0，可访问所有功能 */
  const isAdmin = computed(() => userInfo.value?.role === ROLE.ADMIN)

  /** 班组长: role===1，可审核案例、管理流程 */
  const isSupervisor = computed(() => userInfo.value?.role === ROLE.SUPERVISOR)

  /** 检修员: role===2，基础检索+上传+作业 */
  const isWorker = computed(() => userInfo.value?.role === ROLE.WORKER)

  /** 能否审核（管理员或班组长） */
  const canAudit = computed(() => userInfo.value?.role === ROLE.ADMIN || userInfo.value?.role === ROLE.SUPERVISOR)

  /** 角色中文名称 */
  const roleName = computed(() => ROLE_NAMES[userInfo.value?.role] || '普通用户')

  function setUserInfo(info) {
    userInfo.value = info ? { ...info } : null
    if (info?.avatar) {
      localStorage.setItem('user_avatar', info.avatar)
    } else {
      localStorage.removeItem('user_avatar')
    }
    if (info?.id) {
      localStorage.setItem('user_id', String(info.id))
    } else {
      localStorage.removeItem('user_id')
    }
    if (info?.loginTime) {
      localStorage.setItem('user_login_time', info.loginTime)
    } else {
      localStorage.removeItem('user_login_time')
    }
    if (info?.theme) {
      const themeStore = useThemeStore()
      themeStore.syncFromUserProfile(info.theme)
    }
  }

  async function login(loginForm) {
    const res = await loginApi(loginForm)
    token.value = res.data.token
    setUserInfo(res.data.userInfo)
    setToken(res.data.token)
    return res.data
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    removeToken()
    localStorage.removeItem('user_avatar')
    localStorage.removeItem('user_id')
    localStorage.removeItem('user_login_time')
  }

  async function getProfile(force = false) {
    if (userInfo.value && !force) return userInfo.value
    try {
      const res = await getProfileApi()
      setUserInfo(res.data)
      return res.data
    } catch {
      return userInfo.value
    }
  }

  function getLoginTime() {
    return userInfo.value?.loginTime || localStorage.getItem('user_login_time') || ''
  }

  async function register(registerForm) {
    return await registerApi(registerForm)
  }

  return { token, userInfo, isLoggedIn, isAdmin, isSupervisor, isWorker, canAudit, roleName, login, logout, getProfile, register, setUserInfo, getLoginTime }
})
