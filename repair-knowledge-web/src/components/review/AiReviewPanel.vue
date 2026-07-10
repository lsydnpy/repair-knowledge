<template>
  <div class="ai-review-panel">
    <!-- AI审核中 -->
    <el-alert v-if="status === 1" type="info" :closable="false" show-icon>
      <template #title>
        <div class="loading-title">
          <el-icon class="is-loading"><Refresh /></el-icon>
          <span>AI 正在审核中，请稍候...</span>
        </div>
      </template>
    </el-alert>

    <!-- AI审核失败 -->
    <el-alert v-else-if="status === 3" type="warning" :closable="false" show-icon>
      <template #title>
        <span>AI 审核服务暂时不可用，您可以直接进行人工审核</span>
      </template>
    </el-alert>

    <!-- AI审核完成 -->
    <div v-else-if="status === 2" class="review-report">
      <div class="report-header">
        <el-icon color="#00d4ff"><Monitor /></el-icon>
        <span class="report-title">AI 审核报告</span>
        <el-tag v-if="items.length === 0" type="success" size="small">未发现问题</el-tag>
        <el-tag v-else type="warning" size="small">发现 {{ items.length }} 个问题</el-tag>
      </div>

      <div v-if="items.length === 0" class="no-issues">
        <el-empty :image-size="80" description="AI 审核通过，未发现问题" />
      </div>

      <div v-else class="issues-list">
        <div v-for="item in items" :key="item.id" class="issue-item">
          <div class="issue-header">
            <el-tag :type="item.reviewType === 'quality' ? 'primary' : 'warning'" size="small" class="issue-tag">
              {{ item.reviewType === 'quality' ? '质量评估' : '一致性检查' }}
            </el-tag>
            <span class="field-name">{{ fieldLabel(item.fieldName) }}</span>
            <el-tag v-if="item.responseStatus === 1" type="success" size="small">已采纳</el-tag>
            <el-tag v-else-if="item.responseStatus === 2" type="info" size="small">已驳回</el-tag>
            <el-tag v-else type="danger" size="small">待回应</el-tag>
          </div>

          <div class="issue-body">
            <div class="issue-desc">{{ item.issueDesc }}</div>
            <div v-if="item.suggestion" class="issue-suggestion">
              <el-icon><ChatLineSquare /></el-icon> AI建议：{{ item.suggestion }}
            </div>
            <div v-if="item.referenceSource" class="issue-source">
              <el-icon><Document /></el-icon> 参考：{{ item.referenceSource }}
            </div>
          </div>

          <div v-if="item.responseStatus === 0" class="response-area">
            <el-input
              v-model="responses[item.id]"
              placeholder="请输入你的回应..."
              size="small"
              class="response-input"
            />
            <el-button size="small" type="success" :loading="loadingIds.has(item.id)" @click="handleRespond(item.id, 1)">
              已采纳
            </el-button>
            <el-button size="small" type="info" :loading="loadingIds.has(item.id)" @click="handleRespond(item.id, 2)">
              已驳回
            </el-button>
          </div>
        </div>

        <div v-if="allResponded" class="review-ready">
          <el-alert type="success" :closable="false" show-icon>
            <template #title>所有 AI 问题已回应，可以提交最终审核</template>
          </el-alert>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, Monitor, ChatLineSquare, Document } from '@element-plus/icons-vue'
import { getAiReview, respondAiReview } from '@/api/knowledgebase'

const props = defineProps({
  caseId: { type: Number, required: true }
})

const emit = defineEmits(['review-complete'])

const status = ref(0)
const items = ref([])
const responses = ref({})
const loadingIds = ref(new Set())

const allResponded = computed(() => {
  return items.value.length > 0 && items.value.every(i => i.responseStatus !== 0)
})

function fieldLabel(field) {
  const map = {
    title: '案例标题',
    fault_desc: '故障描述',
    cause_analysis: '原因分析',
    solution: '处理措施',
    experience: '经验总结'
  }
  return map[field] || field
}

async function loadData() {
  try {
    const res = await getAiReview(props.caseId)
    status.value = res.data.aiReviewStatus
    items.value = res.data.items || []
    // 初始化回应内容
    items.value.forEach(item => {
      if (item.adminResponse) {
        responses.value[item.id] = item.adminResponse
      }
    })
  } catch {
    // 静默处理
  }
}

async function handleRespond(itemId, responseStatus) {
  const responseText = (responses.value[itemId] || '').trim()
  if (!responseText) {
    ElMessage.warning('请输入回应内容')
    return
  }

  loadingIds.value = new Set([...loadingIds.value, itemId])
  try {
    await respondAiReview(props.caseId, {
      itemId,
      responseStatus,
      adminResponse: responseText
    })
    ElMessage.success(responseStatus === 1 ? '已采纳' : '已驳回')
    // 更新本地状态
    const item = items.value.find(i => i.id === itemId)
    if (item) {
      item.responseStatus = responseStatus
      item.adminResponse = responseText
    }
    // 检查是否全部回应
    if (allResponded.value) {
      emit('review-complete')
    }
  } catch {
    ElMessage.error('操作失败')
  } finally {
    loadingIds.value = new Set([...loadingIds.value].filter(id => id !== itemId))
  }
}

watch(() => props.caseId, () => {
  if (props.caseId) loadData()
}, { immediate: true })
</script>

<style scoped>
.ai-review-panel {
  margin-bottom: 20px;
}
.loading-title {
  display: flex;
  align-items: center;
  gap: 8px;
}
.review-report {
  background: rgba(0,212,255,0.03);
  border: 1px solid rgba(0,212,255,0.1);
  border-radius: 8px;
  padding: 16px;
}
.report-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(0,212,255,0.08);
}
.report-title {
  font-size: 15px;
  font-weight: 600;
  color: #e2e8f0;
  flex: 1;
}
.no-issues {
  padding: 16px 0;
}
.issues-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.issue-item {
  background: rgba(0,0,0,0.15);
  border: 1px solid rgba(0,212,255,0.06);
  border-radius: 6px;
  padding: 12px;
}
.issue-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.issue-tag {
  font-size: 11px;
}
.field-name {
  font-size: 13px;
  color: #94a3b8;
  flex: 1;
}
.issue-body {
  margin-bottom: 8px;
}
.issue-desc {
  font-size: 14px;
  color: #cbd5e1;
  line-height: 1.6;
  margin-bottom: 4px;
}
.issue-suggestion, .issue-source {
  font-size: 12px;
  color: #64748b;
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 4px;
}
.response-area {
  display: flex;
  gap: 8px;
  align-items: center;
  padding-top: 8px;
  border-top: 1px solid rgba(0,212,255,0.06);
}
.response-input {
  flex: 1;
}
.review-ready {
  margin-top: 12px;
}
</style>
