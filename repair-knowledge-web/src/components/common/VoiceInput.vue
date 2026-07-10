<template>
  <div class="voice-input-overlay" v-if="visible" @click.self="handleCancel">
    <div class="voice-dialog">
      <div class="voice-status" :class="{ recording: isRecording }">
        <div class="voice-icon">
          <el-icon :size="48" color="#fff"><Microphone /></el-icon>
        </div>
        <p class="voice-text">{{ statusText }}</p>
        <p class="voice-result" v-if="resultText">{{ resultText }}</p>
      </div>
      <div class="voice-actions">
        <el-button v-if="!isRecording && !resultText" type="primary" size="large" @click="startRecord">
          开始录音
        </el-button>
        <el-button v-if="isRecording" type="danger" size="large" @click="stopRecord">
          停止录音
        </el-button>
        <el-button v-if="resultText" type="success" size="large" @click="handleConfirm">
          确认使用
        </el-button>
        <el-button v-if="resultText" size="large" @click="handleCancel">取消</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { Microphone } from '@element-plus/icons-vue'
import { startVoiceInput, stopVoiceInput } from '@/utils/speech'

const props = defineProps({ visible: { type: Boolean, default: false } })
const emit = defineEmits(['update:visible', 'result'])

const isRecording = ref(false)
const resultText = ref('')
const statusText = ref('点击"开始录音"，对着麦克风说出您要搜索的内容')

watch(() => props.visible, (val) => {
  if (val) { isRecording.value = false; resultText.value = ''; statusText.value = '点击"开始录音"，对着麦克风说出您要搜索的内容' }
})

async function startRecord() {
  isRecording.value = true
  statusText.value = '正在聆听...'
  try {
    const text = await startVoiceInput()
    resultText.value = text
    isRecording.value = false
    statusText.value = '识别完成'
  } catch (e) {
    isRecording.value = false
    statusText.value = e.message || '识别失败，请重试'
  }
}

function stopRecord() {
  isRecording.value = false
  statusText.value = '正在识别...'
  stopVoiceInput()
}

function handleConfirm() {
  // 去除标点符号，提高搜索匹配成功率
  const cleanedText = resultText.value.replace(/[，。！？、；：""''（）【】《》]/g, '').trim()
  emit('result', cleanedText)
  emit('update:visible', false)
}

function handleCancel() {
  emit('update:visible', false)
}
</script>

<style scoped>
.voice-input-overlay {
  position: fixed;
  top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0,0,0,0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
}
.voice-dialog {
  background: #fff;
  border-radius: 16px;
  padding: 40px;
  text-align: center;
  min-width: 360px;
  box-shadow: 0 8px 32px rgba(0,0,0,0.2);
}
.voice-status {
  margin-bottom: 24px;
}
.voice-icon {
  width: 96px; height: 96px;
  background: #409EFF;
  border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
  margin: 0 auto 16px;
  transition: all 0.3s;
}
.voice-status.recording .voice-icon {
  background: #F56C6C;
  animation: pulse 1s infinite;
}
@keyframes pulse {
  0% { box-shadow: 0 0 0 0 rgba(245,108,108,0.4); }
  70% { box-shadow: 0 0 0 20px rgba(245,108,108,0); }
  100% { box-shadow: 0 0 0 0 rgba(245,108,108,0); }
}
.voice-text { font-size: 16px; color: #303133; margin-bottom: 8px; }
.voice-result { font-size: 18px; color: #409EFF; font-weight: 600; padding: 8px 16px; background: #ecf5ff; border-radius: 8px; }
.voice-actions { display: flex; gap: 12px; justify-content: center; }
</style>
