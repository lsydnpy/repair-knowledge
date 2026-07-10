<template>
  <div class="photo-diagnosis">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>📸 拍照识故障</span>
          <el-button size="small" @click="$router.push('/diagnosis/history')">诊断历史</el-button>
        </div>
      </template>

      <div v-if="!diagnosisResult" class="upload-section">
        <el-upload
          ref="uploadRef"
          v-model:file-list="fileList"
          :auto-upload="false"
          list-type="picture-card"
          :multiple="true"
          accept="image/*">
          <el-icon><Plus /></el-icon>
        </el-upload>

        <el-form-item label="设备型号（选填）" class="mt-3">
          <el-select v-model="deviceModel" placeholder="选择或输入设备型号" filterable allow-create clearable style="width:300px;">
            <el-option v-for="d in deviceOptions" :key="d" :label="d" :value="d" />
          </el-select>
        </el-form-item>

        <!-- 手机拍照上传 -->
        <div class="mt-3">
          <el-button v-if="!showQrSection" size="small" @click="startMobileUpload">
            📱 手机拍照上传
          </el-button>
          <div v-else class="qr-section">
            <img :src="qrCodeDataUrl" alt="QR Code" class="qr-code" />
            <p class="qr-tip">请用手机扫描二维码拍照上传</p>
            <el-button size="small" @click="stopPolling(); showQrSection = false">关闭</el-button>
          </div>
        </div>

        <!-- 两步进度指示器 -->
        <div v-if="diagnosisStep > 0 && !diagnosisResult" class="step-progress">
          <div class="step-item" :class="{ active: diagnosisStep >= 1, done: diagnosisStep > 1 }">
            <div class="step-icon">
              <span v-if="diagnosisStep > 1">✓</span>
              <span v-else>🖼️</span>
            </div>
            <div class="step-info">
              <div class="step-label">步骤一：图片分析</div>
              <div class="step-desc">多模态模型识别故障</div>
              <el-progress v-if="diagnosisStep === 1" :percentage="80" :stroke-width="4" :show-text="false" status="active" />
              <el-progress v-else :percentage="100" :stroke-width="4" :show-text="false" status="success" />
            </div>
          </div>
          <div class="step-arrow">↓</div>
          <div class="step-item" :class="{ active: diagnosisStep >= 2, done: diagnosisStep > 2 }">
            <div class="step-icon">
              <span v-if="diagnosisStep > 2">✓</span>
              <span v-else>💬</span>
            </div>
            <div class="step-info">
              <div class="step-label">步骤二：文字诊断</div>
              <div class="step-desc">生成故障描述与建议</div>
              <el-progress v-if="diagnosisStep === 2" :percentage="60" :stroke-width="4" :show-text="false" status="active" />
              <el-progress v-else-if="diagnosisStep > 2" :percentage="100" :stroke-width="4" :show-text="false" status="success" />
              <el-progress v-else :percentage="0" :stroke-width="4" :show-text="false" />
            </div>
          </div>
        </div>

        <el-button type="primary" size="large" :loading="loading" :disabled="fileList.length === 0"
          @click="startDiagnosis" class="diagnose-btn">
          {{ loading ? 'AI 诊断中...' : '开始诊断' }}
        </el-button>
      </div>

      <div v-if="diagnosisResult" class="result-section">
        <div class="result-header">
          <el-tag :type="resultStatusType" size="large" class="fault-tag">
            {{ diagnosisResult.faultType || '未识别' }}
          </el-tag>
          <el-progress v-if="diagnosisResult.confidence"
            :percentage="Math.round(diagnosisResult.confidence * 100)"
            :status="diagnosisResult.confidence > 0.6 ? 'success' : 'warning'"
            :width="60" type="circle" :stroke-width="6" />
        </div>

        <template v-if="diagnosisResult.diagnosisResult">
          <el-descriptions :column="1" border size="small" class="mt-3">
            <el-descriptions-item label="故障描述">{{ diagnosisResult.diagnosisResult.faultDescription }}</el-descriptions-item>
            <el-descriptions-item label="故障部位">{{ diagnosisResult.diagnosisResult.faultLocation }}</el-descriptions-item>
          </el-descriptions>

          <div class="section-title mt-3">可能原因</div>
          <el-tag v-for="(cause, i) in diagnosisResult.diagnosisResult.possibleCauses" :key="i"
            class="cause-tag" type="warning" effect="plain">{{ cause }}</el-tag>

          <div class="section-title mt-3">检修建议</div>
          <div v-for="(s, i) in diagnosisResult.repairSuggestions" :key="i" class="suggestion-step">
            <div class="step-num">步骤 {{ i + 1 }}</div>
            <p>{{ s.step }}</p>
            <div class="step-meta">
              <el-tag v-for="t in s.tools" :key="t" size="small" effect="plain">{{ t }}</el-tag>
              <el-tag v-for="p in s.spareParts" :key="p" size="small" type="danger" effect="plain">{{ p }}</el-tag>
            </div>
          </div>
        </template>

        <div v-if="diagnosisResult.status === 2" class="fail-section">
          <el-result icon="error" title="诊断失败" sub-title="AI 诊断服务暂时不可用，请稍后重试" />
        </div>

        <div class="result-actions mt-3">
          <el-button @click="resetDiagnosis">重新拍照</el-button>
          <el-button type="primary" :disabled="!diagnosisResult.faultType"
            @click="goGeneratePlan">生成检修方案</el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { uploadDiagnosis, getDiagnosisDetail, createUploadSession, getSessionPhotos } from '@/api/diagnosis'
import QRCode from 'qrcode'

