<template>
  <el-header class="app-header">
    <div class="header-left">
      <router-link to="/dashboard" class="header-logo">
        <el-icon :size="28" color="#409EFF"><Tools /></el-icon>
        <span class="header-title">设备检修系统</span>
      </router-link>
    </div>

    <div class="header-center">
      <template v-if="!isAdminRoute">
        <nav class="header-nav">
          <router-link to="/dashboard" class="nav-item" :class="{ active: activeMenu === '/dashboard' }">
            <el-icon><HomeFilled /></el-icon>首页
          </router-link>
          <router-link to="/knowledge/search" class="nav-item" :class="{ active: activeMenu === '/knowledge/search' }">
            <el-icon><Search /></el-icon>知识检索
          </router-link>
          <router-link to="/workflow/process" class="nav-item" :class="{ active: activeMenu.startsWith('/workflow/process') }">
            <el-icon><List /></el-icon>标准化作业
          </router-link>
          <router-link to="/ai/chat" class="nav-item" :class="{ active: activeMenu === '/ai/chat' }">
            <el-icon><Promotion /></el-icon>AI助手
          </router-link>
          <router-link to="/diagnosis" class="nav-item" :class="{ active: activeMenu === '/diagnosis' }">
            <el-icon><Camera /></el-icon>拍照识故障
          </router-link>
          <router-link to="/workflow/record" class="nav-item" :class="{ active: activeMenu.startsWith('/workflow/record') }">
            <el-icon><Document /></el-icon>我的记录
          </router-link>
          <router-link to="/knowledgebase/upload" class="nav-item" :class="{ active: activeMenu === '/knowledgebase/upload' }" v-if="userStore.canAudit">
            <el-icon><Upload /></el-icon>上传案例
          </router-link>
          <router-link to="/knowledgebase/my-cases" class="nav-item" :class="{ active: activeMenu === '/knowledgebase/my-cases' }" v-if="userStore.canAudit">
            <el-icon><Checked /></el-icon>审核管理
          </router-link>
        </nav>
      </template>
    </div>

    <div class="header-right">
      <template v-if="userStore.isLoggedIn">
        <ThemeSwitcher />

        <el-tooltip :content="userStore.isAdmin ? '管理后台' : '基本设置'" placement="bottom" v-if="userStore.isAdmin || userStore.isSupervisor">
          <el-button
            text
            class="header-icon-btn"
            @click="router.push(userStore.isAdmin ? '/admin/dashboard' : '/admin/my-team')"
          >
            <el-icon :size="20"><Setting /></el-icon>
          </el-button>
        </el-tooltip>

        <el-dropdown trigger="click" @command="handleCommand">
          <span class="user-dropdown">
            <el-avatar :size="34" :src="avatarSrc" :icon="UserFilled" class="user-avatar" />
            <span class="user-meta">
              <span class="user-name">{{ displayName }}</span>
              <span class="user-role">{{ userRoleText }}</span>
            </span>
            <el-icon class="dropdown-arrow"><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">
                <el-icon><User /></el-icon>个人信息
              </el-dropdown-item>
              <el-dropdown-item divided command="logout">
                <el-icon><SwitchButton /></el-icon>退出登录
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </template>
    </div>
  </el-header>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { UserFilled, Camera } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import ThemeSwitcher from './ThemeSwitcher.vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const activeMenu = computed(() => route.path)

const isAdminRoute = computed(() => route.path.startsWith('/admin'))

const displayName = computed(() => userStore.userInfo?.realName || userStore.userInfo?.nickname || userStore.userInfo?.username || '用户')
const userRoleText = computed(() => userStore.roleName)

const avatarSrc = computed(() => {
  const fromStore = userStore.userInfo?.avatar
  if (fromStore && !fromStore.startsWith('blob:')) return fromStore
  const fromStorage = localStorage.getItem('user_avatar')
  if (fromStorage && !fromStorage.startsWith('blob:')) return fromStorage
  return undefined
})

function handleCommand(command) {
  if (command === 'profile') {
    router.push('/user/profile')
  } else if (command === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '提示').then(() => {
      userStore.logout()
      router.push('/login')
    }).catch(() => {})
  }
}
</script>

<style scoped>
.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 60px;
  padding: 0 20px 0 0;
  background: linear-gradient(90deg, #020810 0%, #040c18 60%, #030a14 100%);
  color: #e2e8f0;
  border-bottom: 1px solid rgba(0,212,255,0.18);
  position: relative;
  z-index: 100;
  overflow: hidden;
}
.app-header::after {
  content: '';
  position: absolute;
  bottom: 0; left: 0; right: 0;
  height: 1px;
  background: linear-gradient(90deg, transparent, #00d4ff, rgba(0,212,255,0.4), transparent);
}
.header-left {
  display: flex;
  align-items: center;
  width: 180px;
  padding: 0 16px;
  height: 100%;
  background: linear-gradient(90deg, rgba(0,212,255,0.08), transparent);
  border-right: 1px solid rgba(0,212,255,0.18);
}
.header-logo {
  display: flex;
  align-items: center;
  gap: 12px;
  text-decoration: none;
}
.header-title {
  font-family: 'Rajdhani', sans-serif;
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.5px;
  background: linear-gradient(90deg, #fff 40%, #00d4ff);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}
.header-center { flex: 1; display: flex; align-items: center; justify-content: center; }
.header-nav {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
  white-space: nowrap;
}
.nav-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 60px;
  padding: 0 12px;
  font-size: 13px;
  font-weight: 500;
  color: #64748b;
  text-decoration: none;
  transition: color 0.2s, background 0.2s;
  border-radius: 6px;
}
.nav-item:hover {
  color: #cbd5e1;
  background: rgba(0,212,255,0.06);
}
.nav-item.active {
  color: #00d4ff;
  background: rgba(0,212,255,0.1);
}
.header-right { display: flex; align-items: center; gap: 16px; }
.header-icon-btn {
  width: 36px;
  height: 36px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0,212,255,0.06);
  border: 1px solid rgba(0,212,255,0.12);
  color: #94a3b8;
  padding: 0;
  transition: all 0.2s;
}
.header-icon-btn:hover {
  color: #00d4ff;
  background: rgba(0,212,255,0.15);
  border-color: rgba(0,212,255,0.4);
}
.user-dropdown {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 6px 12px;
  border-radius: 10px;
  border: 1px solid transparent;
  transition: all 0.2s;
}
.user-dropdown:hover {
  background: rgba(0,212,255,0.06);
  border-color: rgba(0,212,255,0.18);
}
.user-avatar {
  flex-shrink: 0;
  background: linear-gradient(135deg, #0ea5e9, #6366f1);
  border: 2px solid rgba(0,212,255,0.4);
  box-shadow: 0 0 12px rgba(0,212,255,0.25);
}
.user-meta { display: flex; flex-direction: column; line-height: 1.3; }
.user-name { font-size: 13px; font-weight: 600; color: #e2e8f0; }
.user-role { font-size: 11px; color: #64748b; }
.dropdown-arrow { color: #475569; }
</style>
