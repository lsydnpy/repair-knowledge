<template>
  <div class="model-config-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>AI 大模型配置</span>
          <el-button type="primary" size="small" :icon="Plus" @click="openDialog()">新增模型</el-button>
        </div>
      </template>

      <el-table :data="list" v-loading="loading" stripe style="width:100%">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="modelName" label="模型名称" min-width="140" />
        <el-table-column prop="modelId" label="模型标识" width="130" />
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <el-tag :type="row.type === 'chat' ? 'primary' : 'success'" size="small">
              {{ row.type === 'chat' ? '对话' : '嵌入' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="accessType" label="接入方式" width="80" />
        <el-table-column prop="apiEndpoint" label="API 地址" min-width="200" show-overflow-tooltip />
        <el-table-column label="默认" width="70" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.defaultFlag" type="warning" size="small">默认</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-switch
              :model-value="row.enabledFlag"
              :active-value="1"
              :inactive-value="0"
              @change="handleToggle(row)"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="warning" plain :disabled="row.defaultFlag" @click="handleSetDefault(row)">
              设为默认
            </el-button>
            <el-button type="primary" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button type="danger" size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑模型' : '新增模型'" width="600px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="模型名称" prop="modelName">
          <el-input v-model="form.modelName" />
        </el-form-item>
        <el-form-item label="模型标识" prop="modelId">
          <el-input v-model="form.modelId" :disabled="isEdit" />
        </el-form-item>
        <el-form-item label="类型" prop="type">
          <el-select v-model="form.type" style="width:100%">
            <el-option label="对话 (chat)" value="chat" />
            <el-option label="嵌入 (embedding)" value="embedding" />
          </el-select>
        </el-form-item>
        <el-form-item label="接入方式" prop="accessType">
          <el-select v-model="form.accessType" style="width:100%">
            <el-option label="云端" value="cloud" />
            <el-option label="本地" value="local" />
          </el-select>
        </el-form-item>
        <el-form-item label="API 地址" prop="apiEndpoint">
          <el-input v-model="form.apiEndpoint" placeholder="https://api.example.com/v1" />
        </el-form-item>
        <el-form-item label="API 密钥">
          <el-input v-model="form.apiKey" type="password" show-password placeholder="留空不修改" />
        </el-form-item>
        <el-form-item label="调用标识" prop="modelIdentifier">
          <el-input v-model="form.modelIdentifier" placeholder="模型调用标识符" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getModelList, createModel, updateModel,
  deleteModel, setDefaultModel, toggleModelEnabled
} from '@/api/model'

const list = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formRef = ref(null)

const form = reactive({
  modelName: '',
  modelId: '',
  type: 'chat',
  accessType: 'cloud',
  apiEndpoint: '',
  apiKey: '',
  modelIdentifier: ''
})

const rules = {
  modelName: [{ required: true, message: '请输入模型名称', trigger: 'blur' }],
  modelId: [{ required: true, message: '请输入模型标识', trigger: 'blur' }],
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  accessType: [{ required: true, message: '请选择接入方式', trigger: 'change' }],
  apiEndpoint: [{ required: true, message: '请输入 API 地址', trigger: 'blur' }],
  modelIdentifier: [{ required: true, message: '请输入调用标识', trigger: 'blur' }]
}

onMounted(() => loadData())

async function loadData() {
  loading.value = true
  try {
    const res = await getModelList()
    list.value = res.data || []
  } catch (e) {
    console.error('Failed to load model list', e)
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  isEdit.value = !!row
  editingId.value = row?.id || null
  if (row) {
    form.modelName = row.modelName
    form.modelId = row.modelId
    form.type = row.type
    form.accessType = row.accessType
    form.apiEndpoint = row.apiEndpoint || ''
    form.apiKey = ''
    form.modelIdentifier = row.modelIdentifier || ''
  } else {
    form.modelName = ''
    form.modelId = ''
    form.type = 'chat'
    form.accessType = 'cloud'
    form.apiEndpoint = ''
    form.apiKey = ''
    form.modelIdentifier = ''
  }
  dialogVisible.value = true
}

async function handleSave() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  saving.value = true
  try {
    if (isEdit.value) {
      await updateModel(editingId.value, form)
      ElMessage.success('模型已更新')
    } else {
      await createModel(form)
      ElMessage.success('模型已添加')
    }
    dialogVisible.value = false
    loadData()
  } catch (e) {
    console.error('Save failed', e)
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除模型 "${row.modelName}" 吗？`, '警告', {
      confirmButtonText: '确定删除',
      type: 'warning'
    })
    await deleteModel(row.id)
    ElMessage.success('模型已删除')
    loadData()
  } catch {
    // cancelled or error
  }
}

async function handleSetDefault(row) {
  try {
    await ElMessageBox.confirm(
      `确定将 "${row.modelName}" 设为默认${row.type === 'chat' ? '对话' : '嵌入'}模型？`,
      '提示',
      { confirmButtonText: '确定', type: 'info' }
    )
    await setDefaultModel(row.id)
    ElMessage.success('默认模型已更新')
    loadData()
  } catch {
    // cancelled or error
  }
}

async function handleToggle(row) {
  try {
    await toggleModelEnabled(row.id)
    ElMessage.success(row.enabledFlag ? '模型已禁用' : '模型已启用')
    loadData()
  } catch {
    // error
  }
}
</script>

<style scoped>
.model-config-page :deep(.el-card) {
  background: var(--panel-bg, rgba(10,18,30,0.92));
  border: 1px solid var(--border-color, rgba(0,212,255,0.18));
  border-radius: 14px;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}
.model-config-page :deep(.el-table) {
  --el-table-bg-color: transparent;
}
.model-config-page :deep(.el-table thead th) {
  font-size: 12px;
  color: var(--text-secondary, #64748b);
  background: rgba(0,212,255,0.02);
}
.model-config-page :deep(.el-table tbody td) {
  font-size: 13px;
  color: var(--text-color, #cbd5e1);
  border-bottom: 1px solid var(--border-color, rgba(0,212,255,0.04));
}
.model-config-page :deep(.el-dialog) {
  --el-dialog-bg-color: var(--panel-bg, rgba(10,18,30,0.98));
}
.model-config-page :deep(.el-form-item__label) {
  color: var(--text-secondary, #64748b);
}
</style>
