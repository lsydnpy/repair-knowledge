<template>
  <div class="plan-detail-page">
    <el-card v-if="!loading && plan.id">
      <template #header>
        <div class="card-header">
          <span>方案详情 - {{ plan.planNo }}</span>
          <div>
            <el-button size="small" type="primary" @click="exportPdf" :disabled="!plan.id" class="mr-2">导出 PDF</el-button>
            <el-button size="small" @click="$router.push('/workflow/process')">返回</el-button>
          </div>
        </div>
      </template>

      <el-descriptions :column="3" border size="small" class="mb-4">
        <el-descriptions-item label="方案编号">{{ plan.planNo }}</el-descriptions-item>
        <el-descriptions-item label="设备型号">{{ plan.deviceModel }}</el-descriptions-item>
        <el-descriptions-item label="故障类型">{{ plan.faultType }}</el-descriptions-item>
        <el-descriptions-item label="检修等级">
          <el-tag size="small" :type="plan.repairLevel === 'emergency' ? 'danger' : plan.repairLevel === 'overhaul' ? 'warning' : 'success'">{{ plan.repairLevelName }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="预计耗时">{{ plan.totalEstimatedTime }}分钟</el-descriptions-item>
        <el-descriptions-item label="状态">{{ plan.statusName }}</el-descriptions-item>
      </el-descriptions>

      <el-alert v-if="safetyWarnings.length" :title="safetyWarnings.join('；')" type="warning" show-icon :closable="false" class="mb-4" />

      <div class="section-title">执行步骤（{{ completedCount }}/{{ steps.length }}）</div>
      <el-progress :percentage="progressPercent" :stroke-width="8" class="mb-4" />

      <div v-for="step in steps" :key="step.stepNo" class="step-card" :class="'status-' + step.status">
        <div class="step-left">
          <div class="step-circle" :class="{ done: step.status === 'completed', active: step.status === 'in_progress' }">
            <el-icon v-if="step.status === 'completed'" color="#67c23a"><CircleCheck /></el-icon>
            <span v-else>{{ step.stepNo }}</span>
          </div>
        </div>
        <div class="step-body">
          <div class="step-header">
            <span class="step-title">{{ step.title }}</span>
            <el-tag v-if="step.isKeyStep" size="small" type="danger">安全关键</el-tag>
            <el-tag size="small" :type="step.status === 'completed' ? 'success' : step.status === 'in_progress' ? 'warning' : 'info'">
              {{ { pending: '待执行', in_progress: '进行中', completed: '已完成', skipped: '已跳过' }[step.status] }}
            </el-tag>
          </div>
          <p class="step-content">{{ step.content }}</p>
          <div v-if="step.tools?.length" class="step-tools">
            <el-tag v-for="t in step.tools" :key="t" size="small" effect="plain">{{ t }}</el-tag>
          </div>
          <div v-if="step.safetyWarning" class="step-warning">
            <el-icon color="#f56c6c"><WarningFilled /></el-icon> {{ step.safetyWarning }}
          </div>
          <div class="step-actions" v-if="step.status === 'pending'">
            <el-button size="small" type="primary" @click="updateStep(step, 'in_progress')">开始执行</el-button>
            <el-button size="small" @click="updateStep(step, 'skipped')">跳过</el-button>
          </div>
          <div class="step-actions" v-if="step.status === 'in_progress'">
            <el-button size="small" type="success" @click="updateStep(step, 'completed')">标记完成</el-button>
          </div>
        </div>
      </div>

      <div v-if="allCompleted" class="text-center mt-4">
        <el-button type="success" size="large" @click="finishPlan">
          <el-icon><CircleCheck /></el-icon> 完成检修
        </el-button>
      </div>
    </el-card>

    <div v-if="loading" class="text-center" style="padding:80px 0;"><el-icon class="is-loading" :size="32"><Loading /></el-icon></div>
  </div>
</template>
<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CircleCheck, WarningFilled, Loading } from '@element-plus/icons-vue'
import { exportPlanPdf } from '@/api/knowledgebase'

const route = useRoute()
const router = useRouter()
const plan = ref({})
const steps = ref([])
const loading = ref(true)

