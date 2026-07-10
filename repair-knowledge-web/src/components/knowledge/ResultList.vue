<template>
  <div class="result-list">
    <div v-if="loading" class="result-loading">
      <el-skeleton :rows="3" animated />
    </div>

    <template v-else-if="records.length === 0">
      <el-empty description="暂无检索结果，试试其他关键词" />
    </template>

    <template v-else>
      <div class="result-item" v-for="item in records" :key="item.id + '-' + (item.dataType || 'knowledge')">
        <div class="item-header">
          <h3 class="item-title" @click="goDetail(item)">{{ item.title }}</h3>
          <div class="item-badges">
            <el-tag size="small" type="success" v-if="item.category === 'manual'">手册</el-tag>
            <el-tag size="small" type="warning" v-else-if="item.category === 'case' || item.dataType === 'case'">案例</el-tag>
            <el-tag size="small" type="info" v-else>规范</el-tag>
            <el-tag size="small" type="primary" v-if="item.source === 'user'">用户上传</el-tag>
          </div>
        </div>

        <div class="item-meta">
          <span class="meta-device" v-if="item.deviceModel">
            <el-icon :size="14"><Monitor /></el-icon> {{ item.deviceModel }}
          </span>
          <span class="meta-type" v-if="item.deviceType">{{ item.deviceType }}</span>
          <span class="meta-views">
            <el-icon :size="14"><View /></el-icon> {{ item.viewCount }}
          </span>
          <span class="meta-downloads" v-if="item.dataType !== 'case'">
            <el-icon :size="14"><Download /></el-icon> {{ item.downloadCount || 0 }}
          </span>
          <span class="meta-time">{{ item.createTime }}</span>
        </div>

        <p class="item-summary">{{ item.summary }}</p>

        <div class="item-actions">
          <el-button type="primary" :icon="View" @click="goDetail(item)">
            查看详情
          </el-button>
          <el-button type="success" link :icon="Download" @click="handleDownload(item)" v-if="hasDownloadFile(item)">
            下载文档
          </el-button>
        </div>
      </div>

      <div class="result-pagination" v-if="total > pageSize">
        <el-pagination
          v-model:current-page="currentPage"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next, ->, total"
          @current-change="emitPageChange"
        />
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Monitor, View, Download } from '@element-plus/icons-vue'
import { downloadKnowledgeFile } from '@/api/knowledge'

const props = defineProps({
  records: { type: Array, default: () => [] },
  total: { type: Number, default: 0 },
  page: { type: Number, default: 1 },
  pageSize: { type: Number, default: 10 },
  loading: { type: Boolean, default: false }
})

const emit = defineEmits(['pageChange', 'download'])
const router = useRouter()

const currentPage = computed({
  get: () => props.page,
  set: (val) => emit('pageChange', val)
})

function hasDownloadFile(item) {
  // 判断是否有可下载的文件
  const hasFiles = item.files && item.files.length > 0
  const hasDownloadUrl = !!item.downloadUrl
  const hasFilePath = !!item.filePath
  console.log('检查下载按钮:', item.title, 'files:', hasFiles, 'downloadUrl:', hasDownloadUrl, 'filePath:', hasFilePath)
  return hasFiles || hasDownloadUrl || hasFilePath
}

function goDetail(item) {
  if (item.dataType === 'case') {
    router.push(`/knowledgebase/case/${item.id}`)
  } else {
    router.push(`/knowledge/detail/${item.id}`)
  }
}

async function handleDownload(item) {
  try {
    if (item.files && item.files.length > 0) {
      await downloadKnowledgeFile(item.files[0].filePath || item.files[0].url, item.files[0].fileName)
      return
    }
    if (item.downloadUrl) {
      await downloadKnowledgeFile(item.downloadUrl, item.title)
      return
    }
    if (item.filePath) {
      await downloadKnowledgeFile(item.filePath, item.title)
      return
    }
    ElMessage.warning('当前文档没有可下载文件')
  } catch {
    ElMessage.error('下载失败')
  }
}
</script>

<style scoped>
.result-list {
  min-height: 200px;
}

.result-loading {
  padding: 24px;
}

.result-item {
  background: linear-gradient(180deg, var(--panel-bg, rgba(10,18,30,0.95)), var(--panel-bg, rgba(6,17,31,0.98)));
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 16px;
  border: 1px solid var(--border-color, rgba(0,212,255,0.12));
  transition: all 0.3s ease;
}

.result-item:hover {
  border-color: var(--border-color, rgba(0,212,255,0.28));
  box-shadow: 0 0 20px var(--glow-color, rgba(0,212,255,0.08));
  transform: translateY(-2px);
}

.item-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
}

.item-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-color, #e2e8f0);
  cursor: pointer;
  flex: 1;
  margin-right: 12px;
}

.item-title:hover {
  color: var(--primary-blue, #00d4ff);
}

.item-badges {
  display: flex;
  gap: 6px;
  white-space: nowrap;
}

.item-meta {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 12.5px;
  color: var(--text-secondary, #64748b);
  margin-bottom: 10px;
}

.item-meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.item-summary {
  font-size: 13.5px;
  color: var(--text-secondary, #94a3b8);
  line-height: 1.6;
  margin-bottom: 14px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.item-actions {
  display: flex;
  gap: 16px;
  padding-top: 14px;
  border-top: 1px solid var(--border-color, rgba(0,212,255,0.06));
}

.result-pagination {
  display: flex;
  justify-content: center;
  padding: 20px 0;
}
</style>
