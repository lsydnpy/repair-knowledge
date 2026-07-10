<template>
  <div class="sysconfig-page">
    <div class="config-grid">
      <!-- 系统配置 -->
      <div class="card">
        <div class="card-title">系统配置</div>
        <div class="card-body">
          <el-form label-position="top" :model="config" class="compact-form">
            <el-form-item label="系统名称">
              <el-input v-model="config.siteName" />
            </el-form-item>
            <el-form-item label="检索结果数量 (TopK)">
              <el-input-number v-model="config.retrievalTopK" :min="1" :max="20" />
            </el-form-item>
            <el-form-item label="数据备份周期">
              <el-select v-model="config.backupCycle" style="width:100%;">
                <el-option label="每天" value="daily" />
                <el-option label="每周" value="weekly" />
                <el-option label="每月" value="monthly" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="save">保存配置</el-button>
              <el-button @click="reset">恢复默认</el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>

      <!-- MinIO 存储桶 -->
      <div class="card">
        <div class="card-title">
          MinIO 存储桶管理
          <el-tag v-if="currentBucket" type="success" size="small" style="margin-left:8px;">当前: {{ currentBucket }}</el-tag>
        </div>
        <div class="card-body">
          <div class="minio-toolbar">
            <el-input v-model="newBucketName" placeholder="请输入新存储桶名称" style="width:220px;" />
            <el-button type="primary" :loading="createLoading" @click="handleCreate">创建存储桶</el-button>
            <el-button @click="fetchBuckets">刷新列表</el-button>
          </div>
          <el-table :data="bucketList" border size="small" class="minio-table">
            <el-table-column prop="name" label="存储桶名称" min-width="140" />
            <el-table-column prop="creationDate" label="创建时间" width="180">
              <template #default="{row}">{{ formatDate(row.creationDate) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="90" align="center">
              <template #default="{row}">
                <el-tag v-if="row.current" type="success" size="small">使用中</el-tag>
                <el-tag v-else type="info" size="small">未使用</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" align="center">
              <template #default="{row}">
                <el-button v-if="!row.current" type="danger" size="small" link @click="handleDelete(row.name)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-alert v-if="bucketList.length === 0" class="minio-empty-alert" title="暂无存储桶或 MinIO 未连接" type="info" :closable="false" style="margin-top:10px;" />
        </div>
      </div>
    </div>

    <!-- AI 模型配置（全宽） -->
    <div class="card ai-model-card">
      <div class="card-title">
        AI 大模型配置
        <el-tag size="small" style="margin-left:8px;">切换模型后立即生效于 AI 助手和 AI 分析</el-tag>
      </div>
      <div class="card-body">
        <div class="ai-presets">
          <div
            v-for="p in presets"
            :key="p.modelId"
            class="preset-item"
            :class="{ active: form.modelId === p.modelId }"
            @click="selectPreset(p)"
          >
            <div class="preset-icon" :style="{ background: p.color }">{{ p.icon }}</div>
            <div class="preset-info">
              <span class="preset-name">{{ p.modelName }}</span>
              <span class="preset-desc">{{ p.desc }}</span>
            </div>
            <el-tag v-if="form.modelId === p.modelId && form.isDefault" type="success" size="small">当前使用</el-tag>
          </div>
          <div class="preset-item preset-add" @click="showAddDialog = true">
            <div class="preset-icon add-icon">+</div>
            <div class="preset-info">
              <span class="preset-name">添加模型</span>
              <span class="preset-desc">自定义其他 AI 模型</span>
            </div>
          </div>
        </div>

        <el-divider />

        <el-form label-position="top" :model="form" class="compact-form ai-form">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="API 地址">
                <el-input v-model="form.apiEndpoint" placeholder="https://api.deepseek.com/v1" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="模型标识">
                <el-input v-model="form.modelIdentifier" placeholder="deepseek-chat" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="24">
              <el-form-item label="API Key">
                <el-input v-model="form.apiKey" placeholder="sk-xxxxxxxxxxxxxxxxxxxxxxxx" show-password>
                  <template #prefix><el-icon><Key /></el-icon></template>
                </el-input>
              </el-form-item>
            </el-col>
          </el-row>
          <div class="ai-form-actions">
            <el-button type="primary" :loading="saving" @click="handleSaveModel">保存并启用</el-button>
            <el-button @click="handleTestConnection" :loading="testing">测试连接</el-button>
          </div>
        </el-form>
      </div>
    </div>

    <!-- 添加模型弹窗 -->
    <el-dialog v-model="showAddDialog" title="添加自定义模型" width="520px" :close-on-click-modal="false">
      <el-form ref="addFormRef" :model="addForm" label-position="top" :rules="addRules">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="模型名称" prop="modelName">
              <el-input v-model="addForm.modelName" placeholder="如：Claude、Gemini" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="模型标识" prop="modelId">
              <el-input v-model="addForm.modelId" placeholder="如：claude-sonnet-4" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="API 地址" prop="apiEndpoint">
              <el-input v-model="addForm.apiEndpoint" placeholder="https://api.example.com/v1" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="模型调用标识" prop="modelIdentifier">
              <el-input v-model="addForm.modelIdentifier" placeholder="claude-sonnet-4-20250514" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="API Key" prop="apiKey">
          <el-input v-model="addForm.apiKey" placeholder="sk-xxxxxxxxxxxxxxxxxxxxxxxx" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" :loading="addSaving" @click="handleAddModel">创建并启用</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Key } from '@element-plus/icons-vue'
