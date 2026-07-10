<template>
  <div class="search-history-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>检索历史</span>
          <el-button size="small" @click="$router.push('/knowledge/search')">返回检索</el-button>
        </div>
      </template>

      <el-table :data="records" v-loading="loading" stripe @row-click="gotoSearch">
        <el-table-column label="检索内容" min-width="300">
          <template #default="{ row }">
            <div class="history-item">
              <el-icon :size="16" color="#00d4ff"><Search /></el-icon>
              <span>{{ row.content }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="resultCount" label="结果数" width="100" align="center" />
        <el-table-column prop="createTime" label="检索时间" width="180" align="center" />
        <el-table-column label="操作" width="120" align="center">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click.stop="gotoSearch(row)">再次检索</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap" v-if="total > size">
        <el-pagination background layout="prev, pager, next" :total="total" :page-size="size" v-model:current-page="page" @current-change="loadData" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const records = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)

const mockData = [
  { id: 1, content: '压缩机轴承异响', resultCount: 5, createTime: '2026-06-18 10:30:00' },
  { id: 2, content: '电机过热怎么处理', resultCount: 3, createTime: '2026-06-18 09:15:00' },
  { id: 3, content: 'XX-2000型压缩机', resultCount: 4, createTime: '2026-06-17 16:20:00' },
  { id: 4, content: '液压系统漏油', resultCount: 2, createTime: '2026-06-17 14:00:00' },
  { id: 5, content: 'YD-500型电机维护', resultCount: 3, createTime: '2026-06-16 11:30:00' },
]

function loadData() {
  loading.value = true
  setTimeout(() => {
    records.value = mockData
    total.value = mockData.length
    loading.value = false
  }, 300)
}

function gotoSearch(row) {
  router.push({ path: '/knowledge/search', query: { q: row.content } })
}

onMounted(loadData)
</script>

<style scoped>
.search-history-page { padding: 20px; }
.history-item { display: flex; align-items: center; gap: 8px; }
.history-item span { color: var(--text-color); cursor: pointer; }
.history-item span:hover { color: #00d4ff; }
.pagination-wrap { display: flex; justify-content: center; margin-top: 20px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
</style>