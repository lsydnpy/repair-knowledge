<template>
  <div class="knowledge-detail" v-loading="loading">
    <div class="detail-nav">
      <el-button text :icon="ArrowLeft" @click="$router.back()">
        返回检索结果
      </el-button>
    </div>

    <template v-if="detail">
      <el-card class="detail-card">
        <div class="detail-header">
          <h1 class="detail-title">{{ detail.title }}</h1>
          <div class="detail-meta">
            <el-tag size="small" type="success" v-if="detail.category === 'manual'">维修手册</el-tag>
            <el-tag size="small" type="warning" v-else-if="detail.category === 'case'">检修案例</el-tag>
            <el-tag size="small" type="info" v-else>技术规范</el-tag>
            <el-tag size="small" type="primary" v-if="detail.source === 'user'">用户上传</el-tag>
          </div>
        </div>

        <div class="detail-info">
          <div class="info-item" v-if="detail.deviceModel">
            <span class="info-label">设备型号</span>
            <span class="info-value">{{ detail.deviceModel }}</span>
          </div>
          <div class="info-item" v-if="detail.deviceType">
            <span class="info-label">设备类型</span>
            <span class="info-value">{{ detail.deviceType }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">浏览量</span>
            <span class="info-value">{{ detail.viewCount }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">下载量</span>
            <span class="info-value">{{ detail.downloadCount }}</span>
          </div>
          <div class="info-item" v-if="detail.tags">
            <span class="info-label">标签</span>
            <span class="info-value">
              <el-tag size="small" v-for="tag in tagList" :key="tag" class="d-tag">{{ tag }}</el-tag>
            </span>
          </div>
          <div class="info-item">
            <span class="info-label">更新时间</span>
            <span class="info-value">{{ detail.updateTime }}</span>
          </div>
        </div>

        <div class="detail-content">
          <div class="content-rendered" v-html="renderedContent"></div>
        </div>
      </el-card>

      <el-card class="files-card" v-if="detail.files && detail.files.length > 0">
        <template #header>
          <span>附件文件</span>
        </template>
        <FilePreview :files="detail.files" />
      </el-card>
    </template>

    <el-empty v-else-if="!loading" description="知识不存在" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import FilePreview from '@/components/knowledge/FilePreview.vue'
import { getKnowledgeDetail } from '@/api/knowledge'
import DOMPurify from 'dompurify'

const route = useRoute()
const loading = ref(true)
const detail = ref(null)

onMounted(async () => {
  try {
    const res = await getKnowledgeDetail(route.params.id)
    detail.value = res.data
  } catch {
    detail.value = null
  } finally {
    loading.value = false
  }
})

const tagList = computed(() => {
  return detail.value?.tags ? detail.value.tags.split(',') : []
})

const renderedContent = computed(() => {
  if (!detail.value?.content) return '<p>暂无内容</p>'
  const html = detail.value.content
    .replace(/^# (.+)$/gm, '<h1>$1</h1>')
    .replace(/^## (.+)$/gm, '<h2>$1</h2>')
    .replace(/^### (.+)$/gm, '<h3>$1</h3>')
    .replace(/^#### (.+)$/gm, '<h4>$1</h4>')
    .replace(/^- (.+)$/gm, '<li>$1</li>')
    .replace(/(<li>.*<\/li>\n?)+/g, '<ul>$&</ul>')
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/!\[([^\]]*)\]\(([^)]+)\)/g, '<img src="$2" alt="$1" class="content-image" />')
    .replace(/\[([^\]]+)\]\(([^)]+)\)/g, '<a href="$2" target="_blank">$1</a>')
    .replace(/\n\n/g, '</p><p>')
    .replace(/^(?!<[hulao])/gm, '<p>')
  return DOMPurify.sanitize(html, { ADD_TAGS: ['img'], ADD_ATTR: ['src', 'alt', 'class'] })
})
</script>

<style scoped>
.knowledge-detail {
  max-width: 900px;
  margin: 0 auto;
}

.detail-nav {
  margin-bottom: 16px;
}

.detail-card {
  margin-bottom: 20px;
}

.detail-header {
  margin-bottom: 20px;
}

.detail-title {
  font-size: 22px;
  color: #303133;
  margin-bottom: 12px;
  line-height: 1.4;
}

.detail-meta {
  display: flex;
  gap: 8px;
}

.detail-info {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 24px;
  padding: 16px;
  background: var(--info-bg, rgba(245, 247, 250, 0.9));
  border-radius: 8px;
  margin-bottom: 20px;
  border: 1px solid var(--border-color, rgba(0, 0, 0, 0.06));
}

.info-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.info-label {
  font-size: 13px;
  color: var(--text-secondary, #909399);
  white-space: nowrap;
}

.info-value {
  font-size: 13px;
  color: var(--text-color, #303133);
  font-weight: 500;
}

.d-tag {
  margin-right: 4px;
}

.detail-content {
  line-height: 1.8;
  font-size: 15px;
  color: var(--text-color, #303133);
}

.content-rendered h1 {
  font-size: 24px;
  margin: 20px 0 12px;
  color: var(--heading-color, #1D2B3E);
  font-weight: 700;
}

.content-rendered h2 {
  font-size: 20px;
  margin: 18px 0 10px;
  color: var(--heading-color, #303133);
  font-weight: 600;
}

.content-rendered h3 {
  font-size: 17px;
  margin: 14px 0 8px;
  color: var(--heading-color, #303133);
  font-weight: 600;
}

.content-rendered p {
  margin-bottom: 10px;
}

.content-rendered ul {
  padding-left: 20px;
  margin-bottom: 10px;
}

.content-rendered li {
  margin-bottom: 4px;
}

.content-rendered strong {
  font-weight: 600;
}

.content-rendered img {
  max-width: 100%;
  height: auto;
  max-height: 400px;
  border-radius: 8px;
  margin: 12px 0;
  box-shadow: 0 2px 8px var(--img-shadow, rgba(0, 0, 0, 0.1));
}

.files-card {
  margin-bottom: 20px;
}

/* 深色主题 */
:root.dark .detail-info,
.dark .detail-info {
  background: var(--info-bg, rgba(30, 41, 59, 0.8));
  border-color: var(--border-color, rgba(71, 85, 105, 0.3));
}

:root.dark .info-label,
.dark .info-label {
  color: var(--text-secondary, #94a3b8);
}

:root.dark .info-value,
.dark .info-value {
  color: var(--text-color, #f1f5f9);
}

:root.dark .detail-content,
.dark .detail-content {
  color: var(--text-color, #e2e8f0);
}

:root.dark .content-rendered h1,
.dark .content-rendered h1,
:root.dark .content-rendered h2,
.dark .content-rendered h2,
:root.dark .content-rendered h3,
.dark .content-rendered h3 {
  color: var(--heading-color, #f8fafc);
}

:root.dark .content-rendered img,
.dark .content-rendered img {
  box-shadow: 0 2px 8px var(--img-shadow, rgba(0, 0, 0, 0.3));
}
</style>
