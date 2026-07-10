<template>
  <div class="feedback-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>用户反馈</span>
          <div class="header-right">
            <el-select v-model="sourceFilter" placeholder="来源" size="small" style="width:110px" clearable @change="loadData">
              <el-option label="全部" :value="''" />
              <el-option label="检索结果" value="0" />
              <el-option label="AI对话" value="1" />
              <el-option label="作业方案" value="2" />
            </el-select>
            <el-select v-model="ratingFilter" placeholder="评分" size="small" style="width:100px" clearable @change="loadData">
              <el-option label="全部" :value="''" />
              <el-option label="好评" value="3" />
              <el-option label="一般" value="2" />
              <el-option label="差评" value="1" />
            </el-select>
          </div>
        </div>
      </template>

      <div v-loading="loading">
        <div v-if="records.length === 0" class="empty">
          <el-empty description="暂无反馈数据" />
        </div>

        <div v-for="item in records" :key="item.id" class="feedback-card">
          <div class="fb-top">
            <div class="fb-top-left">
              <div class="fb-stars">
                <span v-for="i in 5" :key="i" class="star-icon" :class="starClass(item.rating, i)">★</span>
              </div>
              <span class="fb-source-badge" :class="'src-' + item.sourceType">{{ item.sourceTypeName }}</span>
            </div>
            <span class="fb-meta">{{ item.createByName || '匿名' }} · {{ formatTime(item.createTime) }}</span>
          </div>
          <div class="fb-comment" v-if="item.comment">{{ item.comment }}</div>
          <div class="fb-empty-comment" v-else>（用户未填写评论）</div>
        </div>

        <div class="pagination-wrap" v-if="total > pageSize">
          <el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize" v-model:current-page="page" @current-change="loadData" />
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getFeedbackList } from '@/api/system'

const records = ref([])
const loading = ref(false)
const sourceFilter = ref('')
const ratingFilter = ref('')
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

function starClass(rating, index) {
  if (index <= rating) {
    if (rating <= 1) return 'star-low'
    if (rating <= 2) return 'star-mid'
    return 'star-high'
  }
  return 'star-empty'
}

function formatTime(t) {
  if (!t) return ''
  return t.replace('T', ' ').replace(/\.\d+$/, '')
}

async function loadData() {
  loading.value = true
  try {
    const params = {
      page: page.value,
      pageSize: pageSize.value,
      sourceType: sourceFilter.value || undefined,
      rating: ratingFilter.value || undefined,
    }
    const res = await getFeedbackList(params)
    records.value = res.data.records
    total.value = res.data.total
  } catch {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
/* ========== 页面容器 ========== */
.feedback-page {
  --fb-card-bg: rgba(15, 25, 40, 0.88);
  --fb-card-border: rgba(56, 189, 248, 0.12);
  --fb-card-shadow: 0 2px 12px rgba(0, 0, 0, 0.25);
  --fb-comment-bg: rgba(0, 212, 255, 0.03);
  --fb-text-comment: #e2e8f0;
  --fb-text-meta: #8899aa;
  --fb-text-empty: #6a7f94;
}

html.light .feedback-page {
  --fb-card-bg: #ffffff;
  --fb-card-border: #e2e8f0;
  --fb-card-shadow: 0 1px 6px rgba(0, 0, 0, 0.06);
  --fb-comment-bg: #f8fafc;
  --fb-text-comment: #334155;
  --fb-text-meta: #6b7280;
  --fb-text-empty: #9ca3af;
}

/* ========== 卡片头部 ========== */
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.card-header span {
  font-size: 16px;
  font-weight: 700;
}
:root .card-header span { color: #e8f3ff; }
html.light .card-header span { color: #1e293b; }

.header-right {
  display: flex;
  gap: 8px;
}

/* ========== 反馈卡片 ========== */
.feedback-card {
  background: var(--fb-card-bg);
  border: 1px solid var(--fb-card-border);
  border-radius: 10px;
  padding: 20px 22px;
  margin-bottom: 14px;
  box-shadow: var(--fb-card-shadow);
  transition: box-shadow 0.2s, border-color 0.2s;
}
.feedback-card:hover {
  border-color: rgba(56, 189, 248, 0.3);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.3);
}
html.light .feedback-card:hover {
  border-color: #bfdbfe;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
}

/* ========== 顶部行 ========== */
.fb-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}
.fb-top-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

/* ========== 星级 ========== */
.fb-stars {
  display: flex;
  gap: 1px;
}
.star-icon {
  font-size: 18px;
  line-height: 1;
}
.star-high  { color: #22c55e; }
.star-mid   { color: #f59e0b; }
.star-low   { color: #ef4444; }
.star-empty { color: #d1d5db; }

/* ========== 来源标签（纯文字，非 el-tag） ========== */
.fb-source-badge {
  font-size: 12px;
  font-weight: 500;
  padding: 2px 10px;
  border-radius: 4px;
  line-height: 1.4;
}
:root .fb-source-badge {
  background: rgba(56, 189, 248, 0.1);
  color: #7dd3fc;
}
html.light .fb-source-badge {
  background: #f1f5f9;
  color: #475569;
}
.src-0 { }
:root .src-0 { background: rgba(100, 116, 139, 0.15); color: #94a3b8; }
html.light .src-0 { background: #f1f5f9; color: #64748b; }
.src-1 { }
:root .src-1 { background: rgba(245, 158, 11, 0.12); color: #fbbf24; }
html.light .src-1 { background: #fffbeb; color: #b45309; }
.src-2 { }
:root .src-2 { background: rgba(59, 130, 246, 0.12); color: #93c5fd; }
html.light .src-2 { background: #eff6ff; color: #2563eb; }

/* ========== 元信息 ========== */
.fb-meta {
  font-size: 13px;
  color: var(--fb-text-meta);
  white-space: nowrap;
}

/* ========== 评价正文（纯文字，无装饰） ========== */
.fb-comment {
  font-size: 15px;
  color: var(--fb-text-comment);
  margin-top: 14px;
  line-height: 1.7;
  padding: 12px 14px;
  background: var(--fb-comment-bg);
  border-radius: 6px;
}

.fb-empty-comment {
  font-size: 14px;
  color: var(--fb-text-empty);
  margin-top: 12px;
  font-style: italic;
}

/* ========== 空状态 / 分页 ========== */
.empty { padding: 40px 0; }
.pagination-wrap {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}
</style>
