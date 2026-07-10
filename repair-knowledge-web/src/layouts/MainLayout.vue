<template>
  <div class="main-layout">
    <AppHeader />
    <div class="main-content">
      <router-view />
    </div>
    <AppFooter />
  </div>
</template>

<script setup>
import AppHeader from '@/components/common/AppHeader.vue'
import AppFooter from '@/components/common/AppFooter.vue'
</script>

<style scoped>
.main-layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background: linear-gradient(180deg, #04111f 0%, #05101c 48%, #030b16 100%);
}
.main-content {
  flex: 1;
  padding: 0;
  max-width: none;
  width: 100%;
  margin: 0;
}
</style>
