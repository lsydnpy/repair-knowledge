<template>
  <div class="compliance-tip">
    <el-icon color="#E6A23C"><WarningFilled /></el-icon>
    <span>合规提醒：{{ tip }}</span>
  </div>
</template>

<script setup>
import { WarningFilled } from '@element-plus/icons-vue'

defineProps({
  tip: { type: String, default: '' }
})
</script>

<style scoped>
.compliance-tip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #E6A23C;
  background: #fdf6ec;
  padding: 6px 12px;
  border-radius: 4px;
  line-height: 1.4;
}
</style>
