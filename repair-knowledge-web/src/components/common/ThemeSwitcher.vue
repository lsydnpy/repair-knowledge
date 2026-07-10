<template>
  <el-dropdown trigger="click" @command="handleCommand" popper-class="theme-dropdown">
    <el-button
      text
      class="header-icon-btn theme-switcher-btn"
      :title="currentThemeTitle"
    >
      <el-icon :size="20">
        <Sunny v-if="!themeStore.isDark" />
        <Moon v-else />
      </el-icon>
    </el-button>
    <template #dropdown>
      <el-dropdown-menu>
        <el-dropdown-item
          v-for="item in themeOptions"
          :key="item.value"
          :command="item.value"
          :class="{ 'is-active': themeStore.themeMode === item.value && !themeStore.followSystem }"
        >
          <el-icon :size="16">
            <component :is="item.icon" />
          </el-icon>
          <span>{{ item.label }}</span>
          <el-icon v-if="themeStore.themeMode === item.value && !themeStore.followSystem" class="check-icon"><Check /></el-icon>
        </el-dropdown-item>

        <el-dropdown-item divided command="system" :class="{ 'is-active': themeStore.followSystem }">
          <el-icon :size="16"><Monitor /></el-icon>
          <span>跟随系统</span>
          <el-icon v-if="themeStore.followSystem" class="check-icon"><Check /></el-icon>
        </el-dropdown-item>
      </el-dropdown-menu>
    </template>
  </el-dropdown>
</template>

<script setup>
import { computed } from 'vue'
import { Sunny, Moon, Sunrise, Monitor, Check } from '@element-plus/icons-vue'
import { useThemeStore, ThemeMode } from '@/stores/theme'

const themeStore = useThemeStore()

const themeOptions = [
  { value: ThemeMode.LIGHT, label: '浅色模式', icon: 'Sunny' },
  { value: ThemeMode.DARK, label: '深色模式', icon: 'Moon' },
  { value: ThemeMode.AUTO, label: '自动切换', icon: 'Sunrise' }
]

const currentThemeTitle = computed(() => {
  if (themeStore.followSystem) return '跟随系统'
  if (themeStore.themeMode === ThemeMode.AUTO) {
    return `自动切换（${themeStore.autoTimeRange}）`
  }
  return `当前主题：${themeStore.themeLabel}`
})

function handleCommand(command) {
  if (command === 'system') {
    themeStore.setFollowSystem(!themeStore.followSystem)
  } else {
    themeStore.setTheme(command)
  }
}
</script>

<style scoped>
.theme-switcher-btn {
  transition: all 0.3s ease;
}

.theme-switcher-btn:hover {
  transform: rotate(15deg);
}
</style>

<style>
.theme-dropdown .el-dropdown-menu__item {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 140px;
  padding: 8px 16px;
}

.theme-dropdown .el-dropdown-menu__item .check-icon {
  margin-left: auto;
  color: var(--el-color-primary);
}

.theme-dropdown .el-dropdown-menu__item.is-active {
  color: var(--el-color-primary);
  background-color: var(--el-color-primary-light-9);
}
</style>
