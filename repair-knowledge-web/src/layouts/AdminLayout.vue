<template>
  <div class="admin-layout">
    <AppHeader />
    <div class="admin-body">
      <AppSidebar />
      <div class="admin-content">
        <router-view />
      </div>
    </div>
  </div>
</template>

<script setup>
import AppHeader from '@/components/common/AppHeader.vue'
import AppSidebar from '@/components/common/AppSidebar.vue'
</script>

<style scoped>
.admin-layout {
  display: flex;
  flex-direction: column;
  height: 100vh;
  position: relative;
  z-index: 1;
}
.admin-body {
  display: flex;
  flex: 1;
  overflow: hidden;
  width: 100%;
}
.admin-content {
  flex: 1;
  min-width: 0;
  padding: 28px 32px;
  overflow-y: auto;
  background: transparent;
  display: flex;
  flex-direction: column;
  gap: 24px;
  box-sizing: border-box;
}
</style>
