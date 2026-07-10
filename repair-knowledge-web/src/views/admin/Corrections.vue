<template>
  <div class="corrections-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>AI修正记录</span>
          <el-select v-model="sourceFilter" placeholder="来源类型" size="small" style="width:130px" clearable @change="loadData">
            <el-option label="全部" :value="''" /><el-option label="检索结果" value="0" /><el-option label="AI对话" value="1" /><el-option label="作业方案" value="2" />
          </el-select>
        </div>
      </template>

      <div v-for="item in records" :key="item.id" class="correction-card">
        <div class="corr-header">
          <el-tag size="small" effect="plain">{{ item.sourceTypeName }}</el-tag>
          <span class="corr-meta">{{ item.createByName }} · {{ item.createTime }}</span>
        </div>
        <div class="corr-compare">
          <div class="corr-original"><div class="corr-label">原始内容</div><div class="corr-text">{{ item.originalContent }}</div></div>
          <div class="corr-arrow"><el-icon color="#00d4ff"><Right /></el-icon></div>
          <div class="corr-corrected"><div class="corr-label">修正后</div><div class="corr-text" style="color:#67c23a;">{{ item.correctedContent }}</div></div>
        </div>
        <div class="corr-reason"><el-icon color="#e6a23c"><WarningFilled /></el-icon> {{ item.correctionReason }}</div>
      </div>

      <div class="pagination-wrap" v-if="total > size">
        <el-pagination background layout="prev, pager, next" :total="total" :page-size="size" v-model:current-page="page" @current-change="loadData" />
      </div>
    </el-card>
  </div>
</template>
<script setup>
import { ref, onMounted } from 'vue'
import { Right, WarningFilled } from '@element-plus/icons-vue'

const records = ref([])
const sourceFilter = ref('')
const page = ref(1); const size = ref(10); const total = ref(0)

const mockData = [
  { id: 100, sourceType: 2, sourceTypeName: '作业方案', sourceId: 1001, originalContent: '1.拆卸外壳 2.切断电源 3.更换轴承', correctedContent: '1.切断电源 2.拆卸外壳 3.更换轴承', correctionReason: '安全规范要求断电操作必须在拆卸之前执行', createByName: '管理员', createTime: '2026-06-18 15:00:00' },
  { id: 99, sourceType: 1, sourceTypeName: 'AI对话', sourceId: 56, originalContent: '使用WD-40润滑轴承即可', correctedContent: '应使用专用锂基润滑脂', correctionReason: 'WD-40不是润滑剂', createByName: '李班组长', createTime: '2026-06-17 14:30:00' },
]

function loadData() { records.value = mockData; total.value = mockData.length }
onMounted(loadData)
</script>
<style scoped>
.corrections-page { }
.card-header { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 8px; }
.correction-card { background: rgba(0,212,255,0.02); border: 1px solid rgba(0,212,255,0.08); border-radius: 8px; padding: 16px; margin-bottom: 12px; }
.corr-header { display: flex; align-items: center; gap: 8px; margin-bottom: 12px; }
.corr-meta { font-size: 12px; color: #64748b; }
.corr-compare { display: flex; gap: 12px; }
.corr-original, .corr-corrected { flex: 1; padding: 10px; border-radius: 6px; }
.corr-original { background: rgba(245,108,108,0.06); }
.corr-corrected { background: rgba(103,194,58,0.06); }
.corr-arrow { display: flex; align-items: center; }
.corr-label { font-size: 11px; font-weight: 600; color: #64748b; margin-bottom: 4px; }
.corr-text { font-size: 13px; line-height: 1.5; color: #94a3b8; }
.corr-reason { display: flex; align-items: center; gap: 4px; margin-top: 8px; font-size: 12px; color: #e6a23c; padding-top: 8px; border-top: 1px solid rgba(0,212,255,0.08); }
.pagination-wrap { display: flex; justify-content: center; margin-top: 20px; }
</style>