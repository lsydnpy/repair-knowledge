<template>
  <div class="audit-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>审核管理</span>
          <div class="header-right">
            <el-select v-model="statusFilter" placeholder="状态" size="small" style="width:110px" clearable @change="loadData">
              <el-option label="待审核" :value="1" />
              <el-option label="已通过" :value="2" />
              <el-option label="已驳回" :value="3" />
            </el-select>
            <el-select v-model="typeFilter" placeholder="类型" size="small" style="width:110px" clearable @change="loadData">
              <el-option label="全部" :value="''" />
              <el-option label="知识库" value="knowledge" />
              <el-option label="案例" value="case" />
            </el-select>
            <el-button type="primary" size="small" @click="loadData">刷新</el-button>
          </div>
        </div>
      </template>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <el-link type="primary" :underline="false" @click="goDetail(row)" style="cursor:pointer">
              {{ row.title }}
            </el-link>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <el-tag :type="row.targetType === 'case' ? 'warning' : 'primary'" size="small">
              {{ row.targetType === 'case' ? '案例' : '知识' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="AI审核" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.aiReviewStatus === 1" type="info" size="small">审核中</el-tag>
            <el-tag v-else-if="row.aiReviewStatus === 2" type="success" size="small">已完成</el-tag>
            <el-tag v-else-if="row.aiReviewStatus === 3" type="danger" size="small">失败</el-tag>
            <span v-else style="color:#909399;font-size:12px">未审核</span>
          </template>
        </el-table-column>
        <el-table-column prop="uploaderName" label="上传人" width="100" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'warning' : row.status === 2 ? 'success' : 'danger'" size="small">
              {{ row.statusName || (row.auditStatus === 0 ? '待审核' : row.auditStatus === 1 ? '已通过' : '已拒绝') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="上传时间" width="180" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 1">
              <el-button type="success" size="small" @click="handleAudit(row, 1)">通过</el-button>
              <el-button type="danger" size="small" @click="handleAudit(row, 2)">拒绝</el-button>
            </template>
            <span v-else style="color:#909399;font-size:13px">已处理</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="empty" v-if="!loading && list.length === 0">
        <el-empty description="暂无待审核内容" />
      </div>
    </el-card>

    <el-dialog v-model="auditDialog" title="审核意见" width="450px">
      <el-input v-model="auditRemark" type="textarea" :rows="3" placeholder="请输入审核意见（选填）" />
      <template #footer>
        <el-button @click="auditDialog = false">取消</el-button>
        <el-button type="primary" @click="submitAudit">确认{{ auditAction === 1 ? '通过' : '拒绝' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getAuditList, submitAudit as submitAuditApi } from '@/api/knowledgebase'

const router = useRouter()

const list = ref([])
const loading = ref(false)
const typeFilter = ref('')
const statusFilter = ref('')
const auditDialog = ref(false)
const auditRemark = ref('')
const auditTarget = ref(null)
const auditAction = ref(1)

onMounted(() => loadData())

async function loadData() {
  loading.value = true
  try {
    const params = { page: 1, size: 50 }
    if (statusFilter.value !== '') {
      params.status = statusFilter.value
    }
    const res = await getAuditList(params)
    let records = (res.data.records || res.data || []).map(r => ({
      ...r,
      targetType: 'case',
      uploaderName: r.createByName,
      auditStatus: r.status
    }))
    if (typeFilter.value) {
      records = records.filter(row => row.targetType === typeFilter.value)
    }
    list.value = records
  } catch {} finally { loading.value = false }
}

function handleAudit(row, action) {
  auditTarget.value = row
  auditAction.value = action
  auditRemark.value = ''
  auditDialog.value = true
}

async function submitAudit() {
  try {
    await submitAuditApi({ caseId: auditTarget.value.id, action: auditAction.value, remark: auditRemark.value })
    auditTarget.value.status = auditAction.value === 1 ? 2 : 3
    auditTarget.value.statusName = auditAction.value === 1 ? '已通过' : '已驳回'
    ElMessage.success(auditAction.value === 1 ? '审核通过' : '已拒绝')
    auditDialog.value = false
  } catch (e) {
    ElMessage.error(e.message || '操作失败')
  }
}

function goDetail(row) {
  if (row.status === 1) {
    router.push(`/admin/audit/${row.id}`)
  }
}
</script>

<style scoped>
.audit-manage :deep(.el-card) {
  background: var(--panel-bg, rgba(10,18,30,0.92));
  border: 1px solid var(--border-color, rgba(0,212,255,0.18));
  border-radius: 14px;
  position: relative;
  overflow: hidden;
}
.audit-manage :deep(.el-card)::before {
  content: '';
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 1px;
  background: linear-gradient(90deg, transparent, var(--primary-blue, #00d4ff), transparent);
  opacity: 0.4;
}
.audit-manage :deep(.el-card__header) {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 24px;
  border-bottom: 1px solid var(--border-color, rgba(0,212,255,0.08));
  background: transparent;
}
.audit-manage :deep(.el-card__header) span {
  font-family: 'Rajdhani', sans-serif;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 0.5px;
  color: var(--text-color, #e2e8f0);
}
.audit-manage :deep(.el-card__body) { padding: 20px 24px; }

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

.audit-manage :deep(.el-table) {
  --el-table-bg-color: transparent;
  --el-table-header-text-color: var(--text-secondary, #334155);
  --el-table-row-hover-bg-color: var(--el-table-row-hover-bg-color, rgba(0,212,255,0.03));
}
.audit-manage :deep(.el-table thead th) {
  font-size: 10px;
  letter-spacing: 1.5px;
  text-transform: uppercase;
  color: var(--text-secondary, #334155);
  padding: 10px 14px;
  border-bottom: 1px solid var(--border-color, rgba(0,212,255,0.1));
  background: var(--el-table-header-bg-color, rgba(0,212,255,0.02));
}
.audit-manage :deep(.el-table tbody td) {
  font-size: 12.5px;
  color: var(--text-secondary, #64748b);
  padding: 11px 14px;
  border-bottom: 1px solid var(--border-color, rgba(0,212,255,0.04));
}
.audit-manage :deep(.el-table tbody tr:hover td) {
  background: var(--el-table-row-hover-bg-color, rgba(0,212,255,0.03));
  color: var(--text-color, #cbd5e1);
}
.audit-manage :deep(.el-table__row--striped td) {
  background: var(--el-table-row-bg-color-light, rgba(0,212,255,0.02));
}

.audit-manage :deep(.el-select) {
  --el-input-bg-color: var(--el-input-bg-color, rgba(0,212,255,0.04));
  --el-input-border-color: var(--border-color, rgba(0,212,255,0.15));
  --el-input-text-color: var(--text-color, #e2e8f0);
}
.audit-manage :deep(.el-select-dropdown) {
  background: var(--panel-bg, rgba(10,18,30,0.98));
  border-color: var(--border-color, rgba(0,212,255,0.18));
}
.audit-manage :deep(.el-select-option:hover) {
  background: var(--el-table-row-hover-bg-color, rgba(0,212,255,0.1));
}

.audit-manage :deep(.el-button--primary) {
  background: linear-gradient(135deg, #0ea5e9, var(--primary-blue, #00d4ff));
  border: none;
  box-shadow: 0 0 16px var(--glow-color, rgba(0,212,255,0.35));
}
.audit-manage :deep(.el-button--primary:hover) {
  box-shadow: 0 0 28px var(--glow-color, rgba(0,212,255,0.6));
}
.audit-manage :deep(.el-button--success) {
  background: linear-gradient(135deg, #059669, #10b981);
  border: none;
}
.audit-manage :deep(.el-button--danger) {
  background: linear-gradient(135deg, #dc2626, #ef4444);
  border: none;
}

.audit-manage :deep(.el-dialog) {
  --el-dialog-bg-color: var(--panel-bg, rgba(10,18,30,0.98));
  --el-dialog-border-color: var(--border-color, rgba(0,212,255,0.18));
  --el-dialog-title-color: var(--text-color, #e2e8f0);
}

.audit-manage :deep(.el-tag) {
  border-width: 1px;
}
.audit-manage :deep(.el-tag--primary) {
  background: var(--el-tag-bg-color, rgba(0,212,255,0.1));
  border-color: var(--border-color, rgba(0,212,255,0.25));
  color: var(--primary-blue, #00d4ff);
}
.audit-manage :deep(.el-tag--success) {
  background: rgba(16,185,129,0.1);
  border-color: rgba(16,185,129,0.25);
  color: #10b981;
}
.audit-manage :deep(.el-tag--warning) {
  background: rgba(245,158,11,0.1);
  border-color: rgba(245,158,11,0.25);
  color: #f59e0b;
}
.audit-manage :deep(.el-tag--danger) {
  background: rgba(239,68,68,0.1);
  border-color: rgba(239,68,68,0.25);
  color: #ef4444;
}

.empty { padding: 40px 0; }
.audit-manage :deep(.el-empty) {
  --el-empty-text-color: var(--text-secondary, #64748b);
}
</style>
