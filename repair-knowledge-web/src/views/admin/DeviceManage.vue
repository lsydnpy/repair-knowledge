<template>
  <div class="admin-list device-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>设备管理</span>
          <div class="header-right">
            <el-select v-model="typeFilter" placeholder="设备类型" size="small" style="width:120px" clearable @change="loadDevices">
              <el-option v-for="d in deviceTypes" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
            <el-input v-model="keyword" placeholder="搜索设备名称/型号" size="small" style="width:200px" clearable @keyup.enter="loadDevices">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-button type="primary" size="small" @click="loadDevices">搜索</el-button>
            <el-button type="success" size="small" :icon="Plus" @click="openDialog()">新增</el-button>
          </div>
        </div>
      </template>

      <el-table :data="devices" v-loading="loading" stripe style="width:100%">
        <el-table-column prop="id" label="ID" width="70" align="center" />
        <el-table-column prop="deviceName" label="设备名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="deviceModel" label="设备型号" min-width="120" show-overflow-tooltip />
        <el-table-column prop="deviceType" label="设备类型" min-width="130" show-overflow-tooltip />
        <el-table-column prop="manufacturer" label="生产厂商" min-width="130" show-overflow-tooltip />
        <el-table-column prop="description" label="描述" min-width="150" show-overflow-tooltip />
        <el-table-column prop="createTime" label="创建时间" min-width="145" align="center" />
        <el-table-column label="操作" width="150" fixed="right" align="center">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button type="danger" link size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize" v-model:current-page="page" @current-change="loadDevices" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑设备' : '新增设备'" width="600px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="设备名称" prop="deviceName">
          <el-input v-model="form.deviceName" />
        </el-form-item>
        <el-form-item label="设备型号" prop="deviceModel">
          <el-input v-model="form.deviceModel" />
        </el-form-item>
        <el-form-item label="设备类型" prop="deviceType">
          <el-select v-model="form.deviceType" style="width:100%">
            <el-option v-for="d in deviceTypes" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="生产厂商" prop="manufacturer">
          <el-input v-model="form.manufacturer" />
        </el-form-item>
        <el-form-item label="设备描述">
          <el-input v-model="form.description" type="textarea" :rows="3" />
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
import { Search, Plus } from '@element-plus/icons-vue'
import { ElMessageBox, ElMessage } from 'element-plus'
import { getDevices, createDevice, updateDevice, deleteDevice } from '@/api/system'

const deviceTypes = [
  { value: '压缩机', label: '压缩机' }, { value: '泵', label: '泵' },
  { value: '电机', label: '电机' }, { value: '变压器', label: '变压器' },
  { value: '控制系统', label: '控制系统' }
]

const devices = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const keyword = ref('')
const typeFilter = ref('')
const dialogVisible = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formRef = ref(null)

const form = reactive({ deviceName: '', deviceModel: '', deviceType: '', manufacturer: '', description: '' })
const rules = {
  deviceName: [{ required: true, message: '请输入设备名称', trigger: 'blur' }],
  deviceModel: [{ required: true, message: '请输入设备型号', trigger: 'blur' }],
  deviceType: [{ required: true, message: '请选择设备类型', trigger: 'change' }]
}

onMounted(() => loadDevices())

async function loadDevices() {
  loading.value = true
  try {
    const res = await getDevices({ page: page.value, pageSize: pageSize.value, keyword: keyword.value, deviceType: typeFilter.value || undefined })
    devices.value = res.data.records
    total.value = res.data.total
  } catch {} finally { loading.value = false }
}

function openDialog(row) {
  isEdit.value = !!row
  editingId.value = row?.id || null
  if (row) {
    form.deviceName = row.deviceName
    form.deviceModel = row.deviceModel
    form.deviceType = row.deviceType
    form.manufacturer = row.manufacturer || ''
    form.description = row.description || ''
  } else {
    form.deviceName = ''; form.deviceModel = ''; form.deviceType = ''; form.manufacturer = ''; form.description = ''
  }
  dialogVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (isEdit.value) {
      await updateDevice(editingId.value, form)
      ElMessage.success('设备已更新')
    } else {
      await createDevice(form)
      ElMessage.success('设备已添加')
    }
    dialogVisible.value = false
    loadDevices()
  } catch {} finally { saving.value = false }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除设备"${row.deviceName}(${row.deviceModel})"吗？`, '警告', { confirmButtonText: '确定删除', type: 'warning' })
    await deleteDevice(row.id)
    ElMessage.success('设备已删除')
    loadDevices()
  } catch {}
}
</script>

<style scoped>
@import '@/styles/admin-table.css';
</style>
