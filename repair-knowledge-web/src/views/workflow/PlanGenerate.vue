<template>
  <div class="plan-generate-page">
    <el-card class="mb-4">
      <template #header>
        <div class="card-header">
          <span>生成检修方案</span>
          <el-button size="small" @click="$router.push('/workflow/process')">返回</el-button>
        </div>
      </template>
      <el-form :model="form" label-position="top" v-if="!generated">
        <el-row :gutter="24">
          <el-col :span="12">
            <el-form-item label="设备型号" required>
              <el-select v-model="form.deviceModel" placeholder="选择设备型号" filterable allow-create style="width:100%;">
                <el-option label="XX-2000型压缩机" value="XX-2000型压缩机" />
                <el-option label="YD-500型电机" value="YD-500型电机" />
                <el-option label="YS-100型液压站" value="YS-100型液压站" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="检修等级" required>
              <el-radio-group v-model="form.repairLevel">
                <el-radio value="regular">日常检修</el-radio>
                <el-radio value="overhaul">大修</el-radio>
                <el-radio value="emergency">紧急检修</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="故障描述" required>
          <el-input v-model="form.faultDesc" type="textarea" :rows="4" placeholder="请详细描述故障现象..." />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="large" :loading="generating" @click="startGenerate" :disabled="!form.deviceModel || !form.faultDesc" style="width:200px;">
            {{ generating ? '正在生成...' : '开始生成方案' }}
          </el-button>
        </el-form-item>
      </el-form>

      <div v-if="generating" class="progress-section">
        <div v-for="(s, i) in progressSteps" :key="i" class="progress-step" :class="{ active: s.active, done: s.done }">
          <el-icon v-if="s.done" color="#67c23a"><CircleCheck /></el-icon>
          <el-icon v-else-if="s.active" color="#00d4ff" class="is-loading"><Loading /></el-icon>
          <el-icon v-else><CircleCheck /></el-icon>
          <span>{{ s.text }}</span>
        </div>
      </div>

      <div v-if="generatedPlan" class="result-section">
        <el-alert title="方案生成完成" type="success" :closable="false" show-icon class="mb-4" />
        <el-descriptions :column="3" border size="small" class="mb-4">
          <el-descriptions-item label="设备型号">{{ generatedPlan.deviceModel }}</el-descriptions-item>
          <el-descriptions-item label="检修等级">{{ generatedPlan.repairLevelName }}</el-descriptions-item>
          <el-descriptions-item label="预计耗时">{{ generatedPlan.totalEstimatedTime }}分钟</el-descriptions-item>
        </el-descriptions>
        <div v-for="step in generatedPlan.steps" :key="step.stepNo" class="step-block" :class="{ 'key-step': step.isKeyStep }">
          <div class="step-header">
            <span class="step-num">步骤 {{ step.stepNo }}</span>
            <el-tag v-if="step.isKeyStep" size="small" type="danger">安全关键</el-tag>
            <span class="step-time">{{ step.estimatedTime }}分钟</span>
          </div>
          <h4>{{ step.title }}</h4>
          <p>{{ step.content }}</p>
          <div v-if="step.tools?.length" class="step-tools">
            <el-tag v-for="t in step.tools" :key="t" size="small" effect="plain">{{ t }}</el-tag>
          </div>
          <el-tag v-if="step.safetyWarning" type="danger" size="small" effect="dark" class="mt-2">
            {{ step.safetyWarning }}
          </el-tag>
        </div>
        <el-button type="primary" @click="exportPdf" :disabled="!generatedPlan?.planId" class="export-btn">
          导出 PDF
        </el-button>
      </div>
    </el-card>
  </div>
</template>
<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { CircleCheck, Loading } from '@element-plus/icons-vue'
import { getToken } from '@/utils/auth'
import { exportPlanPdf } from '@/api/knowledgebase'

const form = reactive({ deviceModel: '', faultDesc: '', repairLevel: 'emergency' })
const generating = ref(false)
const generated = ref(false)
const generatedPlan = ref(null)