import { listBucketsApi, createBucketApi, deleteBucketApi, getCurrentBucketApi } from '@/api/minio'
import { getModelList, updateModel, setDefaultModel, createModel } from '@/api/model'

/* ===== 系统配置 ===== */
const config = reactive({ siteName: '设备检修知识检索系统', retrievalTopK: 5, backupCycle: 'daily' })
function save() { ElMessage.success('配置已保存') }
function reset() { ElMessage.success('已恢复默认值') }

/* ===== MinIO ===== */
const bucketList = ref([])
const currentBucket = ref('')
const newBucketName = ref('')
const createLoading = ref(false)

async function fetchBuckets() {
  const res = await listBucketsApi()
  if (res.code === 200) bucketList.value = res.data || []
  const cur = await getCurrentBucketApi()
  if (cur.code === 200) currentBucket.value = cur.data?.bucket || ''
}
async function handleCreate() {
  const name = newBucketName.value.trim()
  if (!name) { ElMessage.warning('请输入存储桶名称'); return }
  if (!/^[a-z0-9][a-z0-9-]{1,61}[a-z0-9]$/.test(name)) { ElMessage.warning('存储桶名称只能包含小写字母、数字和连字符，长度3-63字符'); return }
  createLoading.value = true
  try {
    const res = await createBucketApi(name)
    if (res.code === 200) { ElMessage.success('存储桶创建成功'); newBucketName.value = ''; await fetchBuckets() }
    else ElMessage.error(res.message || '创建失败')
  } finally { createLoading.value = false }
}
async function handleDelete(name) {
  try {
    await ElMessageBox.confirm(`确定删除存储桶 "${name}" 吗？`, '提示', { type: 'warning' })
    const res = await deleteBucketApi(name)
    if (res.code === 200) { ElMessage.success('删除成功'); await fetchBuckets() }
    else ElMessage.error(res.message || '删除失败')
  } catch {}
}
function formatDate(dateStr) { if (!dateStr) return '-'; const d = new Date(dateStr); return isNaN(d) ? dateStr : d.toLocaleString() }

