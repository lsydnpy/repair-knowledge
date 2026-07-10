<template>
  <div class="stats-cards">
    <div class="stats-grid">
      <div
        v-for="card in cards"
        :key="card.label"
        class="stats-card"
        @click="handleCardClick(card)"
      >
        <div class="stats-top">
          <div class="stats-icon" :style="{ background: card.bg, color: card.color }">
            <el-icon :size="22"><component :is="card.icon" /></el-icon>
          </div>
          <span :class="['stats-trend', `trend-${card.trendType}`]">{{ card.trend }}</span>
        </div>
        <div class="stats-num" :style="{ color: card.color }">{{ card.value }}</div>
        <div class="stats-label">{{ card.label }}</div>
        <div class="stats-sub">{{ card.subText }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { User, Document, Folder, Warning } from '@element-plus/icons-vue'
import { computed } from 'vue'

const router = useRouter()
const props = defineProps({
  data: { type: Object, default: () => ({}) }
})

const cards = computed(() => [
  { icon: User, value: props.data.userCount || 0, label: '用户总数', color: '#0ea5e9', bg: 'rgba(14,165,233,0.1)', trend: '+2', trendType: 'up', subText: '较上周 ↑ 33% 增长', path: '/admin/users' },
  { icon: Document, value: props.data.knowledgeCount || 0, label: '知识条目', color: '#10b981', bg: 'rgba(16,185,129,0.1)', trend: '+7', trendType: 'up', subText: '本月新增 7 条', path: '/admin/knowledge' },
  { icon: Folder, value: props.data.caseCount || 0, label: '案例数量', color: '#f59e0b', bg: 'rgba(245,158,11,0.1)', trend: '持平', trendType: 'down', subText: '活跃案例 3 个', path: '/admin/processes' },
  { icon: Warning, value: props.data.pendingAuditCount || 0, label: '待审核', color: '#ef4444', bg: 'rgba(239,68,68,0.1)', trend: '待处理', trendType: 'alert', subText: '需要 立即处理', path: '/admin/audit' }
])

function handleCardClick(card) {
  router.push(card.path)
}
</script>

<style scoped>
/* ========== 网格布局 ========== */
.stats-cards { width: 100%; }
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

/* ========== 卡片基础 ========== */
.stats-card {
  cursor: pointer;
  border-radius: 8px;
  padding: 22px 20px 18px;
  position: relative;
  overflow: hidden;
  transition: transform 0.2s, box-shadow 0.2s, border-color 0.2s;
}
.stats-card:hover {
  transform: translateY(-2px);
}

/* ===== 深色主题 ===== */
:root .stats-card {
  background: rgba(30, 42, 56, 0.88);
  border: 1px solid rgba(56, 189, 248, 0.12);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.2);
}
:root .stats-card:hover {
  border-color: rgba(56, 189, 248, 0.3);
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.35);
}

/* ===== 浅色主题 ===== */
html.light .stats-card {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
}
html.light .stats-card:hover {
  border-color: #bfdbfe;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
}

/* ========== 顶部行 ========== */
.stats-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 14px;
}

/* ========== 图标容器 ========== */
.stats-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  border-radius: 10px;
}
html.light .stats-icon {
  background: inherit;
}

/* ========== 趋势标签 ========== */
.stats-trend {
  display: inline-flex;
  align-items: center;
  font-size: 11px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 4px;
}
.trend-up { color: #10b981; background: rgba(16,185,129,0.12); }
html.light .trend-up { color: #059669; background: #ecfdf5; }
.trend-down { color: #f59e0b; background: rgba(245,158,11,0.12); }
html.light .trend-down { color: #d97706; background: #fffbeb; }
.trend-alert { color: #ef4444; background: rgba(239,68,68,0.12); }
html.light .trend-alert { color: #dc2626; background: #fef2f2; }

/* ========== 大数字 ========== */
.stats-num {
  font-size: 34px;
  font-weight: 700;
  line-height: 1.1;
  margin-bottom: 4px;
  font-variant-numeric: tabular-nums;
}

/* ========== 标题 ========== */
.stats-label {
  font-size: 13px;
  font-weight: 500;
}
:root .stats-label { color: #8899aa; }
html.light .stats-label { color: #64748b; }

/* ========== 辅助文字 ========== */
.stats-sub {
  font-size: 12px;
  margin-top: 10px;
  padding-top: 10px;
}
:root .stats-sub {
  color: #6a7f94;
  border-top: 1px solid rgba(56, 189, 248, 0.08);
}
html.light .stats-sub {
  color: #94a3b8;
  border-top: 1px solid #f1f5f9;
}

/* ========== 响应式 ========== */
@media (max-width: 1200px) {
  .stats-grid { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 640px) {
  .stats-grid { grid-template-columns: 1fr; }
}
</style>
