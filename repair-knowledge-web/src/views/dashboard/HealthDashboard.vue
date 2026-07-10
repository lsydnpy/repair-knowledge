<template>
  <div class="health-dashboard">
    <!-- Top Row: Stat Cards -->
    <div class="stat-cards">
      <div class="stat-row">
        <div class="stat-card">
          <div class="stat-icon stat-icon-blue">
            <el-icon :size="22"><Monitor /></el-icon>
          </div>
          <div class="stat-body">
            <span class="stat-label">设备总数</span>
            <span class="stat-value">{{ overview.totalDevices }}</span>
          </div>
        </div>
        <div class="stat-card">
          <div class="stat-icon stat-icon-green">
            <el-icon :size="22"><DataLine /></el-icon>
          </div>
          <div class="stat-body">
            <span class="stat-label">平均健康分</span>
            <span class="stat-value" :style="{ color: scoreColor(overview.avgHealthScore) }">{{ overview.avgHealthScore }}</span>
          </div>
        </div>
        <div class="stat-card">
          <div class="stat-icon stat-icon-orange">
            <el-icon :size="22"><WarningFilled /></el-icon>
          </div>
          <div class="stat-body">
            <span class="stat-label">需关注设备</span>
            <span class="stat-value" style="color:#f97316">{{ (overview.dangerCount || 0) + (overview.warningCount || 0) }}</span>
          </div>
        </div>
        <div class="stat-card">
          <div class="stat-icon stat-icon-purple">
            <el-icon :size="22"><Tools /></el-icon>
          </div>
          <div class="stat-body">
            <span class="stat-label">近7天维修</span>
            <span class="stat-value">{{ overview.recentRepairs || 0 }}</span>
          </div>
        </div>
      </div>
      <el-button type="primary" :loading="refreshing" @click="refreshAllScores" class="refresh-btn">
        <el-icon :size="16"><Refresh /></el-icon>
        刷新评分
      </el-button>
    </div>

    <!-- Middle Row: Charts -->
    <el-row :gutter="16" class="charts-row">
      <el-col :xs="24" :sm="24" :md="8">
        <div class="chart-card">
          <div class="chart-title">平均健康分</div>
          <div ref="gaugeRef" class="chart-box"></div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="24" :md="8">
        <div class="chart-card">
          <div class="chart-title">健康分布</div>
          <div ref="pieRef" class="chart-box"></div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="24" :md="8">
        <div class="chart-card">
          <div class="chart-title">健康分最低 TOP5</div>
          <div ref="barRef" class="chart-box"></div>
        </div>
      </el-col>
    </el-row>

    <!-- Bottom: Device Table -->
    <div class="table-card">
      <div class="table-header">
        <span class="table-title">设备列表</span>
      </div>
      <el-table :data="devices" v-loading="loading" stripe style="width:100%">
        <el-table-column prop="deviceName" label="设备名称" min-width="130" show-overflow-tooltip />
        <el-table-column prop="deviceModel" label="设备型号" min-width="120" show-overflow-tooltip />
        <el-table-column prop="deviceType" label="设备类型" min-width="110" show-overflow-tooltip />
        <el-table-column label="健康分" width="100" align="center">
          <template #default="{ row }">
            <span :style="{ color: scoreColor(row.healthScore), fontWeight: 600 }">{{ row.healthScore }}</span>
          </template>
        </el-table-column>
        <el-table-column label="风险等级" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="riskTagType(row.riskLevel)" size="small" effect="dark" :style="riskTagStyle(row.riskLevel)">
              {{ riskLabel(row.riskLevel) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="lastRepairDate" label="最近维修" width="120" align="center" />
        <el-table-column label="操作" width="90" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="goDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { Monitor, DataLine, WarningFilled, Tools, Refresh } from '@element-plus/icons-vue'
import { getOverview, getDeviceList, refreshScores as apiRefresh } from '@/api/dashboard'

const router = useRouter()
const overview = ref({ totalDevices: 0, avgHealthScore: 0, dangerCount: 0, warningCount: 0, recentRepairs: 0, healthDistribution: [] })
const devices = ref([])
const loading = ref(false)
const refreshing = ref(false)

const gaugeRef = ref(null)
const pieRef = ref(null)
const barRef = ref(null)

let gaugeChart = null
let pieChart = null
let barChart = null

onMounted(async () => {
  await loadData()
  nextTick(() => renderCharts())
})

onBeforeUnmount(() => {
  gaugeChart?.dispose()
  pieChart?.dispose()
  barChart?.dispose()
})

async function loadData() {
  loading.value = true
  try {
    const [overviewRes, deviceRes] = await Promise.all([
      getOverview(),
      getDeviceList({ page: 1, size: 100 })
    ])
    overview.value = overviewRes.data
    devices.value = deviceRes.data.records || []
    nextTick(() => renderCharts())
  } catch {
    // error handled by request interceptor
  } finally {
    loading.value = false
  }
}

function renderCharts() {
  // Gauge chart
  if (gaugeRef.value) {
    gaugeChart?.dispose()
    gaugeChart = echarts.init(gaugeRef.value)
    gaugeChart.setOption({
      series: [{
        type: 'gauge',
        center: ['50%', '60%'],
        radius: '80%',
        min: 0,
        max: 100,
        splitNumber: 5,
        axisLine: {
          lineStyle: {
            color: [[0.4, '#ef4444'], [0.6, '#eab308'], [1, '#22c55e']],
            width: 12
          }
        },
        axisTick: { lineStyle: { color: '#334155' } },
        splitLine: { lineStyle: { color: '#1e293b' } },
        axisLabel: { color: '#64748b', fontSize: 10 },
        pointer: { itemStyle: { color: '#38bdf8' } },
        detail: {
          formatter: '{value}',
          fontSize: 28,
          color: '#e2e8f0',
          offsetCenter: [0, '50%']
        },
        title: {
          offsetCenter: [0, '70%'],
          fontSize: 13,
          color: '#94a3b8'
        },
        data: [{ value: overview.value.avgHealthScore, name: '平均健康分' }]
      }]
    })
    gaugeChart.resize()
  }

  // Pie chart
  if (pieRef.value && overview.value.healthDistribution && overview.value.healthDistribution.length > 0) {
    pieChart?.dispose()
    pieChart = echarts.init(pieRef.value)
    pieChart.setOption({
      tooltip: { trigger: 'item', backgroundColor: 'rgba(10,18,30,0.95)', borderColor: 'rgba(0,212,255,0.18)', textStyle: { color: '#e2e8f0' } },
      legend: {
        bottom: 0,
        textStyle: { color: '#94a3b8', fontSize: 11 },
        itemWidth: 10,
        itemHeight: 10
      },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: true,
        itemStyle: { borderRadius: 4, borderColor: 'rgba(10,18,30,0.95)', borderWidth: 2 },
        label: { color: '#94a3b8', fontSize: 12, show: true, formatter: '{b}' },
        emphasis: {
          label: { fontSize: 14, fontWeight: 'bold', color: '#e2e8f0' },
          itemStyle: { shadowBlur: 10, shadowColor: 'rgba(0,0,0,0.3)' }
        },
        data: overview.value.healthDistribution.map(d => ({
          ...d,
          name: d.name || d.label,
          value: d.value || d.count
        })),
        color: ['#22c55e', '#eab308', '#f97316', '#ef4444']
      }]
    })
    pieChart.resize()
  }

  // Bar chart
  if (barRef.value && devices.value.length > 0) {
    barChart?.dispose()
    barChart = echarts.init(barRef.value)
    const sorted = [...devices.value].sort((a, b) => a.healthScore - b.healthScore).slice(0, 5)
    barChart.setOption({
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow' },
        backgroundColor: 'rgba(10,18,30,0.95)',
        borderColor: 'rgba(0,212,255,0.18)',
        textStyle: { color: '#e2e8f0' }
      },
      grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
      xAxis: {
        type: 'value',
        max: 100,
        axisLabel: { color: '#64748b', fontSize: 10 },
        splitLine: { lineStyle: { color: 'rgba(0,212,255,0.06)' } }
      },
      yAxis: {
        type: 'category',
        data: sorted.map(d => d.deviceName),
        axisLabel: { color: '#94a3b8', fontSize: 11 },
        splitLine: { show: false }
      },
      series: [{
        type: 'bar',
        barWidth: 14,
        data: sorted.map(d => ({
          value: d.healthScore,
          itemStyle: {
            color: d.healthScore >= 80 ? '#22c55e' : d.healthScore >= 60 ? '#eab308' : '#ef4444',
            borderRadius: [0, 4, 4, 0]
          }
        }))
      }]
    })
    barChart.resize()
  }
}

