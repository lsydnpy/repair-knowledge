<template>
  <div class="app-sidebar" :class="{ collapsed: appStore.sidebarCollapsed }">
    <div class="sidebar-header">
      <el-icon :size="24" color="#409EFF"><Tools /></el-icon>
      <span v-show="!appStore.sidebarCollapsed" class="sidebar-title">{{ userStore.isAdmin ? '管理后台' : '基本设置' }}</span>
    </div>

    <el-menu
      :default-active="route.path"
      :collapse="appStore.sidebarCollapsed"
      :collapse-transition="false"
      router
      class="sidebar-menu"
    >
      <!-- ========== 管理员专属 ========== -->
      <template v-if="userStore.isAdmin">
        <el-menu-item index="/admin/dashboard">
          <el-icon><Odometer /></el-icon>
          <template #title>控制台</template>
        </el-menu-item>
        <el-menu-item index="/admin/ai/chat">
          <el-icon><Promotion /></el-icon>
          <template #title>AI助手</template>
        </el-menu-item>
        <el-menu-item index="/admin/users">
          <el-icon><User /></el-icon>
          <template #title>用户管理</template>
        </el-menu-item>
        <el-menu-item index="/admin/devices">
          <el-icon><Monitor /></el-icon>
          <template #title>设备管理</template>
        </el-menu-item>
        <el-menu-item index="/admin/knowledge">
          <el-icon><Notebook /></el-icon>
          <template #title>知识库管理</template>
        </el-menu-item>
        <el-menu-item index="/admin/processes">
          <el-icon><Operation /></el-icon>
          <template #title>流程管理</template>
        </el-menu-item>
        <el-menu-item index="/admin/corrections">
          <el-icon><Edit /></el-icon>
          <template #title>AI修正记录</template>
        </el-menu-item>
        <el-menu-item index="/admin/feedback">
          <el-icon><ChatLineSquare /></el-icon>
          <template #title>反馈查看</template>
        </el-menu-item>
        <el-menu-item index="/admin/statistics">
          <el-icon><DataAnalysis /></el-icon>
          <template #title>检修统计</template>
        </el-menu-item>
        <el-menu-item index="/admin/system-config">
          <el-icon><Setting /></el-icon>
          <template #title>系统配置</template>
        </el-menu-item>
        <el-menu-item index="/admin/model-config">
          <el-icon><Cpu /></el-icon>
          <template #title>AI大模型配置</template>
        </el-menu-item>
        <el-menu-item index="/admin/logs">
          <el-icon><Tickets /></el-icon>
          <template #title>操作日志</template>
        </el-menu-item>
      </template>

      <!-- ========== 班组长专属 ========== -->
      <template v-else-if="userStore.isSupervisor">
        <el-menu-item index="/admin/my-team">
          <el-icon><UserFilled /></el-icon>
          <template #title>我的班组</template>
        </el-menu-item>
        <el-menu-item index="/admin/ai/chat">
          <el-icon><Promotion /></el-icon>
          <template #title>AI助手</template>
        </el-menu-item>
        <el-menu-item index="/admin/knowledge">
          <el-icon><Notebook /></el-icon>
          <template #title>知识库管理</template>
        </el-menu-item>
        <el-menu-item index="/admin/processes">
          <el-icon><Operation /></el-icon>
          <template #title>流程管理</template>
        </el-menu-item>
        <el-menu-item index="/admin/corrections">
          <el-icon><Edit /></el-icon>
          <template #title>AI修正记录</template>
        </el-menu-item>
        <el-menu-item index="/admin/feedback">
          <el-icon><ChatLineSquare /></el-icon>
          <template #title>反馈查看</template>
        </el-menu-item>
        <el-menu-item index="/admin/system-config">
          <el-icon><Setting /></el-icon>
          <template #title>系统配置</template>
        </el-menu-item>
        <el-menu-item index="/admin/model-config">
          <el-icon><Cpu /></el-icon>
          <template #title>AI大模型配置</template>
        </el-menu-item>
      </template>
    </el-menu>

    <div class="sidebar-collapse" @click="appStore.toggleSidebar">
      <el-icon>
        <Fold v-if="!appStore.sidebarCollapsed" />
        <Expand v-else />
      </el-icon>
    </div>
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router'
import { useAppStore } from '@/stores/app'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const appStore = useAppStore()
const userStore = useUserStore()
</script>

<style scoped>
.app-sidebar {
  width: 220px;
  background: linear-gradient(180deg, #030810 0%, #040c1a 100%);
  border-right: 1px solid rgba(0,212,255,0.18);
  display: flex;
  flex-direction: column;
  padding: 20px 0;
  transition: width 0.3s;
  overflow: hidden;
  position: relative;
}

.app-sidebar::before {
  content: '';
  position: absolute;
  top: 0; right: 0;
  width: 1px; height: 100%;
  background: linear-gradient(180deg, transparent, #00d4ff, rgba(0,212,255,0.3), transparent);
}

.app-sidebar.collapsed {
  width: 64px;
}

.sidebar-header {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 44px;
  padding: 0 20px;
  margin-bottom: 12px;
}

.sidebar-title {
  font-family: 'Rajdhani', sans-serif;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.5px;
  background: linear-gradient(90deg, #fff 40%, #00d4ff);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  white-space: nowrap;
}

.sidebar-menu {
  flex: 1;
  border-right: none;
  background: transparent;
  padding: 0 12px;
}

.sidebar-menu .el-menu-item {
  color: #64748b;
  background: transparent !important;
  padding: 11px 20px;
  margin: 2px 0;
  border-radius: 8px;
  font-size: 13.5px;
  font-weight: 500;
  letter-spacing: 0.2px;
  border: 1px solid transparent;
  transition: all 0.25s ease;
  position: relative;
}

.sidebar-menu .el-menu-item:hover {
  color: #cbd5e1;
  background: rgba(0,212,255,0.05) !important;
  border-color: rgba(0,212,255,0.1);
}

.sidebar-menu .el-menu-item.is-active {
  color: #00d4ff;
  background: linear-gradient(90deg, rgba(0,212,255,0.12), rgba(0,212,255,0.04)) !important;
  border-color: rgba(0,212,255,0.25);
  box-shadow: 0 0 20px rgba(0,212,255,0.08), inset 0 0 12px rgba(0,212,255,0.04);
}

.sidebar-menu .el-menu-item.is-active::before {
  content: '';
  position: absolute;
  left: -1px; top: 20%; bottom: 20%;
  width: 3px;
  background: linear-gradient(180deg, #00d4ff, #0ea5e9);
  border-radius: 0 3px 3px 0;
  box-shadow: 0 0 8px rgba(0,212,255,0.8);
}

.sidebar-collapse {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 48px;
  margin: 0 12px;
  border-radius: 8px;
  border: 1px solid rgba(0,212,255,0.12);
  color: #64748b;
  cursor: pointer;
  background: rgba(0,212,255,0.04);
  transition: all 0.2s;
}

.sidebar-collapse:hover {
  color: #00d4ff;
  background: rgba(0,212,255,0.1);
  border-color: rgba(0,212,255,0.25);
}
</style>
