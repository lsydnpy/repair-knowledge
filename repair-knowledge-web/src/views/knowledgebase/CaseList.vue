<template>
  <div class="case-list-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <span>我的案例</span>
            <el-tag size="small" type="info" v-if="currentUserId">当前用户ID：{{ currentUserId }}</el-tag>
          </div>
          <div class="header-right">
            <el-select v-model="statusFilter" placeholder="状态筛选" size="small" style="width:120px" clearable @change="loadCases">
              <el-option label="待审核" :value="1" />
              <el-option label="已通过" :value="2" />
              <el-option label="已驳回" :value="3" />
            </el-select>
            <el-button type="primary" :icon="Plus" @click="$router.push('/knowledgebase/upload')">
              上传案例
            </el-button>
          </div>
        </div>
      </template>

      <div v-if="loading" v-loading="loading" class="loading-wrap" />

      <template v-else>
        <div v-if="cases.length === 0" class="empty">
          <el-empty description="还没有上传过案例">
            <el-button type="primary" @click="$router.push('/knowledgebase/upload')">去上传</el-button>
          </el-empty>
        </div>

        <div v-for="item in cases" :key="item.id" class="case-item" @click="goDetail(item.id)">
          <div class="case-top">
            <h3 class="case-title">{{ item.title }}</h3>
            <el-tag v-if="item.statusName" :type="item.status === 1 ? 'warning' : item.status === 2 ? 'success' : 'danger'" size="small">{{ item.statusName }}</el-tag>
            <el-tag v-else-if="item.auditStatus === 0" type="warning" size="small">待审核</el-tag>
            <el-tag v-else-if="item.auditStatus === 1" type="success" size="small">已通过</el-tag>
            <el-tag v-else type="danger" size="small">已拒绝</el-tag>
          </div>

          <div class="case-meta">
            <span v-if="item.deviceModel">
              <el-icon :size="14"><Monitor /></el-icon> {{ item.deviceModel }}
            </span>
            <span>
              <el-icon :size="14"><View /></el-icon> {{ item.viewCount }}
            </span>
            <span>{{ item.createTime }}</span>
          </div>

          <p class="case-desc">{{ item.faultDescription }}</p>

          <div class="case-tags">
            <el-tag size="small" type="info">{{ faultCategoryLabel(item.faultCategory) }}</el-tag>
            <el-tag size="small" :type="severityType(item.severity)">严重程度：{{ severityLabel(item.severity) }}</el-tag>
          </div>
        </div>

        <div class="pagination-wrap" v-if="total > pageSize">
          <el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize" v-model:current-page="page" @current-change="loadCases" />
        </div>
      </template>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { Plus, Monitor, View } from '@element-plus/icons-vue'
import { getMyCases } from '@/api/knowledgebase'

const router = useRouter()
const userStore = useUserStore()
const cases = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const statusFilter = ref('')
const currentUserId = computed(() => userStore.userInfo?.id || localStorage.getItem('user_id') || '')

onMounted(() => loadCases())

async function loadCases() {
  loading.value = true
  try {
    const res = await getMyCases({ page: page.value, pageSize: pageSize.value, auditStatus: statusFilter.value || undefined })
    cases.value = res.data.records
    total.value = res.data.total
  } catch {
    cases.value = []
  } finally {
    loading.value = false
  }
}

function goDetail(id) {
  router.push({ name: 'CaseDetail', params: { id } })
}

function faultCategoryLabel(cat) {
  const map = { mechanical: '机械故障', electrical: '电气故障', software: '软件故障', other: '其他' }
  return map[cat] || cat
}

function severityType(level) {
  const map = { 1: 'info', 2: 'warning', 3: 'danger', 4: 'danger' }
  return map[level] || 'info'
}

function severityLabel(level) {
  const map = { 1: '轻微', 2: '一般', 3: '严重', 4: '致命' }
  return map[level] || level
}
</script>

<style scoped>
.case-list-page {
  max-width: 900px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.header-left,
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.loading-wrap { min-height: 200px; }

.case-item {
  padding: 16px;
  border: 1px solid #EBEEF5;
  border-radius: 8px;
  margin-bottom: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.case-item:hover {
  border-color: #409EFF;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.1);
}

.case-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 8px;
}

.case-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-color, #303133);
  flex: 1;
  margin-right: 12px;
}

.case-meta {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 13px;
  color: var(--text-secondary, #909399);
  margin-bottom: 8px;
}

.case-meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.case-desc {
  font-size: 13px;
  color: var(--text-secondary, #606266);
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  margin-bottom: 10px;
}

.case-tags {
  display: flex;
  gap: 6px;
}

.empty { padding: 40px 0; }

.pagination-wrap {
  display: flex;
  justify-content: center;
  padding-top: 16px;
}

/* 深色主题 */
:root.dark .case-item,
.dark .case-item {
  background: rgba(30, 41, 59, 0.8);
  border-color: rgba(71, 85, 105, 0.3);
}

:root.dark .case-item:hover,
.dark .case-item:hover {
  border-color: #38bdf8;
}

:root.dark .case-title,
.dark .case-title {
  color: #f1f5f9;
}

:root.dark .case-meta,
.dark .case-meta {
  color: #94a3b8;
}

:root.dark .case-desc,
.dark .case-desc {
  color: #cbd5e1;
}
</style>