function scoreColor(score) {
  if (!score && score !== 0) return '#e2e8f0'
  if (score >= 80) return '#22c55e'
  if (score >= 60) return '#eab308'
  return '#ef4444'
}

function riskLevel(level) {
  return level !== undefined && level !== null ? level : -1
}

function riskTagType(level) {
  const lv = riskLevel(level)
  if (lv === 0) return 'success'
  if (lv === 1) return 'warning'
  return 'danger'
}

function riskTagStyle(level) {
  const lv = riskLevel(level)
  // Level 2 = orange (custom), Level 3 = red (default danger)
  if (lv === 2) {
    return {
      background: 'rgba(249,115,22,0.15)',
      borderColor: 'rgba(249,115,22,0.3)',
      color: '#fb923c'
    }
  }
  return {}
}

function riskLabel(level) {
  const lv = riskLevel(level)
  if (lv === 0) return '正常'
  if (lv === 1) return '注意'
  if (lv === 2) return '危险'
  if (lv === 3) return '严重'
  return '未知'
}

function goDetail(row) {
  router.push(`/device/${row.id}`)
}

async function refreshAllScores() {
  refreshing.value = true
  try {
    await apiRefresh()
    ElMessage.success('评分已刷新')
    await loadData()
  } catch {
    // error handled by interceptor
  } finally {
    refreshing.value = false
  }
}
</script>

