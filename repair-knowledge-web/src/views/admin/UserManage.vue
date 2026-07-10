<template>
  <div class="admin-list user-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>用户管理</span>
          <div class="header-right">
            <el-select v-model="roleFilter" placeholder="角色" size="small" style="width:100px" clearable @change="loadUsers">
              <el-option label="管理员" :value="0" />
              <el-option label="班组长" :value="1" />
              <el-option label="检修员" :value="2" />
            </el-select>
            <el-input v-model="keyword" placeholder="搜索用户名/昵称" size="small" style="width:200px" clearable @keyup.enter="loadUsers">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-button type="primary" size="small" @click="loadUsers">搜索</el-button>
            <el-button type="danger" size="small" @click="showCreateAdminDialog">创建管理员</el-button>
          </div>
        </div>
      </template>

      <el-table :data="users" v-loading="loading" stripe style="width:100%" fit>
        <el-table-column prop="id" label="ID" width="70" align="center" />
        <el-table-column prop="username" label="用户名" min-width="120" show-overflow-tooltip />
        <el-table-column prop="realName" label="昵称" min-width="100" show-overflow-tooltip />
        <el-table-column prop="phone" label="手机号" min-width="130" align="center" />
        <el-table-column label="角色" min-width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.role === 0 ? 'danger' : row.role === 1 ? 'warning' : 'info'" size="small">
              {{ row.role === 0 ? '管理员' : row.role === 1 ? '班组长' : '检修员' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              @change="handleStatusChange(row)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" min-width="155" align="center">
          <template #default="{ row }">
            {{ formatDateTime(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80" fixed="right" align="center">
          <template #default="{ row }">
            <el-button
              link
              type="danger"
              size="small"
              :disabled="row.role === 1"
              @click="handleDelete(row)"
            >
              注销
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize" v-model:current-page="page" @current-change="loadUsers" />
      </div>
    </el-card>

    <!-- 创建管理员对话框 -->
    <el-dialog v-model="dialogVisible" title="创建管理员" width="420px" :close-on-click-modal="false">
      <el-form ref="adminFormRef" :model="adminForm" :rules="adminRules" label-width="80px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="adminForm.username" placeholder="3~32位字母、数字或下划线" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="adminForm.password" type="password" placeholder="6~32位密码" show-password />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="adminForm.confirmPassword" type="password" placeholder="请再次输入密码" show-password />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="adminForm.nickname" placeholder="选填，默认等于用户名" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="adminForm.phone" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="handleCreateAdmin">确认创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { ElMessageBox, ElMessage } from 'element-plus'
import { getUsers, updateUserStatus, deleteUser, createAdmin } from '@/api/system'

const users = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const keyword = ref('')
const roleFilter = ref('')

// 创建管理员相关
const dialogVisible = ref(false)
const creating = ref(false)
const adminFormRef = ref(null)
const adminForm = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  nickname: '',
  phone: ''
})

const validateAdminPass = (rule, value, callback) => {
  if (value !== adminForm.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const adminRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{3,32}$/, message: '3~32位字母、数字或下划线', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度在6-32位之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateAdminPass, trigger: 'blur' }
  ],
  phone: [
    { pattern: /^$|^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ]
}

onMounted(() => loadUsers())

function formatDateTime(dt) {
  if (!dt) return ''
  return dt.replace('T', ' ').substring(0, 19)
}

async function loadUsers() {
  loading.value = true
  try {
    const res = await getUsers({ page: page.value, pageSize: pageSize.value, keyword: keyword.value, role: roleFilter.value !== '' ? roleFilter.value : undefined })
    users.value = res.data.records
    total.value = res.data.total
  } catch {} finally { loading.value = false }
}

async function handleStatusChange(row) {
  const newStatus = row.status === 1 ? 0 : 1
  try {
    await ElMessageBox.confirm(`确定${newStatus === 1 ? '启用' : '禁用'}用户"${row.nickname || row.username}"吗？`, '提示')
    await updateUserStatus(row.id, newStatus)
    row.status = newStatus
    ElMessage.success(newStatus === 1 ? '用户已启用' : '用户已禁用')
  } catch { }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定注销用户"${row.nickname || row.username}"吗？此操作不可恢复！`,
      '警告',
      { type: 'warning', confirmButtonText: '确认注销', cancelButtonText: '取消' }
    )
    await deleteUser(row.id)
    ElMessage.success('用户已注销')
    loadUsers()
  } catch { }
}

function showCreateAdminDialog() {
  dialogVisible.value = true
  adminForm.username = ''
  adminForm.password = ''
  adminForm.confirmPassword = ''
  adminForm.nickname = ''
  adminForm.phone = ''
}

async function handleCreateAdmin() {
  const valid = await adminFormRef.value.validate().catch(() => false)
  if (!valid) return

  creating.value = true
  try {
    await createAdmin({
      username: adminForm.username,
      password: adminForm.password,
      nickname: adminForm.nickname || undefined,
      phone: adminForm.phone || undefined
    })
    ElMessage.success('管理员创建成功')
    dialogVisible.value = false
    loadUsers()
  } catch (e) {
    // 错误已在 request 拦截器中提示
  } finally {
    creating.value = false
  }
}
</script>

<style scoped>
@import '@/styles/admin-table.css';
</style>
