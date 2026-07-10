<template>
  <div class="admin-list process-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>流程管理</span>
          <div class="header-right">
            <el-select v-model="typeFilter" placeholder="设备类型" size="small" style="width:130px" clearable @change="loadData">
              <el-option v-for="d in deviceTypes" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
            <el-select v-model="levelFilter" placeholder="检修等级" size="small" style="width:120px" clearable @change="loadData">
              <el-option label="日常检修" value="regular" />
              <el-option label="大修" value="overhaul" />
              <el-option label="应急检修" value="emergency" />
            </el-select>
            <el-button type="primary" size="small" :icon="Plus" @click="openDialog()">新增</el-button>
          </div>
        </div>
      </template>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80" align="center" />
        <el-table-column prop="planNo" label="方案编号" width="140" />
        <el-table-column prop="deviceModel" label="设备型号" width="120" />
        <el-table-column prop="faultType" label="故障类型" width="120" />
        <el-table-column label="检修等级" min-width="100" align="center">
          <template #default="{ row }">
            {{ levelLabel(row.repairLevel) }}
          </template>
        </el-table-column>
        <el-table-column prop="totalEstimatedTime" label="耗时(分钟)" min-width="100" align="center" />
        <el-table-column label="状态" min-width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ row.statusName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right" align="center">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button type="danger" link size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize" v-model:current-page="page" @current-change="loadData" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogMode === 'edit' ? '编辑流程' : '新增流程'" width="1000px" destroy-on-close>
      <el-form :model="form" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="流程名称">
              <el-input v-model="form.processName" placeholder="请输入流程名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="设备类型">
              <el-select v-model="form.deviceType" placeholder="请选择设备类型" filterable allow-create default-first-option>
                <el-option v-for="d in deviceTypes" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="检修等级">
              <el-select v-model="form.repairLevel" placeholder="请选择等级">
                <el-option label="日常检修" value="regular" />
                <el-option label="大修" value="overhaul" />
                <el-option label="应急检修" value="emergency" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="耗时(分钟)">
              <el-input-number v-model="form.estimatedTime" :min="0" style="width: 100%;" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="说明">
              <el-input v-model="form.description" type="textarea" :rows="2" placeholder="请输入流程说明" />
            </el-form-item>
          </el-col>
        </el-row>

        <div class="step-editor-header">
          <h3>步骤列表</h3>
          <el-button type="primary" link @click="addStep">添加步骤</el-button>
        </div>

        <div class="step-list">
          <div v-for="(step, index) in steps" :key="step.key" class="step-card">
            <div class="step-card-header">
              <strong>步骤 {{ index + 1 }}</strong>
              <el-button type="danger" link :disabled="steps.length === 1" @click="removeStep(index)">删除</el-button>
            </div>

            <el-row :gutter="16">
              <el-col :span="6">
                <el-form-item label="序号" label-width="70px">
                  <el-input-number v-model="step.stepOrder" :min="1" style="width: 100%;" />
                </el-form-item>
              </el-col>
              <el-col :span="18">
                <el-form-item label="步骤名称" label-width="80px">
                  <el-input v-model="step.stepName" placeholder="请输入步骤名称" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="步骤说明" label-width="80px">
                  <el-input v-model="step.stepDescription" type="textarea" :rows="2" placeholder="请输入步骤说明" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="合规提示" label-width="80px">
                  <el-input v-model="step.complianceTips" type="textarea" :rows="2" placeholder="请输入合规提示" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="所需工具" label-width="80px">
                  <el-input v-model="step.requiredToolsText" placeholder="例如：扳手,螺丝刀,万用表" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="图片链接" label-width="80px">
                  <el-input v-model="step.imagesText" placeholder="例如：https://a.com/1.png,https://a.com/2.png" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="是否校验" label-width="80px">
                  <el-switch v-model="step.complianceCheck" active-text="需要" inactive-text="不需要" />
                </el-form-item>
              </el-col>
            </el-row>
          </div>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveProcess">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessageBox, ElMessage } from 'element-plus'
import { createProcess, deleteProcess, getProcessDetail, getProcessList, updateProcess } from '@/api/workflow'
import { getDevices } from '@/api/knowledge'

const deviceTypes = ref([])
const list = ref([])

onMounted(async () => {
  try {
    const res = await getDevices()
    deviceTypes.value = res.data || []
  } catch {
    deviceTypes.value = []
  }
})
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const saving = ref(false)
const typeFilter = ref('')
const levelFilter = ref('')
const dialogVisible = ref(false)
const dialogMode = ref('create')
const editingId = ref(null)
const steps = ref([])
const form = ref({
  processName: '',
  deviceType: '',
  repairLevel: 'regular',
  estimatedTime: 0,
  description: '',
  status: 1
})

function newStep(order = 1) {
  return {
    key: `${Date.now()}-${Math.random().toString(16).slice(2)}`,
    stepOrder: order,
    stepName: '',
    stepDescription: '',
    complianceTips: '',
    requiredToolsText: '',
    imagesText: '',
    complianceCheck: false
  }
}

