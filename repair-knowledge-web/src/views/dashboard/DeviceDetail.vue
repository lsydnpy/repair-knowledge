<template>
  <div class="device-detail">
    <div class="detail-header">
      <el-button text @click="goBack" class="back-btn">
        <el-icon :size="16"><ArrowLeft /></el-icon>
        返回
      </el-button>
      <span class="detail-title">设备详情</span>
    </div>

    <div class="detail-card">
      <div class="card-section-title">基本信息</div>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="设备名称" label-width="120">{{ device.deviceName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="设备型号" label-width="120">{{ device.deviceModel || '-' }}</el-descriptions-item>
        <el-descriptions-item label="生产厂商" label-width="120">{{ device.manufacturer || '-' }}</el-descriptions-item>
        <el-descriptions-item label="安装日期" label-width="120">{{ device.installDate || '-' }}</el-descriptions-item>
        <el-descriptions-item label="健康评分" label-width="120">
          <span :style="{ color: scoreColor(device.healthScore), fontWeight: 600, fontSize: '15px' }">
            {{ device.healthScore ?? '-' }}
          </span>
          <el-tag
            v-if="device.healthScore != null"
            :type="scoreTagType(device.healthScore)"
            size="small"
            effect="dark"
            style="margin-left: 8px"
          >
            {{ scoreLabel(device.healthScore) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="风险等级" label-width="120">
          <el-tag
            v-if="device.riskLevel != null"
            :type="riskTagType(device.riskLevel)"
            size="small"
            effect="dark"
            :style="riskTagStyle(device.riskLevel)"
          >
            {{ riskLabel(device.riskLevel) }}
          </el-tag>
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="累计维修" label-width="120">{{ device.totalRepairs ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="最近维修" label-width="120">{{ device.lastRepairDate || '-' }}</el-descriptions-item>
      </el-descriptions>
    </div>

    <div class="detail-card" v-if="device.scoreDetails && device.scoreDetails.length > 0">
      <div class="card-section-title">维度评分</div>
      <div ref="radarRef" class="radar-chart"></div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import { getDeviceDetail } from '@/api/dashboard'

const route = useRoute()
const router = useRouter()
const device = ref({})
const radarRef = ref(null)
let radarChart = null

onMounted(async () => {
  try {
    const res = await getDeviceDetail(route.params.id)
    device.value = res.data
    nextTick(() => renderRadar())
  } catch {
    ElMessage.error('加载设备详情失败')
  }
})

onBeforeUnmount(() => {
  radarChart?.dispose()
})

function renderRadar() {
  if (!radarRef.value || !device.value.scoreDetails || device.value.scoreDetails.length === 0) return
  radarChart?.dispose()
  radarChart = echarts.init(radarRef.value)
  radarChart.setOption({
    tooltip: {
      backgroundColor: 'rgba(10,18,30,0.95)',
      borderColor: 'rgba(0,212,255,0.18)',
      textStyle: { color: '#e2e8f0' }
    },
    radar: {
      indicator: device.value.scoreDetails.map(d => ({
        name: d.name,
        max: d.weight
      })),
      center: ['50%', '50%'],
      radius: '65%',
      axisName: { color: '#94a3b8', fontSize: 12 },
      splitArea: {
        areaStyle: {
          color: ['rgba(56,189,248,0.02)', 'rgba(56,189,248,0.05)']
        }
      },
      splitLine: { lineStyle: { color: 'rgba(0,212,255,0.1)' } },
      axisLine: { lineStyle: { color: 'rgba(0,212,255,0.15)' } }
    },
    series: [{
      type: 'radar',
      data: [{
        value: device.value.scoreDetails.map(d => d.score),
        name: '评分'
      }],
      areaStyle: { color: 'rgba(56,189,248,0.2)' },
      lineStyle: { color: '#38bdf8', width: 2 },
      itemStyle: { color: '#38bdf8' }
    }]
  })
  radarChart.resize()
}

function scoreColor(score) {
  if (score == null) return '#e2e8f0'
  if (score >= 80) return '#22c55e'
  if (score >= 60) return '#eab308'
  return '#ef4444'
}

function scoreTagType(score) {
  if (score >= 80) return 'success'
  if (score >= 60) return 'warning'
  return 'danger'
}

function scoreLabel(score) {
  if (score >= 80) return '优秀'
  if (score >= 60) return '一般'
  return '较差'
}

function riskTagType(level) {
  if (level === 0) return 'success'
  if (level === 1) return 'warning'
  return 'danger'
}

function riskTagStyle(level) {
  if (level === 2) {
    return { background: 'rgba(249,115,22,0.15)', borderColor: 'rgba(249,115,22,0.3)', color: '#fb923c' }
  }
  return {}
}

function riskLabel(level) {
  if (level === 0) return '正常'
  if (level === 1) return '注意'
  if (level === 2) return '危险'
  if (level === 3) return '严重'
  return '未知'
}

function goBack() {
  router.back()
}
</script>

<style scoped>
.device-detail {
  padding: 20px 28px 34px;
  max-width: 980px;
  margin: 0 auto;
}

.detail-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}

.back-btn {
  color: var(--text-secondary, #64748b);
  font-size: 13px;
  transition: color 0.2s;
}

.back-btn:hover {
  color: var(--primary-color, #00d4ff);
}

.detail-title {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-color, #e2e8f0);
}

.detail-card {
  background: var(--panel-bg, rgba(10,18,30,0.92));
  border: 1px solid var(--border-color, rgba(0,212,255,0.18));
  border-radius: 14px;
  padding: 20px;
  margin-bottom: 18px;
  box-shadow: 0 4px 20px rgba(0,0,0,0.2);
}

.card-section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-color, #e2e8f0);
  margin-bottom: 16px;
  padding-left: 10px;
  border-left: 3px solid var(--primary-color, #00d4ff);
}

.radar-chart {
  width: 100%;
  height: 340px;
}

/* el-descriptions dark theme override */
.device-detail :deep(.el-descriptions) {
  --el-descriptions-table-bg-color: transparent;
}

.device-detail :deep(.el-descriptions__header) {
  display: none;
}

.device-detail :deep(.el-descriptions__body) {
  background: transparent;
}

.device-detail :deep(.el-descriptions__table) {
  border-collapse: separate;
  border-spacing: 0;
}

.device-detail :deep(.el-descriptions__cell) {
  background: transparent !important;
  border-color: var(--el-border-color-light, rgba(0,212,255,0.08)) !important;
}

.device-detail :deep(.el-descriptions__label) {
  color: var(--text-secondary, #64748b);
  font-weight: 500;
  background: rgba(0,212,255,0.02) !important;
}

.device-detail :deep(.el-descriptions__content) {
  color: var(--text-color, #e2e8f0);
}
</style>
