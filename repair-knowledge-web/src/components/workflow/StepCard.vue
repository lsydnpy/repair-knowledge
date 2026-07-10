<template>
  <div class="step-card" :class="stepClass">
    <div class="step-header">
      <div class="step-order" :class="stepClass">
        <el-icon v-if="confirmed"><Check /></el-icon>
        <span v-else>{{ step.stepOrder }}</span>
      </div>
      <div class="step-title-group">
        <h4 class="step-name">{{ step.stepName }}</h4>
        <span class="step-status-tag">{{ statusText }}</span>
      </div>
    </div>

    <p class="step-desc">{{ step.stepDescription }}</p>

    <ComplianceTip v-if="step.complianceTips" :tip="step.complianceTips" />

    <div class="step-tools" v-if="step.requiredTools && step.requiredTools.length > 0">
      <span class="tools-label">所需工具：</span>
      <el-tag
        v-for="tool in step.requiredTools"
        :key="tool"
        size="small"
        type="info"
        hit
        class="tool-tag"
      >
        {{ tool }}
      </el-tag>
    </div>

    <div class="step-action" v-if="!confirmed && isCurrent">
      <el-input
        v-model="remark"
        placeholder="备注（可选）"
        size="small"
        class="remark-input"
        clearable
      />
      <el-button type="primary" :icon="Check" :loading="loading" @click="handleConfirm">
        确认完成
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { Check } from '@element-plus/icons-vue'
import ComplianceTip from './ComplianceTip.vue'

const props = defineProps({
  step: { type: Object, required: true },
  currentStep: { type: Number, default: 0 },
  confirmed: { type: Boolean, default: false },
  loading: { type: Boolean, default: false }
})

const emit = defineEmits(['confirm'])
const remark = ref('')

const isCurrent = computed(() => props.step.stepOrder === props.currentStep + 1)

const stepClass = computed(() => {
  if (props.confirmed) return 'completed'
  if (isCurrent.value) return 'active'
  return 'pending'
})

const statusText = computed(() => {
  if (props.confirmed) return '已完成'
  if (isCurrent.value) return '当前进行中'
  return '待进行'
})

function handleConfirm() {
  emit('confirm', { stepOrder: props.step.stepOrder, remark: remark.value })
  remark.value = ''
}
</script>

<style scoped>
.step-card {
  background: #fff;
  border: 1px solid #EBEEF5;
  border-radius: 8px;
  padding: 20px;
  margin-bottom: 16px;
  transition: all 0.2s;
}

.step-card.active {
  border-color: #409EFF;
  box-shadow: 0 0 0 1px #409EFF;
}

.step-card.completed {
  background: #FAFAFA;
}

.step-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.step-order {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 600;
  flex-shrink: 0;
}

.step-order.active {
  background: #409EFF;
  color: #fff;
}

.step-order.completed {
  background: #67C23A;
  color: #fff;
}

.step-order.pending {
  background: #F2F6FC;
  color: #C0C4CC;
  border: 1px solid #DCDFE6;
}

.step-title-group {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: 1;
}

.step-name {
  font-size: 15px;
  color: #303133;
  margin: 0;
}

.step-status-tag {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 4px;
}

.step-card.completed .step-status-tag {
  background: #f0f9eb;
  color: #67C23A;
}

.step-card.active .step-status-tag {
  background: #ecf5ff;
  color: #409EFF;
}

.step-desc {
  font-size: 14px;
  color: #606266;
  line-height: 1.6;
  margin-bottom: 12px;
}

.step-tools {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
  flex-wrap: wrap;
}

.tools-label {
  font-size: 13px;
  color: #909399;
}

.tool-tag {
  margin: 0;
}

.step-action {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #F2F6FC;
}

.remark-input {
  max-width: 280px;
}
</style>
