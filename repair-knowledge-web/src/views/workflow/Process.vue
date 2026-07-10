<template>
  <div class="workflow-page">
    <el-card class="select-card">
      <template #header>
        <span>选择检修任务</span>
      </template>
      <el-form :model="searchForm" inline>
        <el-form-item label="设备类型">
          <el-select v-model="searchForm.deviceType" placeholder="请选择设备类型" style="width: 180px" @change="loadProcess">
            <el-option v-for="d in deviceList" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="检修等级">
          <el-select v-model="searchForm.repairLevel" placeholder="请选择检修等级" style="width: 180px" @change="loadProcess">
            <el-option label="日常检修" value="regular" />
            <el-option label="大修" value="overhaul" />
            <el-option label="应急检修" value="emergency" />
          </el-select>
        </el-form-item>
        <el-form-item label="设备型号">
          <el-input v-model="searchForm.deviceModel" placeholder="请输入设备型号（可选）" style="width: 200px" />
        </el-form-item>
      </el-form>
    </el-card>

    <template v-if="process">
      <el-card class="process-card">
        <template #header>
          <div class="process-header">
            <div>
              <span class="process-name">{{ process.processName }}</span>
              <el-tag size="small" type="primary" class="process-level">
                {{ searchForm.repairLevel === 'regular' ? '日常检修' : searchForm.repairLevel === 'overhaul' ? '大修' : '应急检修' }}
              </el-tag>
            </div>
            <div class="header-actions">
              <el-button type="info" link :icon="Reading" @click="showRelatedKnowledge">
                查看相关案例
              </el-button>
              <span class="process-time">预计耗时：{{ process.estimatedTime }} 分钟</span>
            </div>
          </div>
        </template>

        <div class="process-start" v-if="!started">
          <p class="process-desc">{{ process.description }}</p>
          <el-alert
            title="请严格按照以下步骤执行检修操作，涉及合规项必须确认后再进行下一步"
            type="warning"
            :closable="false"
            show-icon
            class="process-alert"
          />
          <div class="start-actions">
            <el-button type="primary" size="large" :icon="VideoPlay" :loading="starting" @click="startWork">
              开始检修
            </el-button>
          </div>
        </div>

        <template v-else>
          <div class="record-info-bar">
            <el-tag type="primary">记录编号：{{ recordId }}</el-tag>
            <el-tag type="info" v-if="searchForm.deviceModel">设备：{{ searchForm.deviceModel }}</el-tag>
            <el-button type="danger" link size="small" :icon="CircleClose" @click="abortWork">
              中止检修
            </el-button>
          </div>

          <StepProgress
            :current="currentStep"
            :total="process.totalSteps"
            :stepNames="process.steps.map(s => s.stepName)"
          />

          <div class="steps-list">
            <StepCard
              v-for="step in process.steps"
              :key="step.stepOrder"
              :step="step"
              :currentStep="currentStep"
              :confirmed="step.stepOrder <= currentStep"
              :loading="confirming && confirmTarget === step.stepOrder"
              @confirm="handleConfirm"
            />
          </div>

          <div class="process-complete" v-if="currentStep === process.totalSteps">
            <el-result icon="success" title="检修任务已完成" sub-title="所有步骤均已确认">
              <template #extra>
                <el-button type="primary" @click="goToRecords">查看检修记录</el-button>
                <el-button @click="resetWork">返回，开始新任务</el-button>
              </template>
            </el-result>
          </div>
        </template>
      </el-card>
    </template>

    <el-empty v-else-if="searched" description="未找到对应的检修流程，请更换条件重试" />

    <el-dialog v-model="knowledgeDialog" title="相关检修案例" width="700px">
      <div v-loading="knowledgeLoading">
        <div v-if="relatedCases.length === 0" class="empty">
          <el-empty description="暂无相关案例" />
        </div>
        <div v-for="item in relatedCases" :key="item.id" class="related-case-item" @click="goCaseDetail(item.id)">
          <h4>{{ item.title }}</h4>
          <p>{{ item.faultDescription }}</p>
          <el-tag size="small" type="warning">案例</el-tag>
        </div>
      </div>
    </el-dialog>

    <el-dialog v-model="abortDialog" title="中止检修" width="400px">
      <el-alert title="确定要中止当前检修任务吗？" type="warning" :closable="false" show-icon class="mb-12" />
      <el-input v-model="abortRemark" type="textarea" :rows="3" placeholder="请输入中止原因（可选）" />
      <template #footer>
        <el-button @click="abortDialog = false">取消</el-button>
        <el-button type="danger" @click="confirmAbort">确认中止</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { VideoPlay, CircleClose, Reading } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import StepCard from '@/components/workflow/StepCard.vue'
import StepProgress from '@/components/workflow/StepProgress.vue'
import { getProcess, createRecord, confirmStep, abortRecord } from '@/api/workflow'
import { searchKnowledge, getDevices } from '@/api/knowledge'

