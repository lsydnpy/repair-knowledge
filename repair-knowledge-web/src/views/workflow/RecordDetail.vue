<template>
  <div class="record-detail-page" v-loading="loading">
    <div class="detail-nav">
      <el-button text :icon="ArrowLeft" class="nav-back-btn" @click="$router.back()">返回记录列表</el-button>
    </div>

    <template v-if="detail">
      <div class="detail-card">
        <!-- 顶部标题行 -->
        <div class="detail-header">
          <span class="detail-plan-no">{{ detail.processName }}</span>
          <span v-if="detail.status === 0" class="status-tag status-in-progress">进行中</span>
          <span v-else-if="detail.status === 1" class="status-tag status-completed">已完成</span>
          <span v-else class="status-tag status-aborted">已中止</span>
        </div>

        <!-- 元信息行 -->
        <div class="detail-meta">
          <div class="meta-item" v-if="detail.deviceModel">
            <span class="meta-label">设备型号</span>
            <span class="meta-value">{{ detail.deviceModel }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">进度</span>
            <span class="meta-value">{{ detail.currentStep }}/{{ detail.totalSteps }} 步</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">开始时间</span>
            <span class="meta-value">{{ formatTime(detail.startTime) }}</span>
          </div>
          <div class="meta-item" v-if="detail.endTime">
            <span class="meta-label">结束时间</span>
            <span class="meta-value">{{ formatTime(detail.endTime) }}</span>
          </div>
        </div>

        <!-- 步骤确认详情 -->
        <div class="section-divider"></div>
        <div class="section-title">步骤确认详情</div>

        <div v-if="detail.confirmedSteps && detail.confirmedSteps.length > 0" class="steps-list">
          <div
            v-for="(step, index) in detail.confirmedSteps"
            :key="step.stepOrder"
            class="step-confirm-item"
          >
            <div class="step-left">
              <div class="step-circle completed">
                <el-icon :size="14"><Check /></el-icon>
              </div>
              <div class="step-connector" v-if="index < detail.confirmedSteps.length - 1"></div>
            </div>
            <div class="step-body">
              <div class="step-header">
                <span class="step-name">第{{ step.stepOrder }}步：{{ step.stepName }}</span>
                <span class="step-status-badge completed">已确认</span>
              </div>
              <div class="step-meta">
                <span class="step-time">{{ step.confirmedTime }}</span>
                <span class="step-confirmer">确认人：{{ step.confirmedByName }}</span>
              </div>
            </div>
          </div>
        </div>

        <div v-else class="empty-steps">
          <div class="empty-icon">
            <svg width="48" height="48" viewBox="0 0 48 48" fill="none">
              <rect x="8" y="6" width="32" height="36" rx="4" stroke="currentColor" stroke-width="2" fill="none" opacity="0.3"/>
              <line x1="16" y1="16" x2="32" y2="16" stroke="currentColor" stroke-width="2" stroke-linecap="round" opacity="0.4"/>
              <line x1="16" y1="24" x2="28" y2="24" stroke="currentColor" stroke-width="2" stroke-linecap="round" opacity="0.3"/>
              <line x1="16" y1="32" x2="24" y2="32" stroke="currentColor" stroke-width="2" stroke-linecap="round" opacity="0.2"/>
            </svg>
          </div>
          <p class="empty-text">暂无已确认的步骤</p>
          <p class="empty-hint">作业步骤确认后将在此处显示</p>
        </div>

        <!-- 备注 -->
        <template v-if="detail.remark">
          <div class="section-divider"></div>
          <div class="section-title">备注</div>
          <div class="record-remark">{{ detail.remark }}</div>
        </template>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ArrowLeft, Check } from '@element-plus/icons-vue'
import { getRecordDetail } from '@/api/workflow'

const route = useRoute()
const loading = ref(true)
const detail = ref(null)

function formatTime(t) {
  if (!t) return '-'
  return t.replace('T', ' ').replace(/\.\d+$/, '')
}

onMounted(async () => {
  try {
    const res = await getRecordDetail(route.params.id)
    detail.value = res.data
  } catch {}
  loading.value = false
})
</script>

<style scoped>
/* ==================== 页面容器 ==================== */
.record-detail-page {
  max-width: 860px;
  margin: 0 auto;
  padding: 0 16px 40px;
}

/* ==================== 返回导航 ==================== */
.detail-nav {
  margin-bottom: 20px;
}

.nav-back-btn {
  font-size: 14px;
  font-weight: 500;
}

/* ===== 深色主题 - 返回按钮 ===== */
:root .nav-back-btn {
  color: #d0dce8 !important;
}
:root .nav-back-btn:hover {
  color: #ffffff !important;
}

/* ===== 浅色主题 - 返回按钮 ===== */
html.light .nav-back-btn {
  color: #475569 !important;
}
html.light .nav-back-btn:hover {
  color: #1e293b !important;
}

/* ==================== 主卡片容器 ==================== */
.detail-card {
  border-radius: 8px;
  padding: 28px 32px;
}

/* ===== 深色主题卡片 ===== */
:root .detail-card {
  background: rgba(22, 38, 55, 0.92);
  border: 1px solid rgba(56, 189, 248, 0.18);
  box-shadow:
    0 0 20px rgba(0, 212, 255, 0.06),
    0 4px 24px rgba(0, 0, 0, 0.2);
}

