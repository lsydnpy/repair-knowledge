<template>
  <div class="records-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>我的检修记录</span>
          <el-select v-model="statusFilter" placeholder="筛选状态" size="small" style="width: 130px" @change="loadRecords">
            <el-option label="全部记录" :value="''" />
            <el-option label="进行中" :value="0" />
            <el-option label="已完成" :value="1" />
            <el-option label="已中止" :value="2" />
          </el-select>
        </div>
      </template>

      <div v-loading="loading">
        <div v-if="records.length === 0" class="empty-state">
          <div class="empty-illustration">
            <!-- 主插画：工具箱 -->
            <div class="toolbox">
              <svg width="120" height="100" viewBox="0 0 120 100" fill="none">
                <!-- 工具箱主体 -->
                <rect x="20" y="35" width="80" height="50" rx="6" fill="url(#boxGradient)" stroke="var(--illustration-stroke, #475569)" stroke-width="1.5"/>
                <rect x="15" y="30" width="90" height="12" rx="4" fill="var(--illustration-top, #64748b)" stroke="var(--illustration-stroke, #475569)" stroke-width="1.5"/>
                <!-- 提手 -->
                <path d="M45 30 V20 Q60 12 75 20 V30" stroke="var(--illustration-stroke, #475569)" stroke-width="2" fill="none"/>
                <!-- 内部工具线条 -->
                <line x1="35" y1="50" x2="55" y2="50" stroke="var(--illustration-detail, #94a3b8)" stroke-width="1.5" stroke-linecap="round"/>
                <line x1="35" y1="58" x2="50" y2="58" stroke="var(--illustration-detail, #94a3b8)" stroke-width="1.5" stroke-linecap="round"/>
                <circle cx="75" cy="55" r="8" stroke="var(--illustration-detail, #94a3b8)" stroke-width="1.5" fill="none"/>
                <defs>
                  <linearGradient id="boxGradient" x1="20" y1="35" x2="20" y2="85">
                    <stop offset="0%" stop-color="var(--illustration-main, #94a3b8)"/>
                    <stop offset="100%" stop-color="var(--illustration-main-end, #64748b)"/>
                  </linearGradient>
                </defs>
              </svg>
            </div>
            <!-- 装饰元素：火花塞 -->
            <div class="deco-spark">
              <svg width="32" height="40" viewBox="0 0 32 40" fill="none">
                <rect x="12" y="2" width="8" height="12" rx="2" stroke="var(--deco-color, #64748b)" stroke-width="1.5" fill="none"/>
                <path d="M16 14 L16 24" stroke="var(--deco-color, #64748b)" stroke-width="1.5"/>
                <path d="M12 24 L16 32 L20 24" stroke="var(--deco-color, #64748b)" stroke-width="1.5" fill="none"/>
              </svg>
            </div>
            <!-- 装饰元素：扳手 -->
            <div class="deco-wrench">
              <svg width="36" height="36" viewBox="0 0 36 36" fill="none">
                <path d="M8 28 L20 16" stroke="var(--deco-color, #64748b)" stroke-width="2" stroke-linecap="round"/>
                <circle cx="24" cy="12" r="6" stroke="var(--deco-color, #64748b)" stroke-width="1.5" fill="none"/>
                <path d="M20 16 L28 8" stroke="var(--deco-color, #64748b)" stroke-width="2" stroke-linecap="round"/>
              </svg>
            </div>
          </div>
          <h3 class="empty-title">暂无检修记录</h3>
          <p class="empty-desc">开始您的第一次设备检修吧</p>
          <el-button type="primary" size="default" @click="$router.push('/knowledgebase/upload')">
            <el-icon><Upload /></el-icon> 上传检修案例
          </el-button>
        </div>

        <div v-for="item in records" :key="item.id" class="record-item" @click="goDetail(item.id)">
          <div class="record-top">
            <div class="record-title">
              <el-icon :size="18" color="#409EFF"><List /></el-icon>
              <span>{{ item.processName }}</span>
            </div>
            <el-tag v-if="item.status === 0" type="warning" size="small">进行中</el-tag>
            <el-tag v-else-if="item.status === 1" type="success" size="small">已完成</el-tag>
            <el-tag v-else type="info" size="small">已中止</el-tag>
          </div>

          <div class="record-meta">
            <span v-if="item.deviceModel">
              <el-icon :size="14"><Monitor /></el-icon> {{ item.deviceModel }}
            </span>
            <span>进度：{{ item.currentStep }}/{{ item.totalSteps }} 步</span>
            <span>{{ item.startTime }}</span>
            <span v-if="item.endTime">→ {{ item.endTime }}</span>
          </div>

          <div class="record-progress-bar">
            <div class="progress-fill" :style="{ width: (item.currentStep / item.totalSteps * 100) + '%' }" />
          </div>

          <div class="record-remark" v-if="item.remark">
            📝 {{ item.remark }}
          </div>
        </div>

        <div class="pagination-wrap" v-if="total > pageSize">
          <el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize" v-model:current-page="page" @current-change="loadRecords" />
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { List, Monitor, Upload } from '@element-plus/icons-vue'
import { getMyRecords } from '@/api/workflow'