const mockPlan = {
  id: 1, planNo: 'P20260618001', deviceModel: 'XX-2000型压缩机', faultType: '轴承异响',
  repairLevel: 'emergency', repairLevelName: '紧急检修', totalEstimatedTime: 50, statusName: '待执行',
  steps: [
    { stepNo: 1, title: '安全准备', content: '切断设备电源，悬挂警示牌', tools: ['警示牌', '绝缘手套'], estimatedTime: 5, safetyWarning: '必须确认断电后方可操作', isKeyStep: true, status: 'pending' },
    { stepNo: 2, title: '拆卸外壳', content: '使用内六角扳手拆卸设备外壳', tools: ['内六角扳手'], estimatedTime: 10, isKeyStep: false, status: 'pending' },
    { stepNo: 3, title: '检查轴承', content: '手动盘车检查轴承间隙和状态', tools: ['手电筒', '塞尺'], estimatedTime: 10, isKeyStep: false, status: 'pending' },
    { stepNo: 4, title: '更换轴承', content: '使用轴承加热器安装新轴承', tools: ['轴承加热器', '润滑脂'], estimatedTime: 15, safetyWarning: '注意轴承安装方向', isKeyStep: true, status: 'pending' },
    { stepNo: 5, title: '回装试机', content: '回装并通电试运行', tools: ['力矩扳手'], estimatedTime: 10, safetyWarning: '试机前确认紧固', isKeyStep: true, status: 'pending' },
  ]
}

const completedCount = computed(() => steps.value.filter(s => s.status === 'completed').length)
const progressPercent = computed(() => steps.value.length ? Math.round(completedCount.value / steps.value.length * 100) : 0)
const allCompleted = computed(() => steps.value.length > 0 && steps.value.every(s => s.status === 'completed'))
const safetyWarnings = computed(() => steps.value.filter(s => s.safetyWarning && s.isKeyStep).map(s => s.safetyWarning))

function updateStep(step, status) {
  step.status = status
  ElMessage.success(`步骤 ${step.stepNo} 已更新`)
}

function finishPlan() {
  ElMessage.success('检修方案已完成！')
  router.push('/workflow/record')
}

async function exportPdf() {
  if (!plan.value?.id) {
    ElMessage.warning('方案数据未加载')
    return
  }
  try {
    const res = await exportPlanPdf(plan.value.id)
    const url = window.URL.createObjectURL(new Blob([res], { type: 'application/pdf' }))
    const a = document.createElement('a')
    a.href = url
    a.download = `检修方案_${plan.value.planNo || plan.value.id}.pdf`
    a.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success('PDF 已导出')
  } catch {
    ElMessage.error('导出失败')
  }
}

onMounted(() => {
  setTimeout(() => {
    plan.value = mockPlan
    steps.value = mockPlan.steps
    loading.value = false
  }, 300)
})
</script>
<style scoped>
.plan-detail-page { padding: 20px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.mb-4 { margin-bottom: 16px; }
.mt-4 { margin-top: 24px; }
.mr-2 { margin-right: 8px; }
.section-title { font-size: 15px; font-weight: 600; color: #e2e8f0; margin-bottom: 12px; }
.step-card { display: flex; gap: 16px; padding: 16px; background: rgba(0,212,255,0.03); border: 1px solid rgba(0,212,255,0.08); border-radius: 8px; margin-bottom: 12px; border-left: 3px solid #334155; }
.step-card.status-in_progress { border-left-color: #00d4ff; background: rgba(0,212,255,0.06); }
.step-card.status-completed { border-left-color: #67c23a; background: rgba(103,194,58,0.04); }
.step-left { flex-shrink: 0; }
.step-circle { width: 28px; height: 28px; border-radius: 50%; background: #334155; display: flex; align-items: center; justify-content: center; font-size: 13px; font-weight: 600; color: #94a3b8; }
.step-circle.done { background: transparent; }
.step-circle.active { background: #00d4ff; color: #fff; }
.step-body { flex: 1; }
.step-header { display: flex; align-items: center; gap: 8px; margin-bottom: 4px; }
.step-title { font-size: 14px; font-weight: 600; color: #e2e8f0; }
.step-content { font-size: 13px; color: #94a3b8; line-height: 1.5; margin: 4px 0; }
.step-tools { display: flex; gap: 4px; flex-wrap: wrap; margin-top: 6px; }
.step-warning { display: flex; align-items: center; gap: 4px; margin-top: 6px; font-size: 12px; color: #f56c6c; }
.step-actions { margin-top: 8px; display: flex; gap: 8px; }
</style>