const router = useRouter()
const deviceList = ref([])

onMounted(async () => {
  try {
    const res = await getDevices()
    deviceList.value = res.data || []
  } catch {
    deviceList.value = []
  }
})

const searchForm = reactive({ deviceType: '', repairLevel: 'regular', deviceModel: '' })
const process = ref(null)
const started = ref(false)
const starting = ref(false)
const currentStep = ref(0)
const confirming = ref(false)
const confirmTarget = ref(null)
const recordId = ref(null)
const searched = ref(false)

const knowledgeDialog = ref(false)
const knowledgeLoading = ref(false)
const relatedCases = ref([])

const abortDialog = ref(false)
const abortRemark = ref('')

async function loadProcess() {
  if (!searchForm.deviceType) return
  started.value = false
  currentStep.value = 0
  recordId.value = null
  searched.value = true
  try {
    const res = await getProcess({ deviceType: searchForm.deviceType, repairLevel: searchForm.repairLevel })
    process.value = res.data
  } catch {
    process.value = null
    ElMessage.warning('未找到对应的检修流程')
  }
}

async function startWork() {
  if (!process.value) return
  starting.value = true
  try {
    const res = await createRecord({
      processId: process.value.id,
      deviceModel: searchForm.deviceModel || null,
      deviceType: searchForm.deviceType
    })
    recordId.value = res.data.recordId
    started.value = true
    currentStep.value = 0
    ElMessage.success('检修任务已开始，请按步骤执行')
  } catch {
    ElMessage.error('开始检修失败，请重试')
  } finally {
    starting.value = false
  }
}

async function handleConfirm({ stepOrder, remark }) {
  confirming.value = true
  confirmTarget.value = stepOrder
  try {
    const isLast = stepOrder === process.value.totalSteps
    await confirmStep(recordId.value, { stepOrder, remark, isLast, totalSteps: process.value.totalSteps })
    currentStep.value = stepOrder
    ElMessage.success(isLast ? '🎉 检修任务已完成！' : `步骤 ${stepOrder} 已确认`)
  } catch {
    ElMessage.error('确认失败，请重试')
  } finally {
    confirming.value = false
    confirmTarget.value = null
  }
}

function abortWork() {
  abortDialog.value = true
  abortRemark.value = ''
}

async function confirmAbort() {
  try {
    await abortRecord(recordId.value, { remark: abortRemark.value })
    ElMessage.warning('检修任务已中止')
    abortDialog.value = false
    resetWork()
  } catch {
    ElMessage.error('中止失败')
  }
}

function resetWork() {
  started.value = false
  currentStep.value = 0
  recordId.value = null
  process.value = null
  searchForm.deviceType = ''
  searchForm.deviceModel = ''
}

function goToRecords() {
  router.push('/workflow/record')
}

async function showRelatedKnowledge() {
  knowledgeDialog.value = true
  knowledgeLoading.value = true
  try {
    const res = await searchKnowledge({
      deviceType: searchForm.deviceType,
      page: 1,
      pageSize: 10
    })
    relatedCases.value = res.data.records.filter(r => r.dataType === 'case' || r.category === 'case')
  } catch {
    relatedCases.value = []
  } finally {
    knowledgeLoading.value = false
  }
}

function goCaseDetail(id) {
  router.push(`/knowledgebase/case/${id}`)
  knowledgeDialog.value = false
}
</script>

<style scoped>
.workflow-page {
  max-width: 900px;
  margin: 0 auto;
}

.select-card {
  margin-bottom: 20px;
}

.process-card {
  margin-bottom: 20px;
}

.process-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

.process-name {
  font-size: 16px;
  font-weight: 600;
  margin-right: 10px;
}

.process-level {
  vertical-align: middle;
}

.process-time {
  font-size: 13px;
  color: #909399;
}

.process-start {
  text-align: center;
  padding: 24px 0;
}

.process-desc {
  font-size: 15px;
  color: #606266;
  margin-bottom: 20px;
}

.process-alert {
  margin-bottom: 24px;
  text-align: left;
}

.start-actions {
  display: flex;
  justify-content: center;
  gap: 16px;
}

.record-info-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
  padding: 12px 16px;
  background: #F5F7FA;
  border-radius: 6px;
}

.steps-list {
  margin-bottom: 24px;
}

.process-complete {
  padding: 24px 0;
}

.related-case-item {
  padding: 12px;
  border: 1px solid #EBEEF5;
  border-radius: 6px;
  margin-bottom: 10px;
  cursor: pointer;
  transition: all 0.2s;
}

.related-case-item:hover {
  border-color: #409EFF;
}

.related-case-item h4 {
  margin: 0 0 6px;
  font-size: 14px;
  color: #303133;
}

.related-case-item p {
  margin: 0 0 8px;
  font-size: 13px;
  color: #606266;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.empty {
  padding: 20px 0;
}

.mb-12 {
  margin-bottom: 12px;
}
</style>
