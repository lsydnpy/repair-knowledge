<template>
  <div class="file-preview">
    <div class="file-item" v-for="file in files" :key="file.id || file.filePath || file.fileName">
      <div class="file-icon">
        <el-icon :size="28" :color="iconColor(fileType(file))">
          <component :is="fileIcon(fileType(file))" />
        </el-icon>
      </div>
      <div class="file-info">
        <span class="file-name">{{ file.fileName }}</span>
        <span class="file-size">{{ formatSize(file.fileSize) }}</span>
      </div>
      <div class="file-action">
        <el-button class="download-btn" type="primary" :icon="Download" @click="handleDownload(file)">
          下载
        </el-button>
        <el-button link :icon="View" @click="handlePreview(file)">
          预览
        </el-button>
      </div>
    </div>

    <el-dialog v-model="imageDialogVisible" title="图片预览" width="80%" append-to-body destroy-on-close>
      <div class="image-preview-wrap">
        <el-image v-if="previewUrl" :src="previewUrl" fit="contain" class="preview-image" />
      </div>
    </el-dialog>

    <el-dialog v-model="pdfDialogVisible" title="PDF预览" width="420px" append-to-body destroy-on-close>
      <div class="preview-tip">
        PDF 将在新标签页打开，若浏览器拦截可手动点击下方按钮。
      </div>
      <div class="pdf-toolbar" v-if="previewUrl">
        <el-button type="primary" @click="openNewTab(previewUrl, currentFileName)">新标签页打开</el-button>
        <el-button @click="handleDownload({ filePath: previewUrl, fileName: currentFileName })">下载</el-button>
      </div>
      <div v-else class="preview-empty">无法加载预览</div>
    </el-dialog>

    <div v-if="files.length === 0" class="file-empty">
      <span>暂无附件</span>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { Download, View, Document, Picture, VideoCamera } from '@element-plus/icons-vue'
import { buildFileDownloadUrl, buildFilePreviewUrl, downloadKnowledgeFile } from '@/api/knowledge'

const props = defineProps({
  files: { type: Array, default: () => [] }
})

const previewUrl = ref('')
const currentFileName = ref('')
const imageDialogVisible = ref(false)
const pdfDialogVisible = ref(false)

function fileType(file) {
  return (file?.fileType || file?.fileExt || '').toLowerCase()
}

function iconColor(type) {
  const map = { pdf: '#F56C6C', docx: '#409EFF', doc: '#409EFF', image: '#67C23A', video: '#E6A23C' }
  return map[type] || '#909399'
}

function fileIcon(type) {
  const map = { pdf: Document, docx: Document, doc: Document, image: Picture, video: VideoCamera }
  return map[type] || Document
}

function formatSize(bytes) {
  if (!bytes) return ''
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.min(Math.floor(Math.log(bytes) / Math.log(k)), sizes.length - 1)
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

function fileUrl(file) {
  return buildFileDownloadUrl(file.filePath || file.url || file.fileUrl)
}

function previewFileUrl(file) {
  return buildFilePreviewUrl(file.filePath || file.url || file.fileUrl)
}

function handleDownload(file) {
  const url = fileUrl(file)
  downloadKnowledgeFile(url, file.fileName)
}

function openNewTab(url, fallbackFileName) {
  const win = window.open(url, '_blank', 'noopener,noreferrer')
  if (!win) {
    downloadKnowledgeFile(url, fallbackFileName)
  }
}

function handlePreview(file) {
  const downloadUrl = fileUrl(file)
  if (!downloadUrl) return
  const previewUrlValue = previewFileUrl(file)
  const type = fileType(file)

  previewUrl.value = previewUrlValue || downloadUrl
  currentFileName.value = file.fileName || '文档'
  if (type === 'image') {
    imageDialogVisible.value = true
    return
  }
  if (type === 'pdf') {
    pdfDialogVisible.value = true
    return
  }
  if (type === 'docx' || type === 'doc' || type === 'video' || type === 'mp4' || type === 'avi' || type === 'mov') {
    openNewTab(downloadUrl, file.fileName)
    return
  }
  downloadKnowledgeFile(downloadUrl, file.fileName)
}
</script>

<style scoped>
.file-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border: 1px solid #EBEEF5;
  border-radius: 6px;
  margin-bottom: 8px;
  transition: background 0.2s;
}

.file-item:hover {
  background: #F5F7FA;
}

.file-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.file-name {
  font-size: 14px;
  color: #303133;
}

.file-size {
  font-size: 12px;
  color: #909399;
}

.file-action {
  display: flex;
  gap: 8px;
  white-space: nowrap;
}

.download-btn {
  color: #ffffff !important;
}

.file-empty {
  text-align: center;
  padding: 20px;
  color: #909399;
  font-size: 14px;
}

.preview-tip {
  color: #606266;
  line-height: 1.6;
  margin-bottom: 14px;
}

.pdf-toolbar {
  display: flex;
  gap: 12px;
  align-items: center;
}

.image-preview-wrap {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 60vh;
}

.preview-image {
  max-width: 100%;
  max-height: 70vh;
}

.preview-empty {
  height: 60vh;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
}
</style>
