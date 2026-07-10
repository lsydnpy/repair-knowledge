<template>
  <div class="knowledge-search">
    <div class="search-section">
      <SearchBar
        v-model="keyword"
        :placeholder="'输入关键词、设备型号或故障现象...'"
        @search="handleSearch"
        @voice="showVoice = true"
      />
      <div class="search-tips">
        支持关键词、设备型号、故障现象、部件名称等联合检索
      </div>
      <VoiceInput v-model:visible="showVoice" @result="handleVoiceResult" />
    </div>

    <div class="filter-section">
      <CategoryFilter
        ref="filterRef"
        @search="handleFilterSearch"
      />
    </div>

    <div class="result-section">
      <div class="result-header">
        <span class="result-count" v-if="total > 0">
          共找到 <strong>{{ total }}</strong> 条结果
        </span>
        <span class="result-count" v-else>
          {{ searched ? '未找到匹配结果' : '请输入关键词或选择条件后开始检索' }}
        </span>
      </div>

      <ResultList
        :records="records"
        :total="total"
        :page="searchForm.page"
        :pageSize="searchForm.pageSize"
        :loading="loading"
        @pageChange="handlePageChange"
        @download="handleDownload"
      />
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import SearchBar from '@/components/knowledge/SearchBar.vue'
import CategoryFilter from '@/components/knowledge/CategoryFilter.vue'
import ResultList from '@/components/knowledge/ResultList.vue'
import VoiceInput from '@/components/common/VoiceInput.vue'
import { searchKnowledge } from '@/api/knowledge'

const route = useRoute()
const filterRef = ref(null)
const showVoice = ref(false)
const records = ref([])
const total = ref(0)
const loading = ref(false)
const searched = ref(false)

const keyword = ref('')
const searchForm = reactive({
  deviceType: '',
  category: '',
  page: 1,
  pageSize: 10
})

onMounted(() => {
  if (route.query.keyword) {
    keyword.value = route.query.keyword
  }
  doSearch()
})

async function doSearch() {
  loading.value = true
  searched.value = true
  try {
    const res = await searchKnowledge({
      keyword: keyword.value,
      deviceType: searchForm.deviceType,
      category: searchForm.category,
      page: searchForm.page,
      pageSize: searchForm.pageSize
    })
    records.value = res.data.records
    total.value = res.data.total
    // 调试：打印第一个记录的files字段
    if (res.data.records && res.data.records.length > 0) {
      console.log('第一条记录:', res.data.records[0])
      console.log('第一条记录的files:', res.data.records[0].files)
    }
  } catch {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch(kw) {
  keyword.value = kw
  searchForm.page = 1
  doSearch()
}

function handleFilterSearch(filters) {
  searchForm.deviceType = filters.deviceType
  searchForm.category = filters.category
  searchForm.page = 1
  doSearch()
}

function handlePageChange(page) {
  searchForm.page = page
  doSearch()
}

function handleDownload(item) {
}

async function handleVoiceResult(text) {
  // 去除标点符号，提高搜索匹配成功率
  const cleanedText = text.replace(/[，。！？、；：""''（）【】《》]/g, '').trim()
  keyword.value = cleanedText
  searchForm.page = 1
  // 等待 DOM 更新后再执行搜索
  await nextTick()
  doSearch()
}
</script>

<style scoped>
.knowledge-search {
  padding: 0 0 32px;
}

.search-section {
  margin-bottom: 16px;
  padding: 18px 20px 16px;
  border-radius: 20px;
  background: linear-gradient(180deg, var(--panel-bg, rgba(8, 20, 36, 0.96)), var(--panel-bg, rgba(6, 17, 31, 0.98)));
  border: 1px solid var(--border-color, rgba(56,189,248,0.14));
  box-shadow: 0 18px 36px rgba(0,0,0,0.18);
}

.search-tips {
  margin-top: 10px;
  font-size: 12px;
  color: var(--text-secondary, #8a9caf);
  text-align: center;
}

.filter-section {
  margin-bottom: 20px;
  background: linear-gradient(180deg, var(--panel-bg, rgba(8, 20, 36, 0.96)), var(--panel-bg, rgba(6, 17, 31, 0.98)));
  padding: 16px 20px;
  border-radius: 18px;
  border: 1px solid var(--border-color, rgba(56,189,248,0.14));
  box-shadow: 0 18px 36px rgba(0,0,0,0.18);
}

.result-header {
  margin-bottom: 16px;
  font-size: 14px;
  color: var(--text-secondary, #8b9eb8);
}

.result-header strong {
  color: var(--primary-blue, #38bdf8);
}

@media (max-width: 768px) {
  .search-section,
  .filter-section {
    padding: 14px;
    border-radius: 16px;
  }
}
</style>