const route = useRoute()
const router = useRouter()
const uploadRef = ref(null)
const fileList = ref([])
const deviceModel = ref('')
const deviceOptions = ref(['LG-75A', 'ISW-200-315', 'Y2-280M-4', 'S11-M-1000/10', 'LG-110A'])
const loading = ref(false)
const diagnosisResult = ref(null)

// 诊断步骤状态
const diagnosisStep = ref(0) // 0=未开始, 1=图片分析中, 2=文字诊断中, 3=完成

// 二维码 & 手机上传
const showQrSection = ref(false)
const qrCodeDataUrl = ref('')
const sessionId = ref('')
const sessionPollTimer = ref(null)

const resultStatusType = computed(() => {
  if (!diagnosisResult.value) return 'info'
  if (diagnosisResult.value.status === 2) return 'danger'
  return diagnosisResult.value.confidence > 0.6 ? 'success' : 'warning'
})

// 如果路由有 id 参数，加载已有诊断结果
if (route.query.id) {
  loading.value = true
  getDiagnosisDetail(route.query.id).then(res => {
    diagnosisResult.value = res.data
  }).finally(() => { loading.value = false })
}

async function startDiagnosis() {
  stopPolling() // 停止轮询
  loading.value = true
  diagnosisStep.value = 1 // 图片分析中
  try {
    const files = fileList.value.map(f => f.raw || f)
    const res = await uploadDiagnosis(files, deviceModel.value)
    diagnosisStep.value = 3 // 完成
    diagnosisResult.value = res.data
  } catch (e) {
    ElMessage.error('诊断失败：' + (e.message || '服务异常'))
    diagnosisStep.value = 0
  } finally {
    loading.value = false
  }
}

async function startMobileUpload() {
  try {
    const res = await createUploadSession()
    sessionId.value = res.data.sessionId
    const qrUrl = `${window.location.origin}/h5/snap.html?session=${sessionId.value}`
    QRCode.toDataURL(qrUrl, { width: 200, margin: 2 })
      .then(url => { qrCodeDataUrl.value = url })
    showQrSection.value = true
    // 开始轮询
    sessionPollTimer.value = setInterval(async () => {
      try {
        const res = await getSessionPhotos(sessionId.value)
        const photos = res.data || []
        photos.forEach(p => {
          const exists = fileList.value.some(f => f.url === p.url)
          if (!exists) {
            fileList.value.push({
              name: p.filename || `photo-${Date.now()}.jpg`,
              url: p.url,
              status: 'success'
            })
          }
        })
      } catch (e) {
        console.error('Poll session photos failed:', e)
      }
    }, 2000)
  } catch (e) {
    ElMessage.error('创建上传会话失败')
  }
}

function stopPolling() {
  if (sessionPollTimer.value) {
    clearInterval(sessionPollTimer.value)
    sessionPollTimer.value = null
  }
}

function resetDiagnosis() {
  diagnosisResult.value = null
  fileList.value = []
  diagnosisStep.value = 0
}

function goGeneratePlan() {
  router.push({
    path: '/workflow/plan-generate',
    query: {
      deviceModel: deviceModel.value,
      faultDesc: diagnosisResult.value?.diagnosisResult?.faultDescription || ''
    }
  })
}

onUnmounted(() => { stopPolling() })
</script>

<style scoped>
.photo-diagnosis { padding: 20px; max-width: 800px; margin: 0 auto; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.upload-section { text-align: center; padding: 20px 0; }
.mt-3 { margin-top: 16px; }
.diagnose-btn { margin-top: 20px; width: 240px; }
.result-header { display: flex; align-items: center; gap: 16px; margin-bottom: 16px; }
.fault-tag { font-size: 16px; padding: 8px 16px; }
.section-title { font-size: 14px; font-weight: 600; color: #e2e8f0; margin-bottom: 8px; }
.cause-tag { margin: 4px; }
.suggestion-step { background: rgba(0,212,255,0.04); border: 1px solid rgba(0,212,255,0.1); border-radius: 8px; padding: 12px; margin-bottom: 8px; }
.step-num { font-size: 12px; color: #00d4ff; font-weight: 600; margin-bottom: 4px; }
.suggestion-step p { margin: 4px 0; color: #94a3b8; font-size: 13px; }
.step-meta { display: flex; gap: 4px; flex-wrap: wrap; margin-top: 4px; }
.result-actions { display: flex; gap: 12px; justify-content: center; }
.fail-section { padding: 20px 0; }

/* 两步进度 */
.step-progress { max-width: 400px; margin: 16px auto; text-align: left; }
.step-item { display: flex; align-items: flex-start; gap: 12px; padding: 12px; border-radius: 8px; border: 1px solid rgba(56,189,248,0.12); opacity: 0.5; transition: all 0.3s; }
.step-item.active { opacity: 1; border-color: #3b82f6; background: rgba(59,130,246,0.06); }
.step-item.done { opacity: 1; border-color: #22c55e; background: rgba(34,197,94,0.06); }
.step-icon { font-size: 20px; width: 32px; height: 32px; border-radius: 50%; display: flex; align-items: center; justify-content: center; background: rgba(59,130,246,0.1); flex-shrink: 0; }
.step-item.done .step-icon { background: rgba(34,197,94,0.1); }
.step-info { flex: 1; min-width: 0; }
.step-label { font-size: 13px; font-weight: 600; margin-bottom: 2px; color: #e2e8f0; }
.step-desc { font-size: 11px; color: #64748b; margin-bottom: 6px; }
.step-arrow { text-align: center; color: #64748b; font-size: 14px; line-height: 1; }

/* 二维码 */
.qr-section { text-align: center; padding: 12px; }
.qr-code { width: 160px; height: 160px; border-radius: 8px; }
.qr-tip { font-size: 12px; color: #64748b; margin: 8px 0; }
</style>
