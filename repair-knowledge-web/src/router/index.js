import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'

import MainLayout from '@/layouts/MainLayout.vue'
import AdminLayout from '@/layouts/AdminLayout.vue'

/**
 * 路由 role meta 含义（与后端 RoleEnum 对齐）：
 *   'admin'      — 仅管理员 (role===0)
 *   'supervisor' — 管理员+班组长 (role===0 或 role===1)
 *   undefined    — 所有已登录用户
 */

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/Login.vue'),
    meta: { title: '登录', guest: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/login/Register.vue'),
    meta: { title: '注册', guest: true }
  },

  {
    path: '/',
    component: MainLayout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'HealthDashboard',
        component: () => import('@/views/dashboard/HealthDashboard.vue'),
        meta: { title: '健康仪表盘', icon: 'DataBoard' }
      },
      {
        path: 'device/:id',
        name: 'DeviceDetail',
        component: () => import('@/views/dashboard/DeviceDetail.vue'),
        meta: { title: '设备详情', hidden: true }
      },
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/dashboard/Dashboard.vue'),
        meta: { title: '首页', icon: 'HomeFilled' }
      },
      {
        path: 'knowledge/search',
        name: 'KnowledgeSearch',
        component: () => import('@/views/knowledge/Search.vue'),
        meta: { title: '知识检索', icon: 'Search' }
      },
      {
        path: 'knowledge/detail/:id',
        name: 'KnowledgeDetail',
        component: () => import('@/views/knowledge/Detail.vue'),
        meta: { title: '知识详情', hidden: true }
      },
      {
        path: 'search/history',
        name: 'SearchHistory',
        component: () => import('@/views/knowledge/SearchHistory.vue'),
        meta: { title: '检索历史', hidden: true }
      },
      {
        path: 'workflow/process',
        name: 'WorkflowProcess',
        component: () => import('@/views/workflow/Process.vue'),
        meta: { title: '标准化作业', icon: 'List' }
      },
      {
        path: 'generate',
        name: 'WorkflowGenerate',
        component: () => import('@/views/workflow/PlanGenerate.vue'),
        meta: { title: '生成方案', hidden: true }
      },
      {
        path: 'process/:id',
        name: 'WorkflowProcessDetail',
        component: () => import('@/views/workflow/PlanDetail.vue'),
        meta: { title: '方案详情', hidden: true }
      },
      {
        path: 'workflow/record',
        name: 'WorkflowRecord',
        component: () => import('@/views/workflow/Record.vue'),
        meta: { title: '检修记录', icon: 'Document' }
      },
      {
        path: 'ai/chat',
        name: 'AiChat',
        component: () => import('@/views/ai/AiChat.vue'),
        meta: { title: 'AI检修助手', icon: 'Promotion' }
      },
      {
        path: 'workflow/record/:id',
        name: 'WorkflowRecordDetail',
        component: () => import('@/views/workflow/RecordDetail.vue'),
        meta: { title: '记录详情', hidden: true }
      },
      {
        path: 'knowledgebase/upload',
        name: 'CaseUpload',
        component: () => import('@/views/knowledgebase/CaseUpload.vue'),
        meta: { title: '上传案例', icon: 'Upload' }
      },
      {
        path: 'knowledgebase/my-cases',
        name: 'MyCases',
        component: () => import('@/views/knowledgebase/CaseList.vue'),
        meta: { title: '我的案例', icon: 'Folder' }
      },
      {
        path: 'knowledgebase/case/:id',
        name: 'CaseDetail',
        component: () => import('@/views/knowledgebase/CaseDetail.vue'),
        meta: { title: '案例详情', hidden: true }
      },
      {
        path: 'case/:id/edit',
        name: 'CaseEdit',
        component: () => import('@/views/knowledgebase/CaseUpload.vue'),
        meta: { title: '编辑案例', hidden: true }
      },
      {
        path: 'user/profile',
        name: 'UserProfile',
        component: () => import('@/views/user/Profile.vue'),
        meta: { title: '个人信息', hidden: true }
      }
    ]
  },
  {
    path: '/admin',
    component: AdminLayout,
    meta: { role: 'supervisor' },
    children: [
      {
        path: 'dashboard',
        name: 'AdminDashboard',
        component: () => import('@/views/admin/Dashboard.vue'),
        meta: { title: '控制台', icon: 'Odometer', role: 'admin' }
      },
      {
        path: 'ai/chat',
        name: 'AdminAiChat',
        component: () => import('@/views/ai/AiChat.vue'),
        meta: { title: 'AI助手', icon: 'Promotion', role: 'supervisor' }
      },
      {
        path: 'users',
        name: 'UserManage',
        component: () => import('@/views/admin/UserManage.vue'),
        meta: { title: '用户管理', icon: 'User', role: 'admin' }
      },
      {
        path: 'devices',
        name: 'DeviceManage',
        component: () => import('@/views/admin/DeviceManage.vue'),
        meta: { title: '设备管理', icon: 'Monitor', role: 'admin' }
      },
      {
        path: 'knowledge',
        name: 'KnowledgeManage',
        component: () => import('@/views/admin/KnowledgeManage.vue'),
        meta: { title: '知识库管理', icon: 'Notebook', role: 'supervisor' }
      },
      {
        path: 'processes',
        name: 'ProcessManage',
        component: () => import('@/views/admin/ProcessManage.vue'),
        meta: { title: '流程管理', icon: 'Operation', role: 'supervisor' }
      },
      {
        path: 'corrections',
        name: 'Corrections',
        component: () => import('@/views/admin/Corrections.vue'),
        meta: { title: 'AI修正记录', icon: 'Edit', role: 'supervisor' }
      },
      {
        path: 'audit',
        name: 'AuditManage',
        component: () => import('@/views/admin/AuditManage.vue'),
        meta: { title: '审核管理', icon: 'CircleCheck', role: 'supervisor' }
      },
      {
        path: 'audit/:id',
        name: 'AuditDetail',
        component: () => import('@/views/admin/AuditDetail.vue'),
        meta: { title: '审核详情', hidden: true, role: 'supervisor' }
      },
      {
        path: 'feedback',
        name: 'Feedback',
        component: () => import('@/views/admin/Feedback.vue'),
        meta: { title: '反馈查看', icon: 'ChatLineSquare', role: 'supervisor' }
      },
      {
        path: 'my-team',
        name: 'MyTeam',
        component: () => import('@/views/admin/MyTeam.vue'),
        meta: { title: '我的班组', icon: 'UserFilled', role: 'supervisor' }
      },
      {
        path: 'statistics',
        name: 'AdminStatistics',
        component: () => import('@/views/admin/Statistics.vue'),
        meta: { title: '检修统计', icon: 'DataAnalysis', role: 'admin' }
      },
      {
        path: 'system-config',
        name: 'SystemConfig',
        component: () => import('@/views/admin/SystemConfig.vue'),
        meta: { title: '系统配置', icon: 'Setting', role: 'supervisor' }
      },
      {
        path: 'logs',
        name: 'LogManage',
        component: () => import('@/views/admin/LogManage.vue'),
        meta: { title: '操作日志', icon: 'Tickets', role: 'admin' }
      },
      {
        path: 'model-config',
        name: 'ModelConfig',
        component: () => import('@/views/admin/ModelConfig.vue'),
        meta: { title: 'AI大模型配置', icon: 'Cpu', role: 'supervisor' }
      }
    ]
  },
  {
    path: '/diagnosis',
    name: 'PhotoDiagnosis',
    component: () => import('@/views/diagnosis/PhotoDiagnosis.vue'),
    meta: { title: '拍照识故障' }
  },
  {
    path: '/diagnosis/history',
    name: 'DiagnosisHistory',
    component: () => import('@/views/diagnosis/DiagnosisHistory.vue'),
    meta: { title: '诊断历史' }
  },
  {
    path: '/403',
    name: 'Forbidden',
    component: () => import('@/views/error/403.vue'),
    meta: { title: '无权限', guest: true }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/404.vue'),
    meta: { title: '页面不存在', guest: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to, from, next) => {
  document.title = to.meta.title ? `${to.meta.title} - 设备检修知识检索系统` : '设备检修知识检索系统'

  const userStore = useUserStore()

  if (to.matched.some(r => r.meta.guest)) {
    next()
  } else if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    next('/login')
  } else if (!userStore.userInfo) {
    // 有 token 但未获取过用户信息 → 校验 token 有效性
    try {
      const profile = await userStore.getProfile(true)
      if (!profile) {
        userStore.logout()
        ElMessage.warning('登录已过期，请重新登录')
        next('/login')
        return
      }
      // token 有效，重新评估权限
      if (to.matched.some(r => r.meta.role === 'admin') && !userStore.isAdmin) {
        next('/403')
      } else if (to.matched.some(r => r.meta.role === 'supervisor') && !userStore.canAudit) {
        next('/403')
      } else {
        next()
      }
    } catch {
      userStore.logout()
      ElMessage.warning('登录已过期，请重新登录')
      next('/login')
    }
  } else if (to.matched.some(r => r.meta.role === 'admin') && !userStore.isAdmin) {
    next('/403')
  } else if (to.matched.some(r => r.meta.role === 'supervisor') && !userStore.canAudit) {
    next('/403')
  } else {
    next()
  }
})

export default router
