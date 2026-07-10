<template>
  <div class="category-filter-shell">
    <el-form :model="filters" inline class="category-filter">
      <el-form-item label="设备类型" class="filter-item filter-item-device">
        <el-select
          v-model="filters.deviceType"
          placeholder="全部设备"
          clearable
          @change="emitChange"
        >
          <el-option
            v-for="d in deviceList"
            :key="d.value"
            :label="d.label"
            :value="d.value"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="分类" class="filter-item filter-item-category">
        <el-select
          v-model="filters.category"
          placeholder="全部分类"
          clearable
          @change="emitChange"
        >
          <el-option
            v-for="c in categoryList"
            :key="c.value"
            :label="c.label"
            :value="c.value"
          />
        </el-select>
      </el-form-item>

      <el-form-item class="filter-actions">
        <el-button type="primary" :icon="Search" @click="emitSearch">
          检索
        </el-button>
        <el-button :icon="Refresh" @click="handleReset">
          重置
        </el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import { getDevices, getCategories } from '@/api/knowledge'

const emit = defineEmits(['change', 'search'])

const deviceList = ref([])
const categoryList = getCategories()

onMounted(async () => {
  try {
    const res = await getDevices()
    deviceList.value = res.data || []
  } catch {
    deviceList.value = []
  }
})

const filters = reactive({
  deviceType: '',
  category: ''
})

function emitChange() {
  emit('change', { ...filters })
}

function emitSearch() {
  emit('search', { ...filters })
}

function handleReset() {
  filters.deviceType = ''
  filters.category = ''
  emitSearch()
}
</script>

<style scoped>
.category-filter-shell {
  width: 100%;
}

.category-filter {
  width: 100%;
  display: flex;
  flex-wrap: wrap;
  gap: 14px 18px;
  align-items: flex-start;
}

.category-filter :deep(.el-form-item) {
  margin-right: 0;
  margin-bottom: 0;
}

.filter-item {
  min-width: 0;
  margin-bottom: 0;
}

.filter-item-device,
.filter-item-category {
  flex: 1 1 240px;
}

.filter-actions {
  flex: 0 0 auto;
  margin-left: auto;
}

.category-filter :deep(.el-form-item__label) {
  color: #d6e6f5;
  font-weight: 600;
  font-size: 13px;
  padding-right: 10px;
  white-space: nowrap;
}

.category-filter :deep(.el-select) {
  width: 100%;
}

.category-filter :deep(.el-input__wrapper) {
  min-height: 46px;
  padding: 0 14px;
  background: rgba(8, 24, 42, 0.96);
  border: 1px solid rgba(56,189,248,0.18);
  box-shadow: 0 0 0 1px rgba(56,189,248,0.04) inset;
}

.category-filter :deep(.el-input__inner) {
  color: #eaf5ff;
  font-size: 14px;
}

.category-filter :deep(.el-input__inner::placeholder) {
  color: #7c93ad;
}

.category-filter :deep(.el-button) {
  height: 46px;
  padding: 0 18px;
}

.filter-actions :deep(.el-button + .el-button) {
  margin-left: 10px;
}

@media (max-width: 768px) {
  .filter-item-device,
  .filter-item-category,
  .filter-actions {
    flex: 1 1 100%;
  }

  .filter-actions {
    margin-left: 0;
  }

  .filter-actions :deep(.el-button + .el-button) {
    margin-left: 8px;
  }
}
</style>