/* ===== AI 模型 ===== */
const presets = [
  { modelId: 'deepseek-chat', modelName: 'DeepSeek', icon: 'D', color: '#3b82f6', desc: '高性价比，擅长代码与推理', apiEndpoint: 'https://api.deepseek.com/v1', modelIdentifier: 'deepseek-chat' },
  { modelId: 'mimo-auto', modelName: 'MiMo', icon: 'M', color: '#f97316', desc: '小米自研，中文理解能力强', apiEndpoint: 'https://api.mimo.ai/v1', modelIdentifier: 'mimo-auto' },
  { modelId: 'moonshot-v1-8k', modelName: 'Kimi', icon: 'K', color: '#8b5cf6', desc: '长上下文，擅长文档分析', apiEndpoint: 'https://api.moonshot.cn/v1', modelIdentifier: 'moonshot-v1-8k' },
  { modelId: 'qwen-plus', modelName: '通义千问', icon: 'Q', color: '#06b6d4', desc: '阿里云，多模态能力强', apiEndpoint: 'https://dashscope.aliyuncs.com/compatible-mode/v1', modelIdentifier: 'qwen-plus' },
  { modelId: 'glm-4', modelName: '智谱GLM', icon: 'G', color: '#10b981', desc: '清华系，学术与知识问答', apiEndpoint: 'https://open.bigmodel.cn/api/paas/v4', modelIdentifier: 'glm-4' },
  { modelId: 'ernie-4', modelName: '文心一言', icon: 'E', color: '#ef4444', desc: '百度，中文NLP能力强', apiEndpoint: 'https://aip.baidubce.com', modelIdentifier: 'ernie-4' },
]

const form = reactive({
  id: null,
  modelId: '',
  modelName: '',
  apiEndpoint: '',
  apiKey: '',
  modelIdentifier: '',
  isDefault: false
})

const saving = ref(false)
const testing = ref(false)

function selectPreset(p) {
  form.modelId = p.modelId
  form.modelName = p.modelName
  form.apiEndpoint = p.apiEndpoint
  form.modelIdentifier = p.modelIdentifier
  // apiKey 保留用户输入，不清空
}

async function loadModels() {
  try {
    const res = await getModelList()
    const list = res.data || []
    // 找到当前启用的 chat 模型
    const active = list.find(m => m.type === 'chat' && m.isDefault === 1)
    if (active) {
      form.id = active.id
      form.modelId = active.modelId
      form.modelName = active.modelName
      form.apiEndpoint = active.apiEndpoint
      form.apiKey = active.apiKey || ''
      form.modelIdentifier = active.modelIdentifier
      form.isDefault = true
    }
  } catch {}
}

async function handleSaveModel() {
  if (!form.apiKey) { ElMessage.warning('请输入 API Key'); return }
  if (!form.apiEndpoint) { ElMessage.warning('请输入 API 地址'); return }
  if (!form.modelIdentifier) { ElMessage.warning('请输入模型标识'); return }

  saving.value = true
  try {
    if (form.id) {
      await updateModel(form.id, {
        modelId: form.modelId,
        modelName: form.modelName,
        type: 'chat',
        accessType: 'cloud',
        apiEndpoint: form.apiEndpoint,
        apiKey: form.apiKey,
        modelIdentifier: form.modelIdentifier,
        isDefault: 1,
        isEnabled: 1
      })
    }
    await setDefaultModel(form.id)
    form.isDefault = true
    ElMessage.success(`已切换为 ${form.modelName}，AI 助手将使用新模型`)
  } catch (e) {
    ElMessage.error('保存失败: ' + (e.message || '未知错误'))
  } finally {
    saving.value = false
  }
}

async function handleTestConnection() {
  if (!form.apiKey) { ElMessage.warning('请先输入 API Key'); return }
  testing.value = true
  try {
    // 简单测试：发一个轻量请求
    const res = await fetch(form.apiEndpoint + '/models', {
      headers: { 'Authorization': `Bearer ${form.apiKey}` }
    })
    if (res.ok) {
      ElMessage.success('连接成功，API Key 有效')
    } else {
      ElMessage.warning(`连接返回 ${res.status}，请检查 API Key 和地址`)
    }
  } catch {
    ElMessage.error('连接失败，请检查网络或 API 地址')
  } finally {
    testing.value = false
  }
}