const router = useRouter()
const records = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const statusFilter = ref('')

onMounted(() => loadRecords())

async function loadRecords() {
  loading.value = true
  try {
    const res = await getMyRecords({ page: page.value, pageSize: pageSize.value, status: statusFilter.value || undefined })
    records.value = res.data.records
    total.value = res.data.total
  } catch {
    records.value = []
  } finally {
    loading.value = false
  }
}

function goDetail(id) {
  router.push(`/workflow/record/${id}`)
}
</script>

<style scoped>
.records-page {
  max-width: 900px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.record-item {
  padding: 16px;
  border: 1px solid var(--border-color, #EBEEF5);
  border-radius: 8px;
  margin-bottom: 12px;
  cursor: pointer;
  transition: all 0.2s;
  background: var(--card-bg, #fff);
}

.record-item:hover {
  border-color: #409EFF;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.1);
}

.record-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.record-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  color: var(--text-color, #303133);
}

.record-meta {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 13px;
  color: var(--text-secondary, #909399);
  margin-bottom: 10px;
}

.record-meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.record-progress-bar {
  height: 4px;
  background: var(--progress-bg, #EBEEF5);
  border-radius: 2px;
  overflow: hidden;
  margin-bottom: 8px;
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, #67C23A, #409EFF);
  border-radius: 2px;
  transition: width 0.3s;
}

.record-remark {
  font-size: 13px;
  color: var(--text-color, #606266);
  background: var(--remark-bg, #F5F7FA);
  padding: 6px 10px;
  border-radius: 4px;
}

/* 深色主题 */
:root.dark .record-item,
.dark .record-item {
  background: rgba(30, 41, 59, 0.8);
  border-color: rgba(71, 85, 105, 0.3);
}

:root.dark .record-title,
.dark .record-title {
  color: #f1f5f9;
}

:root.dark .record-meta,
.dark .record-meta {
  color: #94a3b8;
}

:root.dark .record-progress-bar,
.dark .record-progress-bar {
  background: rgba(71, 85, 105, 0.3);
}

:root.dark .record-remark,
.dark .record-remark {
  background: rgba(51, 65, 85, 0.3);
  color: #cbd5e1;
}

.empty {
  padding: 40px 0;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 60px 20px;
  text-align: center;
}

.empty-illustration {
  position: relative;
  width: 160px;
  height: 140px;
  margin-bottom: 24px;
}

.toolbox {
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
}

.deco-spark {
  position: absolute;
  top: 10px;
  right: 10px;
  opacity: 0.6;
  animation: float 3s ease-in-out infinite;
}

.deco-wrench {
  position: absolute;
  bottom: 15px;
  left: 10px;
  opacity: 0.6;
  animation: float 3s ease-in-out infinite 0.5s;
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-5px); }
}

.empty-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-color, #303133);
  margin: 0 0 8px 0;
}

.empty-desc {
  font-size: 14px;
  color: var(--text-secondary, #909399);
  margin: 0 0 20px 0;
}

/* 深色主题 */
:root.dark .empty-state,
.dark .empty-state {
  --illustration-main: #94a3b8;
  --illustration-main-end: #64748b;
  --illustration-top: #64748b;
  --illustration-stroke: #475569;
  --illustration-detail: #94a3b8;
  --deco-color: #64748b;
}

:root.dark .empty-title,
.dark .empty-title {
  color: #f1f5f9;
}

:root.dark .empty-desc,
.dark .empty-desc {
  color: #94a3b8;
}

.pagination-wrap {
  display: flex;
  justify-content: center;
  padding-top: 16px;
}
</style>
