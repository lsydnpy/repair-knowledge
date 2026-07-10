<template>
  <div class="search-bar-shell">
    <div class="search-bar-hint">
      <span class="hint-label">智能检索</span>
      <span class="hint-text">支持关键词、型号、故障现象联合查询</span>
    </div>

    <div class="search-bar">
      <el-input
        v-model="keyword"
        class="search-input"
        :placeholder="placeholder"
        :prefix-icon="Search"
        clearable
        @keyup.enter="handleSearch"
      >
        <template #append>
          <el-button
            class="voice-btn"
            :icon="Microphone"
            title="语音输入"
            @click="handleVoice"
          >
            <span class="btn-text">语音输入</span>
          </el-button>
          <el-button
            type="primary"
            :icon="Search"
            class="search-btn"
            @click="handleSearch"
          >
            <span class="btn-text">开始搜索</span>
          </el-button>
        </template>
      </el-input>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { Search, Microphone } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const props = defineProps({
  modelValue: { type: String, default: '' },
  placeholder: { type: String, default: '输入关键词或设备型号...' }
})

const emit = defineEmits(['update:modelValue', 'search', 'voice'])

// 使用 computed 实现双向绑定
const keyword = computed({
  get() {
    return props.modelValue
  },
  set(val) {
    emit('update:modelValue', val)
  }
})

function handleSearch() {
  emit('search', keyword.value)
}

function handleVoice() {
  const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition
  if (!SpeechRecognition) {
    ElMessage.warning('当前浏览器不支持语音输入，请使用Chrome或Edge')
    return
  }
  emit('voice')
}
</script>

<style scoped>
.search-bar-shell {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.search-bar-hint {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 0 6px;
}

.hint-label {
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.1em;
  color: var(--primary-blue, #67e8f9);
  text-transform: uppercase;
}

.hint-text {
  font-size: 12px;
  color: var(--text-secondary, #8a9caf);
}

.search-bar {
  display: flex;
  gap: 0;
}

.search-input {
  border-radius: 18px;
  overflow: hidden;
  width: 100%;
}

.search-input :deep(.el-input__wrapper) {
  background: var(--el-input-bg-color, rgba(8, 24, 42, 0.96));
  border: 1px solid var(--border-color, rgba(56,189,248,0.24));
  box-shadow: 0 0 0 1px var(--glow-color, rgba(56,189,248,0.05)) inset;
  padding: 0 16px;
  height: 58px;
}

.search-input :deep(.el-input__prefix) {
  color: var(--primary-blue, #67e8f9);
  margin-right: 4px;
}

.search-input :deep(.el-input__inner) {
  color: var(--text-color, #eaf5ff);
  height: 58px;
  font-size: 15px;
}

.search-input :deep(.el-input__inner::placeholder) {
  color: var(--text-secondary, #7286a0);
}

.search-input :deep(.el-input-group__append) {
  padding: 0;
  background: transparent;
  box-shadow: none;
  gap: 10px;
}

.voice-btn,
.search-btn {
  height: 58px;
  margin: 0;
  border-radius: 16px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  font-weight: 700;
  letter-spacing: 0.05em;
}

.voice-btn {
  min-width: 124px;
  border: 1px solid var(--border-color, rgba(148,163,184,0.28));
  background: var(--panel-bg, rgba(255,255,255,0.88));
  color: var(--text-color, #0f172a);
}

.voice-btn:hover {
  color: var(--text-color, #0f172a);
  background: var(--panel-bg, rgba(255,255,255,0.98));
  border-color: var(--border-color, rgba(148,163,184,0.40));
}

.search-btn {
  min-width: 156px;
  padding: 0 24px;
  background: linear-gradient(135deg, #7dd3fc 0%, #38bdf8 45%, #2563eb 100%);
  border: 1px solid rgba(186,230,253,0.42);
  box-shadow: 0 0 24px var(--glow-color, rgba(56,189,248,0.24));
  color: #ffffff !important;
}

.search-btn:hover {
  color: #ffffff;
}

.search-btn :deep(.el-icon),
.voice-btn :deep(.el-icon) {
  color: inherit;
}

.btn-text {
  display: inline-block;
  line-height: 1;
  color: inherit;
  text-shadow: 0 1px 2px rgba(2, 6, 23, 0.35);
}

</style>