function resetForm() {
  form.value = {
    processName: '',
    deviceType: '',
    repairLevel: 'regular',
    estimatedTime: 0,
    description: '',
    status: 1
  }
  steps.value = [newStep(1)]
}

onMounted(() => loadData())

async function loadData() {
  loading.value = true
  try {
    const res = await getProcessList({
      page: page.value,
      pageSize: pageSize.value,
      deviceType: typeFilter.value || undefined,
      repairLevel: levelFilter.value || undefined
    })
    list.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function levelLabel(level) {
  const map = { regular: '日常检修', overhaul: '大修', emergency: '应急检修', 0: '日常检修', 1: '大修', 2: '应急检修' }
  return map[level] || level
}

function statusType(status) {
  const map = { 0: 'info', 1: 'success', 2: 'warning', 3: '' }
  return map[status] || 'info'
}

function normalizeStepsFromApi(items) {
  const source = Array.isArray(items) && items.length ? items : [newStep(1)]
  steps.value = source.map((item, index) => ({
    key: `${Date.now()}-${index}-${Math.random().toString(16).slice(2)}`,
    stepOrder: item.stepOrder ?? index + 1,
    stepName: item.stepName || '',
    stepDescription: item.stepDescription || '',
    complianceTips: item.complianceTips || '',
    requiredToolsText: Array.isArray(item.requiredTools) ? item.requiredTools.join(',') : '',
    imagesText: Array.isArray(item.images) ? item.images.join(',') : '',
    complianceCheck: !!item.complianceCheck
  }))
}

function openDialog(row) {
  if (row) {
    dialogMode.value = 'edit'
    editingId.value = row.id
    getProcessDetail(row.id).then(res => {
      const data = res.data || {}
      form.value = {
        processName: data.processName || '',
        deviceType: data.deviceType || '',
        repairLevel: data.repairLevel || 'regular',
        estimatedTime: data.estimatedTime || 0,
        description: data.description || '',
        status: data.status ?? 1
      }
      normalizeStepsFromApi(data.steps || [])
      dialogVisible.value = true
    }).catch(() => {
      ElMessage.error('获取流程详情失败')
    })
  } else {
    dialogMode.value = 'create'
    editingId.value = null
    resetForm()
    dialogVisible.value = true
  }
}

function addStep() {
  steps.value.push(newStep(steps.value.length + 1))
}

function removeStep(index) {
  steps.value.splice(index, 1)
  if (steps.value.length === 0) steps.value = [newStep(1)]
  steps.value.forEach((step, idx) => {
    if (!step.stepOrder || step.stepOrder < 1) step.stepOrder = idx + 1
  })
}

function buildStepsPayload() {
  const payload = steps.value.map((step, index) => ({
    stepOrder: Number(step.stepOrder) || index + 1,
    stepName: step.stepName?.trim(),
    stepDescription: step.stepDescription?.trim() || '',
    complianceTips: step.complianceTips?.trim() || '',
    requiredTools: step.requiredToolsText
      ? step.requiredToolsText.split(',').map(s => s.trim()).filter(Boolean)
      : [],
    images: step.imagesText
      ? step.imagesText.split(',').map(s => s.trim()).filter(Boolean)
      : [],
    complianceCheck: !!step.complianceCheck
  }))
  payload.sort((a, b) => a.stepOrder - b.stepOrder)
  return payload.map((step, index) => ({ ...step, stepOrder: index + 1 }))
}

async function saveProcess() {
  if (!form.value.processName?.trim()) {
    ElMessage.error('请输入流程名称')
    return
  }
  if (!form.value.deviceType?.trim()) {
    ElMessage.error('请选择设备类型')
    return
  }
  const stepsPayload = buildStepsPayload()
  if (!stepsPayload.length) {
    ElMessage.error('请至少添加一个步骤')
    return
  }
  if (stepsPayload.some(step => !step.stepName)) {
    ElMessage.error('请补全所有步骤名称')
    return
  }

  const payload = {
    ...form.value,
    stepsJson: JSON.stringify(stepsPayload)
  }

  saving.value = true
  try {
    if (dialogMode.value === 'edit') {
      await updateProcess(editingId.value, payload)
      ElMessage.success('流程已更新')
    } else {
      await createProcess(payload)
      ElMessage.success('流程已新增')
    }
    dialogVisible.value = false
    loadData()
  } catch {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除流程"${row.processName}"吗？`, '警告', { type: 'warning' })
    await deleteProcess(row.id)
    ElMessage.success('流程已删除')
    loadData()
  } catch {}
}
</script>

<style scoped>
@import '@/styles/admin-table.css';

/* 对话框内步骤编辑区 */
.step-editor-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 20px 0 12px;
}
.step-editor-header h3 {
  margin: 0;
  font-size: 16px;
  color: var(--adm-title-color);
}
.step-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-height: 420px;
  overflow: auto;
  padding-right: 4px;
}
.step-card {
  border: 1px solid var(--adm-border);
  border-radius: 8px;
  padding: 16px 16px 4px;
  background: var(--adm-stripe-bg);
}
html.light .step-card {
  background: #f8fafc;
  border-color: #e2e8f0;
}
.step-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.step-card-header strong {
  color: var(--adm-row-text);
}
</style>
