<template>
  <div class="statistics-page">
    <div class="stat-grid">
      <div v-for="s in statCards" :key="s.label" class="stat-card">
        <div class="stat-value">{{ s.value }}</div>
        <div class="stat-label">{{ s.label }}</div>
        <div class="stat-trend" :class="s.up ? 'up' : 'down'">{{ s.trend }}</div>
      </div>
    </div>

    <div class="bottom-row">
      <div class="card chart-card">
        <div class="card-title">故障类型分布</div>
        <div class="chart-bar">
          <div v-for="item in topFaults" :key="item.faultType" class="bar-row">
            <span class="bar-label">{{ item.faultType }}</span>
            <div class="bar-track">
              <div class="bar-fill" :style="{ width: item.percent + '%' }"></div>
            </div>
            <span class="bar-count">{{ item.count }}</span>
          </div>
        </div>
      </div>
      <div class="card overview-card">
        <div class="card-title">统计概览</div>
        <div class="overview-list">
          <div class="overview-item" v-for="o in overviewItems" :key="o.label">
            <span>{{ o.label }}</span><strong>{{ o.value }}</strong>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
<script setup>
const statCards = [
  { label: '总检修次数', value: '156', trend: '+12%', up: true },
  { label: '完成次数', value: '142', trend: '+8%', up: true },
  { label: '进行中', value: '8', trend: '-3%', up: false },
  { label: '平均耗时', value: '42.5min', trend: '-5%', up: false },
]
const topFaults = [
  { faultType: '轴承异响', count: 35, percent: 100 },
  { faultType: '电机过热', count: 28, percent: 80 },
  { faultType: '振动异常', count: 22, percent: 63 },
  { faultType: '液压漏油', count: 18, percent: 51 },
  { faultType: '电气故障', count: 15, percent: 43 },
]
const overviewItems = [
  { label: '总检修次数', value: '156' },
  { label: '完成次数', value: '142' },
  { label: '进行中', value: '8' },
  { label: '平均耗时', value: '42.5分钟' },
  { label: '完成率', value: '91%' },
]
</script>
<style scoped>
/* ===== 变量 ===== */
.statistics-page { --s-bg: rgba(22,34,52,0.9); --s-border: rgba(56,189,248,0.12); --s-title: #e8f3ff; --s-text: #e2e8f0; --s-dim: #8899aa; --s-bar-track: rgba(56,189,248,0.08); --s-divider: rgba(56,189,248,0.06); }
html.light .statistics-page { --s-bg: #ffffff; --s-border: #e2e8f0; --s-title: #1e293b; --s-text: #2c3e50; --s-dim: #64748b; --s-bar-track: #f1f5f9; --s-divider: #f1f5f9; }

/* ===== 统计卡片网格 ===== */
.stat-grid { display: grid; grid-template-columns: repeat(4,1fr); gap: 12px; margin-bottom: 12px; }
.stat-card {
  background: var(--s-bg); border: 1px solid var(--s-border); border-radius: 8px;
  padding: 16px 14px; text-align: center;
}
.stat-value { font-size: 28px; font-weight: 700; color: #38bdf8; font-variant-numeric: tabular-nums; }
html.light .stat-value { color: #0ea5e9; }
.stat-label { font-size: 12px; color: var(--s-dim); margin-top: 2px; }
.stat-trend { font-size: 11px; margin-top: 4px; font-weight: 600; }
.stat-trend.up { color: #34d399; }
html.light .stat-trend.up { color: #059669; }
.stat-trend.down { color: #f87171; }
html.light .stat-trend.down { color: #dc2626; }

/* ===== 底部两栏 ===== */
.bottom-row { display: grid; grid-template-columns: 1fr 300px; gap: 12px; }
.card {
  background: var(--s-bg); border: 1px solid var(--s-border); border-radius: 8px; overflow: hidden;
}
.card-title {
  padding: 12px 18px; font-size: 14px; font-weight: 700; color: var(--s-title);
  border-bottom: 1px solid var(--s-divider);
}

/* ===== 条形图 ===== */
.chart-bar { padding: 12px 18px 14px; display: flex; flex-direction: column; gap: 10px; }
.bar-row { display: flex; align-items: center; gap: 10px; }
.bar-label { width: 72px; font-size: 13px; color: var(--s-dim); flex-shrink: 0; }
.bar-track { flex: 1; height: 18px; background: var(--s-bar-track); border-radius: 9px; overflow: hidden; }
.bar-fill { height: 100%; background: linear-gradient(90deg, #38bdf8, #0ea5e9); border-radius: 9px; }
html.light .bar-fill { background: linear-gradient(90deg, #0ea5e9, #0284c7); }
.bar-count { width: 28px; text-align: right; font-size: 13px; color: var(--s-text); font-weight: 600; font-variant-numeric: tabular-nums; }

/* ===== 统计概览 ===== */
.overview-list { padding: 8px 18px; }
.overview-item { display: flex; justify-content: space-between; align-items: center; padding: 10px 0; border-bottom: 1px solid var(--s-divider); }
.overview-item:last-child { border-bottom: none; }
.overview-item span { color: var(--s-dim); font-size: 13px; }
.overview-item strong { color: var(--s-text); font-size: 15px; font-weight: 600; font-variant-numeric: tabular-nums; }

@media (max-width: 1024px) { .stat-grid { grid-template-columns: repeat(2,1fr); } .bottom-row { grid-template-columns: 1fr; } }
</style>