<style scoped>
.health-dashboard {
  padding: 20px 28px 34px;
  max-width: 1480px;
  margin: 0 auto;
}

/* ---- Stat Cards ---- */
.stat-cards {
  display: flex;
  align-items: stretch;
  gap: 14px;
  margin-bottom: 18px;
}

.stat-row {
  display: flex;
  flex: 1;
  gap: 14px;
}

.stat-card {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 20px;
  border-radius: 14px;
  background: var(--panel-bg, rgba(10,18,30,0.92));
  border: 1px solid var(--border-color, rgba(0,212,255,0.18));
  box-shadow: 0 4px 20px rgba(0,0,0,0.2);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 28px rgba(0,0,0,0.3), 0 0 16px var(--glow-color, rgba(0,212,255,0.08));
}

.stat-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 48px;
  height: 48px;
  border-radius: 12px;
  flex-shrink: 0;
  border: 1px solid var(--border-color, rgba(125,211,252,0.15));
}

.stat-icon-blue { background: linear-gradient(135deg, rgba(14,165,233,0.14), rgba(14,165,233,0.04)); }
.stat-icon-green { background: linear-gradient(135deg, rgba(34,197,94,0.14), rgba(34,197,94,0.04)); }
.stat-icon-orange { background: linear-gradient(135deg, rgba(249,115,22,0.14), rgba(249,115,22,0.04)); }
.stat-icon-purple { background: linear-gradient(135deg, rgba(168,85,247,0.14), rgba(168,85,247,0.04)); }

.stat-body {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.stat-label {
  font-size: 13px;
  color: var(--text-secondary, #64748b);
}

.stat-value {
  font-size: 24px;
  font-weight: 700;
  color: var(--text-color, #e2e8f0);
  line-height: 1.2;
}

.refresh-btn.refresh-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  height: auto;
  align-self: stretch;
  border-radius: 12px;
  padding: 0 20px;
  font-size: 13px;
  background: linear-gradient(135deg, rgba(0,212,255,0.12), rgba(0,212,255,0.04));
  border: 1px solid rgba(0,212,255,0.2);
  color: var(--primary-color, #00d4ff);
  transition: all 0.2s ease;
}

.refresh-btn.refresh-btn:hover {
  background: linear-gradient(135deg, rgba(0,212,255,0.2), rgba(0,212,255,0.08));
  border-color: rgba(0,212,255,0.35);
  box-shadow: 0 0 20px rgba(0,212,255,0.1);
}

/* ---- Charts ---- */
.charts-row {
  margin-bottom: 18px;
}

.chart-card {
  background: var(--panel-bg, rgba(10,18,30,0.92));
  border: 1px solid var(--border-color, rgba(0,212,255,0.18));
  border-radius: 14px;
  padding: 16px;
  box-shadow: 0 4px 20px rgba(0,0,0,0.2);
}

.chart-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-color, #e2e8f0);
  margin-bottom: 8px;
  padding-left: 10px;
  border-left: 3px solid var(--primary-color, #00d4ff);
}

.chart-box {
  width: 100%;
  height: 260px;
}

/* ---- Table ---- */
.table-card {
  background: var(--panel-bg, rgba(10,18,30,0.92));
  border: 1px solid var(--border-color, rgba(0,212,255,0.18));
  border-radius: 14px;
  padding: 16px;
  box-shadow: 0 4px 20px rgba(0,0,0,0.2);
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.table-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-color, #e2e8f0);
  padding-left: 10px;
  border-left: 3px solid var(--primary-color, #00d4ff);
}
</style>
