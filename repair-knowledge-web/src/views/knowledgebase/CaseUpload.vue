<template>
  <div class="case-upload-page">
    <el-card class="form-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">上传检修案例</span>
        </div>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" class="case-form">
        <!-- 案例标题 -->
        <el-form-item label="案例标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入案例标题" maxlength="200" show-word-limit />
        </el-form-item>

        <!-- 故障描述 -->
        <el-form-item label="故障描述" prop="faultDescription">
          <el-input
            v-model="form.faultDescription"
            type="textarea"
            :rows="6"
            maxlength="1000"
            show-word-limit
            placeholder="请按'现象 + 时间 + 工况 + 异常表现'描述，例如：运行40分钟后高温停机，排气温度108℃"
          />
          <div class="field-hint-wrap">
            <el-text size="small" type="info">建议写清设备状态、异常数值、触发条件和现场环境，方便后续检索。</el-text>
            <el-button class="ai-btn" type="primary" size="small" :icon="MagicStick" :loading="analyzing" @click="handleAiAssist">
              <span v-if="!analyzing">AI辅助分析</span>
              <span v-else>分析中...</span>
            </el-button>
          </div>
        </el-form-item>

        <!-- 故障分析 - 重点区域 -->
        <el-form-item label="故障分析" prop="faultAnalysis" v-if="form.faultAnalysis" class="highlight-section">
          <div class="analysis-label">
            <el-icon><MagicStick /></el-icon>
            <span>AI 生成分析</span>
          </div>
          <el-input
            v-model="form.faultAnalysis"
            type="textarea"
            :rows="8"
            maxlength="1500"
            show-word-limit
            class="analysis-textarea"
            placeholder="AI将根据故障描述生成专业分析..."
          />
        </el-form-item>

        <!-- 解决方法 -->
        <el-form-item label="解决方法" prop="solution">
          <el-input
            v-model="form.solution"
            type="textarea"
            :rows="7"
            maxlength="2000"
            show-word-limit
            placeholder="请详细描述处理步骤、更换备件、复测结果和注意事项，建议使用编号列表"
          />
        </el-form-item>

        <el-divider />

        <!-- 设备信息 -->
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="设备型号">
              <el-input v-model="form.deviceModel" placeholder="例如 CG125" maxlength="100" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="设备类型">
              <el-select v-model="form.deviceType" placeholder="请选择或输入" filterable allow-create style="width: 100%">
                <el-option v-for="item in deviceTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="故障类别">
              <el-select v-model="form.faultCategory" placeholder="请选择" style="width: 100%">
                <el-option label="机械故障" value="mechanical" />
                <el-option label="电气故障" value="electrical" />
                <el-option label="油路故障" value="fuel" />
                <el-option label="冷却故障" value="cooling" />
                <el-option label="其他" value="other" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="严重程度">
              <el-rate v-model="form.severity" :texts="['轻微', '一般', '严重', '致命']" show-text :max="4" />
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 附件 -->
        <el-form-item label="附件文件">
          <el-upload v-model:file-list="fileList" action="#" :auto-upload="false" multiple :limit="5" accept=".pdf,.doc,.docx,.jpg,.png,.mp4">
            <el-button type="primary" class="upload-btn">选择文件</el-button>
            <template #tip>
              <span class="upload-tip">支持 pdf/doc/jpg/png/mp4，最多5个文件，每个不超过50MB</span>
            </template>
          </el-upload>
        </el-form-item>

        <!-- 操作按钮 -->
        <el-form-item class="form-actions">
          <el-button type="primary" size="large" :loading="submitting" @click="handleSubmit('audit')">
            提交审核
          </el-button>
          <el-button size="large" @click="handleSubmit('draft')">保存草稿</el-button>
          <el-button @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { MagicStick } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { uploadCase } from '@/api/knowledgebase'
import { getDevices, caseAnalyze } from '@/api/knowledge'

const router = useRouter()
const formRef = ref(null)
const submitting = ref(false)
const analyzing = ref(false)
const fileList = ref([])
const deviceTypeOptions = ref([])

const form = reactive({
  title: '',
  faultDescription: '',
  faultAnalysis: '',
  solution: '',
  deviceModel: '',
  deviceType: '',
  faultCategory: '',
  severity: 2
})

const rules = {
  title: [{ required: true, message: '请输入案例标题', trigger: 'blur' }],
  faultDescription: [{ required: true, message: '请描述故障现象', trigger: 'blur' }],
  solution: [{ required: true, message: '请描述解决方法', trigger: 'blur' }]
}

