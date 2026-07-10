<template>
  <div class="step-progress">
    <div class="step-dots">
      <div
        v-for="i in total"
        :key="i"
        class="step-dot"
        :class="{ completed: i <= current, active: i === current + 1, pending: i > current + 1 }"
      >
        <div class="dot-circle">
          <el-icon v-if="i <= current"><Check /></el-icon>
          <span v-else>{{ i }}</span>
        </div>
        <span class="dot-label">{{ getStepName(i) }}</span>
      </div>
    </div>
    <div class="step-bar-bg">
      <div class="step-bar-fill" :style="{ width: progressPercent + '%' }" />
    </div>
    <div class="step-info">
      <span>进度：{{ current }}/{{ total }} 步</span>
      <span>{{ Math.round(progressPercent) }}%</span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { Check } from '@element-plus/icons-vue'

const props = defineProps({
  current: { type: Number, default: 0 },
  total: { type: Number, default: 0 },
  stepNames: { type: Array, default: () => [] }
})

const progressPercent = computed(() => {
  if (props.total === 0) return 0
  return (props.current / props.total) * 100
})

function getStepName(i) {
  return props.stepNames[i - 1] || `步骤${i}`
}
</script>

<style scoped>
.step-progress {
  margin-bottom: 24px;
}

.step-dots {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
  position: relative;
  z-index: 1;
}

.step-dot {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  flex: 1;
}

.dot-circle {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 600;
  transition: all 0.3s;
}

.completed .dot-circle {
  background: #67C23A;
  color: #fff;
}

.active .dot-circle {
  background: #409EFF;
  color: #fff;
  box-shadow: 0 0 0 4px rgba(64, 158, 255, 0.2);
}

.pending .dot-circle {
  background: #F2F6FC;
  color: #C0C4CC;
  border: 1px solid #DCDFE6;
}

.dot-label {
  font-size: 12px;
  color: #909399;
  text-align: center;
  max-width: 80px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.completed .dot-label { color: #67C23A; }
.active .dot-label { color: #409EFF; font-weight: 600; }

.step-bar-bg {
  height: 4px;
  background: #EBEEF5;
  border-radius: 2px;
  overflow: hidden;
  margin-bottom: 8px;
}

.step-bar-fill {
  height: 100%;
  background: linear-gradient(90deg, #67C23A, #409EFF);
  border-radius: 2px;
  transition: width 0.5s ease;
}

.step-info {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: #909399;
}
</style>