/* ===== 添加自定义模型 ===== */
const showAddDialog = ref(false)
const addSaving = ref(false)
const addFormRef = ref(null)
const addForm = reactive({
  modelName: '',
  modelId: '',
  apiEndpoint: '',
  modelIdentifier: '',
  apiKey: ''
})
const addRules = {
  modelName: [{ required: true, message: '请输入模型名称', trigger: 'blur' }],
  modelId: [{ required: true, message: '请输入模型标识', trigger: 'blur' }],
  apiEndpoint: [{ required: true, message: '请输入 API 地址', trigger: 'blur' }],
  modelIdentifier: [{ required: true, message: '请输入模型调用标识', trigger: 'blur' }]
}

async function handleAddModel() {
  if (!addFormRef.value) return
  try {
    await addFormRef.value.validate()
  } catch {
    return
  }
  addSaving.value = true
  try {
    const res = await createModel({
      ...addForm,
      type: 'chat',
      accessType: 'cloud',
      isDefault: 1,
      isEnabled: 1
    })
    // 创建成功后，将新模型填入主表单并设为默认
    const newModel = res.data
    form.id = newModel.id
    form.modelId = newModel.modelId
    form.modelName = newModel.modelName
    form.apiEndpoint = newModel.apiEndpoint
    form.apiKey = newModel.apiKey || ''
    form.modelIdentifier = newModel.modelIdentifier
    form.isDefault = true
    await setDefaultModel(newModel.id)
    showAddDialog.value = false
    ElMessage.success(`模型 ${addForm.modelName} 已创建并启用`)
    addForm.modelName = ''
    addForm.modelId = ''
    addForm.apiEndpoint = ''
    addForm.modelIdentifier = ''
    addForm.apiKey = ''
  } catch (e) {
    ElMessage.error('创建失败: ' + (e.message || '未知错误'))
  } finally {
    addSaving.value = false
  }
}

onMounted(() => { fetchBuckets(); loadModels() })
</script>

