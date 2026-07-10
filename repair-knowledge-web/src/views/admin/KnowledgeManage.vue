<template>
  <div class="admin-list knowledge-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>知识库管理</span>
          <div class="header-right">
            <el-select v-model="auditFilter" placeholder="审核状态" size="small" style="width:120px" clearable @change="loadData">
              <el-option label="草稿" :value="0" />
              <el-option label="已发布" :value="1" />
              <el-option label="已下架" :value="2" />
            </el-select>
            <el-input v-model="keyword" placeholder="搜索标题" size="small" style="width:200px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-button type="primary" size="small" @click="loadData">搜索</el-button>
            <el-button type="success" size="small" :icon="Plus" @click="openDialog()">新增</el-button>
          </div>
        </div>
      </template>

      <el-table :data="list" v-loading="loading" stripe style="width:100%">
        <el-table-column prop="id" label="ID" width="80" align="center" />
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column label="分类" min-width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.category === 'manual' ? 'success' : row.category === 'case' ? 'warning' : 'info'">
              {{ row.category === 'manual' ? '手册' : row.category === 'case' ? '案例' : '规范' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="deviceModel" label="设备型号" min-width="140" show-overflow-tooltip />
        <el-table-column label="来源" min-width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.source === 'system' ? '' : 'primary'">{{ row.source === 'system' ? '系统' : '用户' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="审核" min-width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.statusName ? (row.status === 1 ? 'success' : row.status === 0 ? 'warning' : 'danger') : (row.auditStatus === 0 ? 'warning' : row.auditStatus === 1 ? 'success' : 'danger')">
              {{ row.statusName || (row.auditStatus === 0 ? '待审核' : row.auditStatus === 1 ? '通过' : '拒绝') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="浏览" min-width="70" align="center">
          <template #default="{ row }">{{ row.viewCount ?? row.view_count ?? 0 }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right" align="center">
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

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑知识' : '新增知识'" width="700px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="标题" prop="title"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="分类" prop="category">
          <el-select v-model="form.category" style="width:100%">
            <el-option label="维修手册" value="manual" />
            <el-option label="检修案例" value="case" />
            <el-option label="技术规范" value="spec" />
            <el-option label="其他" value="other" />
          </el-select>
        </el-form-item>
        <el-form-item label="设备型号"><el-input v-model="form.deviceModel" placeholder="选填" /></el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="8" placeholder="支持Markdown格式" />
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
import { searchKnowledge } from '@/api/knowledge'
import { deleteKnowledgeBase, deleteCase, createKnowledge, updateKnowledge } from '@/api/knowledgebase'

const list = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const keyword = ref('')
const auditFilter = ref('')
const dialogVisible = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formRef = ref(null)

const form = reactive({ title: '', category: '', deviceModel: '', content: '' })
const rules = { title: [{ required: true, message: '请输入标题' }], content: [{ required: true, message: '请输入内容' }] }

onMounted(() => loadData())

async function loadData() {
  loading.value = true
  try {
    const res = await searchKnowledge({ page: page.value, pageSize: pageSize.value, keyword: keyword.value })
    list.value = res.data.records
    total.value = res.data.total
  } catch {} finally { loading.value = false }
}

function openDialog(row) {
  isEdit.value = !!row; editingId.value = row?.id || null
  if (row) { form.title = row.title; form.category = row.category; form.deviceModel = row.deviceModel || ''; form.content = row.content || '' }
  else { form.title = ''; form.category = ''; form.deviceModel = ''; form.content = '' }
  dialogVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (isEdit.value) {
      await updateKnowledge(editingId.value, form)
    } else {
      await createKnowledge(form)
    }
    ElMessage.success(isEdit.value ? '知识已更新' : '知识已添加')
    dialogVisible.value = false
    loadData()
  } catch {} finally { saving.value = false }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除"${row.title}"吗？`, '警告', { type: 'warning' })
    if (row.dataType === 'case' || row.category === 'case') {
      await deleteCase(row.id)
      ElMessage.success('案例已删除')
    } else {
      await deleteKnowledgeBase(row.id)
      ElMessage.success('知识已删除')
    }
    loadData()
  } catch {}
}
</script>

<style scoped>
@import '@/styles/admin-table.css';
</style>
