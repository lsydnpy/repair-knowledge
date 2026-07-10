<template>
  <div class="admin-dashboard">
    <StatsCards :data="dashboard" />

    <div class="bottom-row">
      <div class="chart-card">
        <div class="card-header-bar">
          <span class="card-title-text">近7日检索趋势</span>
        </div>
        <div class="chart-body">
          <div ref="chartRef" class="chart-container" />
        </div>
      </div>

      <div class="summary-card">
        <div class="card-header-bar">
          <span class="card-title-text">今日概览</span>
        </div>
        <div class="summary-body">
          <div
            v-for="item in summaryItems"
            :key="item.label"
            class="summary-item"
            :class="{ clickable: item.path }"
            @click="item.path && router.push(item.path)"
          >
            <span class="s-label"><span class="s-dot" />{{ item.label }}</span>
            <span class="s-value">{{ item.value }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick, computed } from 'vue'
import * as echarts from 'echarts'
import { useRouter } from 'vue-router'
import StatsCards from '@/components/admin/StatsCards.vue'
import { getDashboard } from '@/api/system'

const router = useRouter()
const dashboard = ref({})
const chartRef = ref(null)
let chartInstance = null

const summaryItems = computed(() => [
  { label: '今日检索次数', value: dashboard.value.todaySearchCount || 0, path: '/knowledge/search' },
  { label: '今日检修任务', value: dashboard.value.todayRepairCount || 0, path: '/workflow/record' },
  { label: '总设备数', value: dashboard.value.deviceCount || 0, path: '/admin/devices' },
  { label: '总流程数', value: dashboard.value.processCount || 0, path: '/admin/processes' }
])

onMounted(async () => {
  try {
    const res = await getDashboard()
    dashboard.value = res.data
    nextTick(() => initChart())
  } catch {}
})

function initChart() {
  if (!chartRef.value || !dashboard.value.weeklySearchTrend) return
  chartInstance = echarts.init(chartRef.value)

  const isDark = document.documentElement.classList.contains('dark')
  const textColor = isDark ? '#8899aa' : '#94a3b8'
  const lineColor = isDark ? 'rgba(56,189,248,0.08)' : 'rgba(0,0,0,0.05)'
  const curveColor = isDark ? '#38bdf8' : '#3b82f6'
  const areaTop = isDark ? 'rgba(56,189,248,0.18)' : 'rgba(59,130,246,0.15)'
  const areaBottom = isDark ? 'rgba(56,189,248,0.01)' : 'rgba(59,130,246,0.01)'

  chartInstance.setOption({
    tooltip: {
      trigger: 'axis',
      backgroundColor: isDark ? 'rgba(15,25,40,0.95)' : '#ffffff',
      borderColor: isDark ? 'rgba(56,189,248,0.2)' : '#e2e8f0',
      textStyle: { color: isDark ? '#e2e8f0' : '#334155', fontSize: 13 }
    },
    grid: { left: 8, right: 16, top: 20, bottom: 8, containLabel: true },
    xAxis: {
      type: 'category',
      data: dashboard.value.weeklySearchTrend.map(d => d.date),
      axisLine: { lineStyle: { color: lineColor } },
      axisTick: { show: false },
      axisLabel: { color: textColor, fontSize: 12 }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: lineColor, type: 'dashed' } },
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: textColor, fontSize: 12 }
    },
    series: [{
      data: dashboard.value.weeklySearchTrend.map(d => d.count),
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 6,
      lineStyle: { color: curveColor, width: 2.5 },
      itemStyle: { color: curveColor, borderColor: '#fff', borderWidth: 2 },
      emphasis: { itemStyle: { color: curveColor, borderColor: curveColor, borderWidth: 2 } },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: areaTop },
          { offset: 1, color: areaBottom }
        ])
      }
    }]
  })
}

onUnmounted(() => { chartInstance?.dispose() })
</script>

<style scoped>
.admin-dashboard {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* ========== 底部两栏 ========== */
.bottom-row {
  display: grid;
  grid-template-columns: 1fr 340px;
  gap: 16px;
}

/* ========== 卡片公共 ========== */
.chart-card,
.summary-card {
  border-radius: 8px;
  overflow: hidden;
}
:root .chart-card,
:root .summary-card {
  background: rgba(30, 42, 56, 0.88);
  border: 1px solid rgba(56, 189, 248, 0.12);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.2);
}
html.light .chart-card,
html.light .summary-card {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
}

/* ========== 卡片标题栏 ========== */
.card-header-bar {
  padding: 16px 22px;
  border-bottom: 1px solid;
}
:root .card-header-bar { border-bottom-color: rgba(56, 189, 248, 0.08); }
html.light .card-header-bar { border-bottom-color: #f1f5f9; }

.card-title-text {
  font-size: 15px;
  font-weight: 700;
}
:root .card-title-text { color: #e8f3ff; }
html.light .card-title-text { color: #1e293b; }

/* ========== 图表区域 ========== */
.chart-body {
  padding: 16px 16px 12px;
}
.chart-container {
  height: 260px;
}

/* ========== 今日概览 ========== */
.summary-body {
  padding: 6px 0;
}

.summary-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 22px;
  transition: background 0.15s;
}
.summary-item:not(:last-child) {
  border-bottom: 1px solid;
}
:root .summary-item:not(:last-child) { border-bottom-color: rgba(56, 189, 248, 0.06); }
html.light .summary-item:not(:last-child) { border-bottom-color: #f5f7fa; }

.summary-item.clickable { cursor: pointer; }
.summary-item.clickable:hover {
}
:root .summary-item.clickable:hover { background: rgba(56, 189, 248, 0.04); }
html.light .summary-item.clickable:hover { background: #f8fafc; }

.s-label {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  font-weight: 500;
}
:root .s-label { color: #8899aa; }
html.light .s-label { color: #64748b; }

.s-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  flex-shrink: 0;
}
:root .s-dot { background: #38bdf8; box-shadow: 0 0 6px rgba(56,189,248,0.4); }
html.light .s-dot { background: #3b82f6; }

.s-value {
  font-size: 26px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
:root .s-value { color: #38bdf8; }
html.light .s-value { color: #2563eb; }

/* ========== 响应式 ========== */
@media (max-width: 1024px) {
  .bottom-row { grid-template-columns: 1fr; }
}
</style>