/* ===== 浅色主题卡片 ===== */
html.light .detail-card {
  background: #ffffff;
  border: 1px solid #e8edf3;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

/* ==================== 标题行 ==================== */
.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.detail-plan-no {
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

/* ===== 深色主题标题 ===== */
:root .detail-plan-no {
  color: #ffffff;
}

/* ===== 浅色主题标题 ===== */
html.light .detail-plan-no {
  color: #1f2329;
}

/* ==================== 状态标签 ==================== */
.status-tag {
  display: inline-flex;
  align-items: center;
  padding: 4px 14px;
  border-radius: 4px;
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.5px;
  white-space: nowrap;
}

/* 进行中 */
.status-in-progress {
  border: 1px solid;
}
:root .status-in-progress {
  background: rgba(173, 120, 0, 0.25);
  color: #fff8cc;
  border-color: rgba(173, 120, 0, 0.5);
}
html.light .status-in-progress {
  background: #fff7e6;
  color: #ad6800;
  border-color: #ffe7ba;
}

/* 已完成 */
.status-completed {
  border: 1px solid;
}
:root .status-completed {
  background: rgba(16, 185, 129, 0.2);
  color: #6ee7b7;
  border-color: rgba(16, 185, 129, 0.4);
}
html.light .status-completed {
  background: #ecfdf5;
  color: #059669;
  border-color: #a7f3d0;
}

/* 已中止 */
.status-aborted {
  border: 1px solid;
}
:root .status-aborted {
  background: rgba(100, 116, 139, 0.2);
  color: #cbd5e1;
  border-color: rgba(100, 116, 139, 0.35);
}
html.light .status-aborted {
  background: #f1f5f9;
  color: #64748b;
  border-color: #e2e8f0;
}

/* ==================== 元信息行 ==================== */
.detail-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 36px;
  padding: 4px 0 20px;
}

.meta-item {
  display: flex;
  gap: 8px;
  align-items: baseline;
}

.meta-label {
  font-size: 13px;
  font-weight: 500;
}

.meta-value {
  font-size: 14px;
  font-weight: 600;
}

/* ===== 深色主题元信息 ===== */
:root .meta-label {
  color: #b0c4de;
}
:root .meta-value {
  color: #e8f3ff;
}

/* ===== 浅色主题元信息 ===== */
html.light .meta-label {
  color: #6e7885;
}
html.light .meta-value {
  color: #2c3e50;
}

/* ==================== 分割线 ==================== */
.section-divider {
  height: 1px;
  margin: 4px 0 16px;
}
:root .section-divider {
  background: rgba(56, 189, 248, 0.15);
}
html.light .section-divider {
  background: #e8edf3;
}

/* ==================== 小标题 ==================== */
.section-title {
  font-size: 15px;
  font-weight: 700;
  margin-bottom: 16px;
}
:root .section-title {
  color: #d0dce8;
}
html.light .section-title {
  color: #1f2329;
}

/* ==================== 步骤列表 ==================== */
.steps-list {
  display: flex;
  flex-direction: column;
  gap: 0;
  margin-bottom: 24px;
}

.step-confirm-item {
  display: flex;
  gap: 14px;
  position: relative;
}

.step-left {
  display: flex;
  flex-direction: column;
  align-items: center;
  position: relative;
}

.step-circle {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  position: relative;
  z-index: 1;
}

.step-circle.completed {
  font-weight: 700;
}
:root .step-circle.completed {
  background: rgba(16, 185, 129, 0.2);
  color: #34d399;
  border: 2px solid rgba(16, 185, 129, 0.4);
}
html.light .step-circle.completed {
  background: #ecfdf5;
  color: #059669;
  border: 2px solid #a7f3d0;
}

.step-connector {
  width: 2px;
  flex: 1;
  min-height: 20px;
  margin: 4px 0;
}
:root .step-connector {
  background: rgba(56, 189, 248, 0.15);
}
html.light .step-connector {
  background: #e2e8f0;
}

.step-body {
  flex: 1;
  padding: 6px 0 20px;
}

.step-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 4px;
}

.step-name {
  font-size: 14px;
  font-weight: 600;
}
:root .step-name {
  color: #e2e8f0;
}
html.light .step-name {
  color: #1f2329;
}

.step-status-badge {
  display: inline-flex;
  align-items: center;
  padding: 2px 10px;
  border-radius: 3px;
  font-size: 12px;
  font-weight: 600;
}
.step-status-badge.completed {
  border: 1px solid;
}
:root .step-status-badge.completed {
  background: rgba(16, 185, 129, 0.15);
  color: #34d399;
  border-color: rgba(16, 185, 129, 0.3);
}
html.light .step-status-badge.completed {
  background: #ecfdf5;
  color: #059669;
  border-color: #a7f3d0;
}

.step-meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
}
:root .step-meta {
  color: #8899aa;
}
html.light .step-meta {
  color: #8c9bab;
}

.step-confirmer {
  font-weight: 500;
}

/* ==================== 空状态 ==================== */
.empty-steps {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 40px 0 32px;
}
:root .empty-icon {
  color: #4a6a8a;
}
html.light .empty-icon {
  color: #b0bec5;
}
.empty-text {
  margin-top: 12px;
  font-size: 14px;
  font-weight: 600;
}
:root .empty-text {
  color: #b0c4de;
}
html.light .empty-text {
  color: #6e7885;
}
.empty-hint {
  margin-top: 4px;
  font-size: 12px;
}
:root .empty-hint {
  color: #6a8aaa;
}
html.light .empty-hint {
  color: #a0b0c0;
}

/* ==================== 备注 ==================== */
.record-remark {
  padding: 14px 16px;
  border-radius: 6px;
  font-size: 14px;
  line-height: 1.6;
  margin-bottom: 8px;
}
:root .record-remark {
  background: rgba(245, 158, 11, 0.08);
  color: #e2e8f0;
  border: 1px solid rgba(245, 158, 11, 0.15);
}
html.light .record-remark {
  background: #fdf6ec;
  color: #606266;
  border: 1px solid #faecd8;
}
</style>
