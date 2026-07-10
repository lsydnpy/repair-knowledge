<template>
  <div class="audit-detail">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>审核详情 #{{ route.params.id }}</span>
          <el-button size="small" @click="$router.push('/admin/audit')">返回审核列表</el-button>
        </div>
      </template>

      <template v-if="caseDetail">
        <el-row :gutter="24">
          <el-col :span="16">
            <div class="detail-section">
              <h4>案例标题：{{ caseDetail.title }}</h4>
              <el-descriptions :column="2" border size="small" class="mb-4">
                <el-descriptions-item label="设备型号">{{ caseDetail.deviceModel }}</el-descriptions-item>
                <el-descriptions-item label="故障类型">{{ caseDetail.faultType }}</el-descriptions-item>
                <el-descriptions-item label="提交人">{{ caseDetail.createByName }}</el-descriptions-item>
                <el-descriptions-item label="提交时间">{{ caseDetail.createTime }}</el-descriptions-item>
              </el-descriptions>

              <div class="detail-block">
                <div class="block-label">故障现象</div>
                <p>{{ caseDetail.faultDesc }}</p>
              </div>
              <div class="detail-block">
                <div class="block-label">原因分析</div>
                <p>{{ caseDetail.causeAnalysis }}</p>
              </div>
              <div class="detail-block">
                <div class="block-label">处理措施</div>
                <p style="white-space:pre-line;">{{ caseDetail.solution }}</p>
              </div>
              <div class="detail-block" v-if="caseDetail.experience">
                <div class="block-label">经验总结</div>
                <p>{{ caseDetail.experience }}</p>
              </div>

              <!-- AI 审核报告 -->
              <el-col :span="24" style="padding:0;margin-top:20px;">
                <AiReviewPanel :case-id="caseId" @review-complete="onAiReviewComplete" />
              </el-col>
            </div>
          </el-col>
          <el-col :span="8">
            <div class="audit-panel">
              <h4>审核操作</h4>
              <el-form label-position="top">
                <el-form-item label="审核意见" required>
                  <el-input v-model="reviewComment" type="textarea" :rows="5" placeholder="请填写审核意见..." />
                </el-form-item>
                <el-button type="success" size="large" style="width:100%;margin-bottom:12px;" :loading="submitting" @click="doApprove" :disabled="!reviewComment.trim()">
                  <el-icon><CircleCheck /></el-icon> 审核通过
                </el-button>
                <el-button type="danger" size="large" style="width:100%;" :loading="submitting" @click="doReject" :disabled="!reviewComment.trim()">
                  <el-icon><Close /></el-icon> 驳回
                </el-button>
              </el-form>
            </div>
          </el-col>
        </el-row>
      </template>
      <div v-else class="loading-state">
        <el-skeleton :rows="5" animated />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CircleCheck, Close } from '@element-plus/icons-vue'
import AiReviewPanel from '@/components/review/AiReviewPanel.vue'
import { getCaseDetail } from '@/api/knowledgebase'
import { submitAudit } from '@/api/knowledgebase'

const route = useRoute()
const router = useRouter()
const caseId = Number(route.params.id)
const caseDetail = ref(null)
const reviewComment = ref('')
const submitting = ref(false)

onMounted(async () => {
  try {
    const res = await getCaseDetail(caseId)
    caseDetail.value = res.data
  } catch {
    ElMessage.error('加载案例详情失败')
  }
})

function onAiReviewComplete() {
  // AI审核问题已全部回应，可以提交最终审核
}

async function doApprove() {
  submitting.value = true
  try {
    await submitAudit({ caseId, action: 1, remark: reviewComment.value })
    ElMessage.success('审核通过，案例已入库')
    router.push('/admin/audit')
  } catch (e) {
    ElMessage.error(e.message || '操作失败')
  } finally {
    submitting.value = false
  }
}

async function doReject() {
  submitting.value = true
  try {
    await submitAudit({ caseId, action: 2, remark: reviewComment.value })
    ElMessage.success('已驳回')
    router.push('/admin/audit')
  } catch (e) {
    ElMessage.error(e.message || '操作失败')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
/* keep the existing styles */
.audit-detail { }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.mb-4 { margin-bottom: 16px; }
.detail-section h4 { color: #e2e8f0; margin: 0 0 16px; }
.detail-block { margin-bottom: 20px; }
.block-label { font-size: 13px; font-weight: 600; color: #64748b; margin-bottom: 6px; }
.detail-block p { font-size: 14px; color: #94a3b8; line-height: 1.7; margin: 0; }
.audit-panel { background: rgba(0,212,255,0.03); border: 1px solid rgba(0,212,255,0.1); border-radius: 8px; padding: 20px; position: sticky; top: 0; }
.audit-panel h4 { color: #e2e8f0; margin: 0 0 16px; }
.loading-state { padding: 40px; }
</style>
