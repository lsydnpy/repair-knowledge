<template>
  <div class="my-team-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>我的班组 ({{ teamMembers.length }}/5)</span>
          <el-button type="primary" size="small" :icon="Plus" @click="showAddDialog = true" :disabled="teamMembers.length >= 5">
            添加成员
          </el-button>
        </div>
      </template>

      <el-table :data="teamMembers" v-loading="loading" stripe style="width:100%">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="realName" label="姓名" min-width="120" />
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="加入时间" width="170" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="danger" size="small" @click="handleRemove(row)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!loading && teamMembers.length === 0" description="班组暂无成员" />
    </el-card>

    <!-- 添加成员对话框 -->
    <el-dialog v-model="showAddDialog" title="添加班组成员" width="600px" @close="resetSearch">
      <el-input
        v-model="searchKeyword"
        placeholder="搜索检修员（用户名/姓名）"
        clearable
        @input="handleSearch"
        style="margin-bottom: 16px"
      />
      <el-table :data="availableWorkers" v-loading="searching" stripe style="width:100%">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="realName" label="姓名" min-width="120" />
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button
              type="primary"
              size="small"
              :disabled="teamMembers.length >= 5"
              @click="handleAdd(row)"
            >添加</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!searching && availableWorkers.length === 0" description="没有可添加的检修员" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/api/request'

const teamMembers = ref([])
const loading = ref(false)
const showAddDialog = ref(false)
const availableWorkers = ref([])
const searching = ref(false)
const searchKeyword = ref('')

onMounted(() => loadTeam())

async function loadTeam() {
  loading.value = true
  try {
    const res = await request({ url: '/team/members', method: 'get' })
    teamMembers.value = res.data || []
  } catch (e) {
    console.error('Failed to load team', e)
  } finally {
    loading.value = false
  }
}

let searchTimer = null
function handleSearch() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(async () => {
    if (!searchKeyword.value) {
      availableWorkers.value = []
      return
    }
    searching.value = true
    try {
      const res = await request({
        url: '/team/available',
        method: 'get',
        params: { keyword: searchKeyword.value }
      })
      availableWorkers.value = res.data || []
    } catch (e) {
      console.error('Failed to search workers', e)
    } finally {
      searching.value = false
    }
  }, 300)
}

async function handleAdd(row) {
  try {
    await request({ url: `/team/members/${row.id}`, method: 'post' })
    ElMessage.success(`已添加 ${row.realName} 到班组`)
    showAddDialog.value = false
    loadTeam()
  } catch (e) {
    console.error('Failed to add member', e)
  }
}

async function handleRemove(row) {
  try {
    await ElMessageBox.confirm(`确定将 "${row.realName}" 移出班组吗？`, '警告', {
      confirmButtonText: '确定移除',
      type: 'warning'
    })
    await request({ url: `/team/members/${row.id}`, method: 'delete' })
    ElMessage.success(`已移除 ${row.realName}`)
    loadTeam()
  } catch {
    // cancelled or error
  }
}

function resetSearch() {
  searchKeyword.value = ''
  availableWorkers.value = []
}
</script>

<style scoped>
.my-team-page :deep(.el-card) {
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
.my-team-page :deep(.el-table) {
  --el-table-bg-color: transparent;
}
.my-team-page :deep(.el-table thead th) {
  font-size: 12px;
  color: var(--text-secondary, #64748b);
  background: rgba(0,212,255,0.02);
}
.my-team-page :deep(.el-table tbody td) {
  font-size: 13px;
  color: var(--text-color, #cbd5e1);
  border-bottom: 1px solid var(--border-color, rgba(0,212,255,0.04));
}
.my-team-page :deep(.el-dialog) {
  --el-dialog-bg-color: var(--panel-bg, rgba(10,18,30,0.98));
}
</style>