const progressSteps = ref([
  { text: '正在分析故障信息...', active: false, done: false },
  { text: '检索相关知识库...', active: false, done: false },
  { text: '匹配相似案例...', active: false, done: false },
  { text: '正在生成检修方案...', active: false, done: false },
  { text: '方案生成完成！', active: false, done: false },
])

async function startGenerate() {
  generating.value = true
  generated.value = true
  progressSteps.value = progressSteps.value.map(s => ({ ...s, active: false, done: false }))

  try {
    const token = getToken()
    const res = await fetch('/api/plan/generate', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': token ? 'Bearer ' + token : ''
      },
      body: JSON.stringify({
        deviceModel: form.deviceModel,
        faultDesc: form.faultDesc,
        repairLevel: form.repairLevel === 'emergency' ? 2 : form.repairLevel === 'overhaul' ? 1 : 0
      })
    })

    const reader = res.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''

    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })

      const lines = buffer.split('\n')
      buffer = lines.pop() || ''

      for (const line of lines) {
        if (line.startsWith('data:')) {
          try {
            const data = JSON.parse(line.slice(5).trim())
            handleSseEvent(data)
          } catch (e) {
            console.warn('SSE parse error:', e)
          }
        }
      }
    }
  } catch (e) {
    ElMessage.error('方案生成失败，请重试')
    generating.value = false
  }
}

function handleSseEvent(data) {
  if (data.type === 'progress') {
    const stage = data.stage || ''
    progressSteps.value.forEach((s, i) => {
      if (stage.includes('知识') || stage.includes('检索')) {
        progressSteps.value[0].done = true
        progressSteps.value[1].active = true
      } else if (stage.includes('生成')) {
        progressSteps.value[1].done = true
        progressSteps.value[2].active = true
      }
    })
  } else if (data.type === 'end') {
    progressSteps.value.forEach(s => { s.active = false; s.done = true })
    generatedPlan.value = data.plan
    generatedPlan.value.planId = data.planId
    generatedPlan.value.planNo = data.planNo
    generating.value = false
  } else if (data.type === 'error') {
    ElMessage.error(data.message || '方案生成失败')
    generating.value = false
  }
}

async function exportPdf() {
  if (!generatedPlan.value?.planId) {
    ElMessage.warning('请先生成方案')
    return
  }
  try {
    const res = await exportPlanPdf(generatedPlan.value.planId)
    const url = window.URL.createObjectURL(new Blob([res], { type: 'application/pdf' }))
    const a = document.createElement('a')
    a.href = url
    a.download = `检修方案_${generatedPlan.value.planNo || generatedPlan.value.planId}.pdf`
    a.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success('PDF 已导出')
  } catch {
    ElMessage.error('导出失败')
  }
}
</script>
<style scoped>
.plan-generate-page { padding: 20px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.mb-4 { margin-bottom: 16px; }
.progress-section { padding: 20px; }
.progress-step { display: flex; align-items: center; gap: 10px; padding: 10px 0; color: #64748b; }
.progress-step.active { color: #00d4ff; }
.progress-step.done { color: #67c23a; }
.step-block { background: rgba(0,212,255,0.04); border: 1px solid rgba(0,212,255,0.1); border-radius: 8px; padding: 16px; margin-bottom: 12px; border-left: 3px solid #00d4ff; }
.step-block.key-step { border-left-color: #f56c6c; background: rgba(245,108,108,0.04); }
.step-header { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.step-num { font-weight: 600; color: #00d4ff; font-size: 13px; }
.step-time { margin-left: auto; color: #64748b; font-size: 12px; }
.step-block h4 { margin: 0 0 4px; color: #e2e8f0; font-size: 14px; }
.step-block p { margin: 0 0 8px; color: #94a3b8; font-size: 13px; line-height: 1.6; }
.step-tools { display: flex; gap: 4px; flex-wrap: wrap; }
.mt-2 { margin-top: 8px; }
.result-section { padding: 20px 0; }
.export-btn { margin-top: 16px; }
</style>