async function loadDeviceTypes() {
  try {
    const res = await getDevices()
    deviceTypeOptions.value = res.data || []
  } catch {
    deviceTypeOptions.value = [
      { value: '压缩机', label: '压缩机' },
      { value: '泵', label: '泵' },
      { value: '电机', label: '电机' },
      { value: '变压器', label: '变压器' },
      { value: '控制系统', label: '控制系统' }
    ]
  }
}

async function handleAiAssist() {
  if (!form.faultDescription) {
    ElMessage.warning('请先填写故障描述')
    return
  }
  analyzing.value = true
  try {
    const res = await caseAnalyze({
      faultDescription: form.faultDescription,
      deviceModel: form.deviceModel,
      faultCategory: form.faultCategory
    })
    form.faultAnalysis = res.data
    ElMessage.success('AI分析已完成')
  } catch (e) {
    ElMessage.error('AI分析失败，请稍后重试')
  } finally {
    analyzing.value = false
  }
}

async function handleSubmit(mode) {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await uploadCase({
      title: form.title,
      faultDescription: form.faultDescription,
      faultAnalysis: form.faultAnalysis,
      solution: form.solution,
      deviceModel: form.deviceModel,
      deviceType: form.deviceType,
      faultCategory: form.faultCategory,
      severity: form.severity
    })
    ElMessage.success(mode === 'audit' ? '提交审核成功！' : '草稿已保存')
    router.push('/knowledgebase/my-cases')
  } catch {
    ElMessage.error('提交失败')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadDeviceTypes()
})
</script>

<style scoped>
.case-upload-page {
  max-width: 900px;
  margin: 0 auto;
}

.form-card {
  background: var(--card-bg, #ffffff);
  border: 1px solid var(--border-color, #e8edf3);
  border-radius: 12px;
  box-shadow: 0 4px 16px var(--card-shadow, rgba(0, 0, 0, 0.06));
}

.card-header {
  display: flex;
  align-items: center;
}

.card-title {
  font-size: 18px;
  font-weight: 700;
  color: var(--heading-color, #1f2329);
}

.case-form {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

/* AI分析按钮 */
.ai-btn {
  background: linear-gradient(135deg, #1890ff, #096dd9);
  border: none;
  font-weight: 500;
}

.ai-btn:hover {
  background: linear-gradient(135deg, #40a9ff, #1890ff);
  box-shadow: 0 2px 8px rgba(24, 144, 255, 0.4);
}

/* 故障分析高亮区域 */
.highlight-section {
  position: relative;
}

.highlight-section::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 3px;
  background: linear-gradient(180deg, #1890ff, #818cf8);
  border-radius: 2px;
}

.analysis-label {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--primary-color, #1890ff);
  margin-bottom: 8px;
  font-weight: 500;
}

.analysis-textarea :deep(.el-textarea__inner) {
  background: var(--analysis-bg, rgba(24, 144, 255, 0.04));
  border-color: var(--analysis-border, rgba(24, 144, 255, 0.2));
}

/* 上传按钮 - 白色文字 */
.upload-btn {
  color: #ffffff !important;
  font-weight: 500;
}

/* 上传提示 */
.upload-tip {
  font-size: 12px;
  color: var(--text-secondary, #94a3b8);
  margin-left: 8px;
}

/* 分割线 */
.case-form :deep(.el-divider) {
  margin: 16px 0;
  border-color: var(--border-color, #e8edf3);
}

/* 表单项间距 */
.case-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

/* 操作按钮 */
.form-actions :deep(.el-form-item__content) {
  gap: 12px;
  padding-top: 8px;
  border-top: 1px solid var(--border-color, #e8edf3);
}

/* ========== 浅色主题 ========== */
:root .case-upload-page {
  --card-bg: #ffffff;
  --heading-color: #1f2329;
  --border-color: #e8edf3;
  --card-shadow: rgba(0, 0, 0, 0.06);
  --text-secondary: #6e7885;
  --analysis-bg: rgba(24, 144, 255, 0.04);
  --analysis-border: rgba(24, 144, 255, 0.2);
}

/* ========== 深色主题 ========== */
:root.dark .case-upload-page,
.dark .case-upload-page {
  --card-bg: rgba(30, 42, 56, 0.85);
  --heading-color: #e8f3ff;
  --border-color: rgba(56, 189, 248, 0.15);
  --card-shadow: rgba(0, 0, 0, 0.3);
  --text-secondary: #8fa4b8;
  --analysis-bg: rgba(24, 144, 255, 0.08);
  --analysis-border: rgba(56, 189, 248, 0.3);
}

.dark .form-card {
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.4);
}

.dark .form-actions :deep(.el-form-item__content) {
  border-top-color: rgba(56, 189, 248, 0.1);
}

.dark .case-form :deep(.el-divider) {
  border-color: rgba(56, 189, 248, 0.1);
}

.dark .case-form :deep(.el-form-item__label) {
  color: #d0dce8;
}
</style>