<style scoped>
/* ===== 变量 ===== */
.sysconfig-page { --sc-bg: rgba(22,34,52,0.9); --sc-border: rgba(56,189,248,0.12); --sc-title: #e8f3ff; --sc-text: #e2e8f0; --sc-dim: #8899aa; --sc-divider: rgba(56,189,248,0.06); }
html.light .sysconfig-page { --sc-bg: #ffffff; --sc-border: #e2e8f0; --sc-title: #1e293b; --sc-text: #2c3e50; --sc-dim: #64748b; --sc-divider: #f1f5f9; }

.sysconfig-page { padding: 14px; display: flex; flex-direction: column; gap: 12px; }
.config-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; align-items: stretch; }
.card { background: var(--sc-bg); border: 1px solid var(--sc-border); border-radius: 8px; display: flex; flex-direction: column; }
.card-title { padding: 12px 18px; font-size: 14px; font-weight: 600; color: var(--sc-title); border-bottom: 1px solid var(--sc-divider); display: flex; align-items: center; flex-shrink: 0; }
.card-body { padding: 14px 18px 12px; flex: 1; display: flex; flex-direction: column; }

.compact-form { flex: 1; display: flex; flex-direction: column; }
.compact-form :deep(.el-form-item) { margin-bottom: 12px; }
.compact-form :deep(.el-form-item:last-child) { margin-bottom: 0; }
.compact-form :deep(.el-form-item__label) { color: var(--sc-dim); padding-bottom: 2px; font-size: 13px; }

/* MinIO */
.minio-toolbar { display: flex; gap: 8px; align-items: center; margin-bottom: 10px; flex-wrap: wrap; }
.minio-table { width: 100%; flex: 1; }
.minio-table :deep(.el-table) { --el-table-bg-color: transparent; --el-table-header-bg-color: rgba(56,189,248,0.04); --el-table-header-text-color: var(--sc-dim); --el-table-row-hover-bg-color: rgba(56,189,248,0.04); --el-table-border-color: var(--sc-divider); --el-text-color-regular: var(--sc-text); }
html.light .minio-table :deep(.el-table) { --el-table-header-bg-color: #f8fafc; --el-table-header-text-color: #64748b; --el-table-row-hover-bg-color: #f5f7fa; --el-table-border-color: #e8edf3; --el-text-color-regular: #2c3e50; }
.minio-table :deep(.el-table thead th) { font-size: 12px; font-weight: 500; white-space: nowrap; padding: 8px 0; }
.minio-table :deep(.el-table tbody td) { padding: 8px 0; }
.minio-table :deep(.el-table__empty-block) { min-height: 60px; }
.minio-table :deep(.el-alert) { margin-top: 8px; }
.minio-empty-alert { background-color: var(--sc-bg) !important; border-color: var(--sc-border) !important; }
.minio-empty-alert :deep(.el-alert__title) { color: var(--sc-text); }
.minio-empty-alert :deep(.el-alert__icon) { color: var(--sc-dim); }
html.light .minio-empty-alert { background-color: #e0f2fe !important; border-color: #bae6fd !important; }
html.light .minio-empty-alert :deep(.el-alert__title) { color: #0369a1; }
html.light .minio-empty-alert :deep(.el-alert__icon) { color: #0ea5e9; }

/* AI 模型 */
.ai-model-card { width: 100%; }
.ai-presets { display: grid; grid-template-columns: repeat(6, 1fr); gap: 8px; overflow-x: auto; flex-shrink: 0; }
.preset-item {
  display: flex; align-items: center; gap: 8px;
  padding: 8px 10px; border-radius: 8px; cursor: pointer;
  border: 1px solid var(--sc-border); transition: all 0.15s; min-width: 0;
}
.preset-item:hover { border-color: rgba(56,189,248,0.3); }
.preset-item.active { border-color: #3b82f6; background: rgba(59,130,246,0.06); }
html.light .preset-item.active { background: #eff6ff; border-color: #3b82f6; }
.preset-icon {
  width: 28px; height: 28px; border-radius: 6px;
  display: flex; align-items: center; justify-content: center;
  color: #fff; font-weight: 700; font-size: 12px; flex-shrink: 0;
}
.preset-info { display: flex; flex-direction: column; gap: 0; min-width: 0; }
.preset-add { border-style: dashed; justify-content: center; }
.preset-add:hover { border-color: #3b82f6; background: rgba(59,130,246,0.04); }
.add-icon { background: transparent !important; border: 1px dashed var(--sc-dim); color: var(--sc-dim); font-size: 18px; }
.preset-name { font-size: 12px; font-weight: 600; color: var(--sc-text); line-height: 1.3; }
.preset-desc { font-size: 10px; color: var(--sc-dim); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; line-height: 1.3; }

.ai-form :deep(.el-divider) { margin: 12px 0; border-color: var(--sc-divider); }
.ai-form :deep(.el-form-item) { margin-bottom: 12px; }
.ai-form :deep(.el-input__wrapper) { background: var(--sc-bg); box-shadow: 0 0 0 1px var(--sc-border) inset; }
html.light .ai-form :deep(.el-input__wrapper) { background: #f8fafc; box-shadow: 0 0 0 1px #e2e8f0 inset; }
.ai-form :deep(.el-input__inner) { color: var(--sc-text); }
.ai-form :deep(.el-input__inner::placeholder) { color: var(--sc-dim); }
.ai-form-actions { display: flex; gap: 8px; }

@media (max-width: 1200px) { .ai-presets { grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 1024px) { .config-grid { grid-template-columns: 1fr; } .ai-presets { grid-template-columns: repeat(2, 1fr); } }
@media (max-width: 640px) { .ai-presets { grid-template-columns: 1fr; } }
</style>
