<template>
  <div class="case-detail-page" v-loading="loading">
    <div class="detail-nav">
      <el-button text :icon="ArrowLeft" @click="$router.back()">返回案例列表</el-button>
    </div>

    <template v-if="detail">
      <el-card class="detail-card">
        <template #header>
          <div class="detail-header">
            <span class="detail-title">{{ detail.title }}</span>
            <el-tag v-if="detail.statusName" :type="detail.status === 1 ? 'warning' : detail.status === 2 ? 'success' : 'danger'">{{ detail.statusName }}</el-tag>
            <el-tag v-else-if="detail.auditStatus === 0" type="warning">待审核</el-tag>
            <el-tag v-else-if="detail.auditStatus === 1" type="success">已通过</el-tag>
            <el-tag v-else type="danger">已拒绝</el-tag>
          </div>
        </template>

        <div class="meta-grid">
          <div class="meta-item" v-if="detail.uploaderName">
            <span class="meta-label">上传人</span>
            <span class="meta-value">{{ detail.uploaderName }}</span>
          </div>
          <div class="meta-item" v-if="detail.deviceModel">
            <span class="meta-label">设备型号</span>
            <span class="meta-value">{{ detail.deviceModel }}</span>
          </div>
          <div class="meta-item" v-if="detail.deviceType">
            <span class="meta-label">设备类型</span>
            <span class="meta-value">{{ detail.deviceType }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">故障类别</span>
            <span class="meta-value">{{ faultCategoryLabel }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">严重程度</span>
            <span class="meta-value">
              <el-rate :model-value="detail.severity" disabled show-text :texts="['轻微', '一般', '严重', '致命']" :max="4" />
            </span>
          </div>
          <div class="meta-item">
            <span class="meta-label">上传时间</span>
            <span class="meta-value">{{ detail.createTime }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">浏览次数</span>
            <span class="meta-value">{{ detail.viewCount }}</span>
          </div>
        </div>

        <div class="section">
          <h3 class="section-title">故障描述</h3>
          <div class="section-content" v-html="renderMarkdown(detail.faultDescription)"></div>
        </div>

        <div class="section" v-if="detail.faultAnalysis">
          <h3 class="section-title">故障分析</h3>
          <div class="section-content analysis-content" v-html="renderMarkdown(detail.faultAnalysis)"></div>
        </div>

        <div class="section">
          <h3 class="section-title">解决方法</h3>
          <div class="section-content solution-content" v-html="renderMarkdown(detail.solution)"></div>
        </div>

        <div class="section">
          <h3 class="section-title">附件文件</h3>
          <FilePreview :files="detail.files || []" />
        </div>

        <div class="section" v-if="detail.auditRemark">
          <h3 class="section-title">审核意见</h3>
          <el-alert :title="detail.auditRemark" type="success" :closable="false" />
        </div>
      </el-card>
    </template>

    <el-empty v-else-if="!loading" description="案例不存在" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import { getCaseDetail } from '@/api/knowledgebase'
import FilePreview from '@/components/knowledge/FilePreview.vue'
import DOMPurify from 'dompurify'

const route = useRoute()
const loading = ref(true)
const detail = ref(null)

onMounted(async () => {
  try {
    const caseId = Number(route.params.id)
    if (Number.isNaN(caseId)) throw new Error('无效的案例ID')
    const res = await getCaseDetail(caseId)
    detail.value = res.data
  } catch {}
  loading.value = false
})

const faultCategoryLabel = computed(() => {
  const map = { mechanical: '机械故障', electrical: '电气故障', software: '软件故障', other: '其他' }
  return map[detail.value?.faultCategory] || detail.value?.faultCategory || ''
})

function renderMarkdown(text) {
  if (!text) return ''
  const html = text
    .replace(/!\[([^\]]*)\]\(([^)]+)\)/g, '<img src="$2" alt="$1" class="content-image" />')
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/\n/g, '<br>')
  return DOMPurify.sanitize(html, { ADD_TAGS: ['img'], ADD_ATTR: ['src', 'alt', 'class'] })
}
</script>

<style scoped>
.case-detail-page {
  max-width: 800px;
  margin: 0 auto;
}

.detail-nav { margin-bottom: 16px; }

.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.detail-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-color, #303133);
}

.meta-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 24px;
  padding: 16px;
  background: var(--info-bg, #F5F7FA);
  border-radius: 8px;
  margin-bottom: 20px;
  border: 1px solid var(--border-color, rgba(0, 0, 0, 0.06));
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
}

.meta-label { color: var(--text-secondary, #909399); white-space: nowrap; }
.meta-value { color: var(--text-color, #303133); font-weight: 500; }

.section {
  margin-bottom: 20px;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--heading-color, #303133);
  margin-bottom: 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border-color, #EBEEF5);
}

.section-content {
  font-size: 14px;
  color: var(--text-color, #606266);
  line-height: 1.8;
  white-space: pre-wrap;
}

.analysis-content {
  background: var(--analysis-bg, #f0f9eb);
  padding: 16px;
  border-radius: 8px;
  color: var(--text-color, #333);
}

.solution-content {
  background: var(--solution-bg, #ecf5ff);
  padding: 16px;
  border-radius: 8px;
  color: var(--text-color, #333);
}

/* 深色主题 */
:root.dark .case-detail-page,
.dark .case-detail-page {
  --info-bg: rgba(30, 41, 59, 0.8);
  --text-color: #e2e8f0;
  --text-secondary: #94a3b8;
  --heading-color: #f1f5f9;
  --border-color: rgba(71, 85, 105, 0.3);
  --analysis-bg: rgba(16, 185, 129, 0.1);
  --solution-bg: rgba(59, 130, 246, 0.1);
}

:root.dark .meta-grid,
.dark .meta-grid {
  background: rgba(30, 41, 59, 0.8);
  border-color: rgba(71, 85, 105, 0.3);
}

:root.dark .meta-label,
.dark .meta-label {
  color: #94a3b8;
}

:root.dark .meta-value,
.dark .meta-value {
  color: #e2e8f0;
}

:root.dark .section-title,
.dark .section-title {
  color: #f1f5f9;
  border-bottom-color: rgba(71, 85, 105, 0.3);
}

:root.dark .section-content,
.dark .section-content {
  color: #cbd5e1;
}

:root.dark .analysis-content,
.dark .analysis-content {
  background: rgba(16, 185, 129, 0.12);
  color: #e2e8f0;
}

:root.dark .solution-content,
.dark .solution-content {
  background: rgba(59, 130, 246, 0.12);
  color: #e2e8f0;
}

/* 图片样式 */
.section-content :deep(img),
.content-image {
  max-width: 100%;
  height: auto;
  max-height: 400px;
  border-radius: 8px;
  margin: 12px 0;
  cursor: pointer;
  transition: transform 0.2s;
  box-shadow: 0 2px 8px var(--img-shadow, rgba(0, 0, 0, 0.1));
}

.section-content :deep(img):hover,
.content-image:hover {
  transform: scale(1.02);
}

:root.dark .section-content :deep(img),
.dark .section-content :deep(img),
:root.dark .content-image,
.dark .content-image {
  box-shadow: 0 2px 8px var(--img-shadow, rgba(0, 0, 0, 0.3));
}
</style>
