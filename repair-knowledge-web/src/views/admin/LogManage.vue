<template>
  <div class="log-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>操作日志</span>
          <div class="header-right">
            <el-select v-model="moduleFilter" placeholder="模块" size="small" style="width:110px" clearable @change="loadData">
              <el-option label="全部" :value="''" />
              <el-option label="用户" value="user" />
              <el-option label="知识" value="knowledge" />
              <el-option label="流程" value="workflow" />
              <el-option label="系统" value="system" />
            </el-select>
            <el-date-picker v-model="dateRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" size="small" style="width:240px" @change="loadData" />
          </div>
        </div>
      </template>

      <el-table :data="logs" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="用户" width="120" />
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            {{ actionTypeLabel(row.actionType) }}
          </template>
        </el-table-column>
        <el-table-column label="模块" width="100">
          <template #default="{ row }">
            {{ actionModule(row.actionType) }}
          </template>
        </el-table-column>
        <el-table-column prop="actionDesc" label="描述" min-width="240" show-overflow-tooltip />
        <el-table-column prop="ipAddress" label="IP地址" width="130" />
        <el-table-column prop="createTime" label="时间" width="170">
          <template #default="{ row }">
            {{ formatDateTime(row.createTime) }}
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize" v-model:current-page="page" @current-change="loadData" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getOperationLogs } from '@/api/system'

const logs = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const moduleFilter = ref('')
const dateRange = ref(null)

onMounted(() => loadData())

function formatDateTime(dt) {
  if (!dt) return ''
  return dt.replace('T', ' ').substring(0, 19)
}

function actionTypeLabel(type) {
  const map = {
    'LOGIN': '登录',
    'LOGOUT': '登出',
    'CREATE': '新增',
    'UPDATE': '修改',
    'DELETE': '删除',
    'SEARCH': '检索',
    'CHAT': '对话',
    'CASE_SUBMIT': '提交案例',
    'CASE_REVIEW': '审核案例',
    'PLAN_GENERATE': '生成方案'
  }
  return map[type] || type
}

function actionModule(type) {
  if (['LOGIN', 'LOGOUT'].includes(type)) return '用户'
  if (['CASE_SUBMIT', 'CASE_REVIEW'].includes(type)) return '案例'
  if (['PLAN_GENERATE'].includes(type)) return '流程'
  if (['SEARCH', 'CHAT'].includes(type)) return '知识'
  if (['CREATE', 'UPDATE', 'DELETE'].includes(type)) return '系统'
  return '系统'
}

async function loadData() {
  loading.value = true
  try {
    const res = await getOperationLogs({ page: page.value, pageSize: pageSize.value, module: moduleFilter.value || undefined })
    logs.value = res.data.records
    total.value = res.data.total
  } catch {} finally { loading.value = false }
}
</script>

<style scoped>
.log-manage :deep(.el-card) {
  background: var(--panel-bg, rgba(10,18,30,0.92));
  border: 1px solid var(--border-color, rgba(0,212,255,0.18));
  border-radius: 14px;
  position: relative;
  overflow: hidden;
}
.log-manage :deep(.el-card)::before {
  content: '';
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 1px;
  background: linear-gradient(90deg, transparent, var(--primary-blue, #00d4ff), transparent);
  opacity: 0.4;
}
.log-manage :deep(.el-card__header) {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 24px;
  border-bottom: 1px solid var(--border-color, rgba(0,212,255,0.08));
  background: transparent;
}
.log-manage :deep(.el-card__header) span {
  font-family: 'Rajdhani', sans-serif;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 0.5px;
  color: var(--text-color, #e2e8f0);
}
.log-manage :deep(.el-card__body) { padding: 20px 24px; }

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
.header-right {
  display: flex;
  gap: 8px;
  align-items: center;
}

.log-manage :deep(.el-table) {
  --el-table-bg-color: transparent;
  --el-table-header-text-color: var(--text-secondary, #334155);
  --el-table-row-hover-bg-color: var(--el-table-row-hover-bg-color, rgba(0,212,255,0.03));
}
.log-manage :deep(.el-table thead th) {
  font-size: 10px;
  letter-spacing: 1.5px;
  text-transform: uppercase;
  color: var(--text-secondary, #334155);
  padding: 10px 14px;
  border-bottom: 1px solid var(--border-color, rgba(0,212,255,0.1));
  background: var(--el-table-header-bg-color, rgba(0,212,255,0.02));
}
.log-manage :deep(.el-table tbody td) {
  font-size: 12.5px;
  color: var(--text-secondary, #64748b);
  padding: 11px 14px;
  border-bottom: 1px solid var(--border-color, rgba(0,212,255,0.04));
}
.log-manage :deep(.el-table tbody tr:hover td) {
  background: var(--el-table-row-hover-bg-color, rgba(0,212,255,0.03));
  color: var(--text-color, #cbd5e1);
}
.log-manage :deep(.el-table__row--striped td) {
  background: var(--el-table-row-bg-color-light, rgba(0,212,255,0.02));
}

.log-manage :deep(.el-select) {
  --el-input-bg-color: var(--el-input-bg-color, rgba(0,212,255,0.04));
  --el-input-border-color: var(--border-color, rgba(0,212,255,0.15));
  --el-input-text-color: var(--text-color, #e2e8f0);
}
.log-manage :deep(.el-select-dropdown) {
  background: var(--panel-bg, rgba(10,18,30,0.98));
  border-color: var(--border-color, rgba(0,212,255,0.18));
}
.log-manage :deep(.el-select-option:hover) {
  background: var(--el-table-row-hover-bg-color, rgba(0,212,255,0.1));
}

.log-manage :deep(.el-date-picker) {
  --el-input-bg-color: var(--el-input-bg-color, rgba(0,212,255,0.04));
  --el-input-border-color: var(--border-color, rgba(0,212,255,0.15));
  --el-input-text-color: var(--text-color, #e2e8f0);
}
.log-manage :deep(.el-picker-panel) {
  background: var(--panel-bg, rgba(10,18,30,0.98));
  border-color: var(--border-color, rgba(0,212,255,0.18));
}

.log-manage :deep(.el-tag) {
  border-width: 1px;
}
.log-manage :deep(.el-tag--success) {
  background: rgba(16,185,129,0.1);
  border-color: rgba(16,185,129,0.25);
  color: #10b981;
}
.log-manage :deep(.el-tag--danger) {
  background: rgba(239,68,68,0.1);
  border-color: rgba(239,68,68,0.25);
  color: #ef4444;
}

.log-manage :deep(.el-pagination) {
  --el-pagination-bg-color: transparent;
  --el-pagination-button-bg-color: var(--el-pagination-button-bg-color, rgba(0,212,255,0.06));
  --el-pagination-button-border-color: var(--border-color, rgba(0,212,255,0.15));
  --el-pagination-button-text-color: var(--text-secondary, #64748b);
  --el-pagination-button-active-bg-color: var(--el-pagination-button-active-bg-color, rgba(0,212,255,0.15));
  --el-pagination-button-active-text-color: var(--primary-blue, #00d4ff);
  --el-pagination-button-active-border-color: var(--border-color, rgba(0,212,255,0.4));
}

.pagination-wrap {
  display: flex;
  justify-content: center;
  padding-top: 20px;
}
</style>
