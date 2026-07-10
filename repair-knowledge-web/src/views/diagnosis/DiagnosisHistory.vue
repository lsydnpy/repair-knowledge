<template>
  <div class="diagnosis-history">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>📋 诊断历史</span>
          <el-button size="small" @click="$router.push('/diagnosis')">返回诊断</el-button>
        </div>
      </template>

      <el-table :data="records" stripe v-loading="loading">
        <el-table-column prop="faultType" label="故障类型" width="150">
          <template #default="{ row }">
            <el-tag v-if="row.faultType" size="small">{{ row.faultType }}</el-tag>
            <span v-else style="color:#909399">诊断失败</span>
          </template>
        </el-table-column>
        <el-table-column prop="deviceModel" label="设备型号" width="150" />
        <el-table-column label="诊断结果" min-width="200">
          <template #default="{ row }">
            <span style="color:#94a3b8;font-size:13px">
              {{ row.diagnosisResult?.faultDescription || '暂无描述' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="诊断时间" width="180" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="viewDetail(row.id)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-if="total > pageSize"
        v-model:current-page="page" :page-size="pageSize" :total="total"
        layout="prev, pager, next" @current-change="loadData" class="mt-3" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getDiagnosisHistory } from '@/api/diagnosis'

const router = useRouter()
const records = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

onMounted(() => loadData())

async function loadData() {
  loading.value = true
  try {
    const res = await getDiagnosisHistory(page.value, pageSize.value)
    records.value = res.data.records
    total.value = res.data.total
  } catch {} finally { loading.value = false }
}

function viewDetail(id) {
  router.push({ path: '/diagnosis', query: { id }})
}
</script>

<style scoped>
.diagnosis-history { padding: 20px; max-width: 900px; margin: 0 auto; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.mt-3 { margin-top: 16px; }
</style>
