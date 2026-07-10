<template>
  <div class="ai-chat">
    <div class="chat-container">
      <!-- 顶部标题区 -->
      <div class="chat-header">
        <div class="header-left">
          <div class="header-icon">
            <svg width="28" height="28" viewBox="0 0 28 28" fill="none">
              <rect x="4" y="8" width="20" height="14" rx="3" stroke="url(#robotGradient)" stroke-width="2" fill="none"/>
              <circle cx="10" cy="15" r="2" fill="url(#robotGradient)"/>
              <circle cx="18" cy="15" r="2" fill="url(#robotGradient)"/>
              <path d="M10 20 Q14 23 18 20" stroke="url(#robotGradient)" stroke-width="1.5" fill="none" stroke-linecap="round"/>
              <path d="M10 8 V5 M18 8 V5" stroke="url(#robotGradient)" stroke-width="2" stroke-linecap="round"/>
              <circle cx="10" cy="4" r="1.5" fill="url(#robotGradient)"/>
              <circle cx="18" cy="4" r="1.5" fill="url(#robotGradient)"/>
              <defs>
                <linearGradient id="robotGradient" x1="4" y1="4" x2="24" y2="24">
                  <stop offset="0%" stop-color="#38bdf8"/>
                  <stop offset="100%" stop-color="#818cf8"/>
                </linearGradient>
              </defs>
            </svg>
          </div>
          <div class="header-text">
            <h2>AI 检修助手</h2>
            <p class="chat-subtitle">描述摩托车故障，获取标准化检修方案</p>
          </div>
        </div>
      </div>

      <!-- 聊天消息区 -->
      <div class="chat-messages" ref="messagesRef">
        <!-- 空白状态 - 插画 + 快捷提问 -->
        <div v-if="messages.length === 0" class="chat-empty">
          <div class="empty-illustration">
            <!-- 火花塞图标 -->
            <div class="illust-spark">
              <svg width="48" height="64" viewBox="0 0 48 64" fill="none">
                <rect x="16" y="4" width="16" height="20" rx="3" stroke="var(--illust-stroke, #94a3b8)" stroke-width="2" fill="var(--illust-fill, rgba(148,163,184,0.1))"/>
                <path d="M24 24 L24 36" stroke="var(--illust-stroke, #94a3b8)" stroke-width="2"/>
                <path d="M16 36 L24 52 L32 36" stroke="var(--illust-stroke, #94a3b8)" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"/>
                <circle cx="24" cy="56" r="2" fill="var(--illust-stroke, #94a3b8)"/>
              </svg>
            </div>
            <!-- 工具箱图标 -->
            <div class="illust-toolbox">
              <svg width="80" height="60" viewBox="0 0 80 60" fill="none">
                <rect x="8" y="20" width="64" height="35" rx="4" stroke="var(--illust-stroke, #94a3b8)" stroke-width="2" fill="var(--illust-fill, rgba(148,163,184,0.1))"/>
                <rect x="4" y="14" width="72" height="10" rx="3" stroke="var(--illust-stroke, #94a3b8)" stroke-width="2" fill="var(--illust-fill, rgba(148,163,184,0.05))"/>
                <path d="M30 14 V8 Q40 2 50 8 V14" stroke="var(--illust-stroke, #94a3b8)" stroke-width="2" fill="none" stroke-linecap="round"/>
                <line x1="20" y1="32" x2="36" y2="32" stroke="var(--illust-stroke, #94a3b8)" stroke-width="2" stroke-linecap="round"/>
                <line x1="20" y1="40" x2="32" y2="40" stroke="var(--illust-stroke, #94a3b8)" stroke-width="2" stroke-linecap="round"/>
                <circle cx="56" cy="36" r="8" stroke="var(--illust-stroke, #94a3b8)" stroke-width="2" fill="none"/>
                <line x1="56" y1="30" x2="56" y2="42" stroke="var(--illust-stroke, #94a3b8)" stroke-width="2" stroke-linecap="round"/>
                <line x1="50" y1="36" x2="62" y2="36" stroke="var(--illust-stroke, #94a3b8)" stroke-width="2" stroke-linecap="round"/>
              </svg>
            </div>
          </div>
          <p class="empty-title">描述您的设备故障，获取专业检修方案</p>
          <div class="quick-questions">
            <button v-for="q in quickQuestions" :key="q" class="quick-btn" @click="sendMessage(q)">
              <el-icon><ChatDotRound /></el-icon>
              {{ q }}
            </button>
          </div>
        </div>

        <!-- 消息列表 -->
        <div v-for="(msg, index) in messages" :key="index" class="message" :class="msg.role">
          <div class="message-avatar">
            <div v-if="msg.role === 'ai'" class="avatar-ai">
              <svg width="20" height="20" viewBox="0 0 20 20" fill="none">
                <rect x="2" y="5" width="16" height="10" rx="2" stroke="#fff" stroke-width="1.5" fill="none"/>
                <circle cx="7" cy="10" r="1.5" fill="#fff"/>
                <circle cx="13" cy="10" r="1.5" fill="#fff"/>
                <path d="M7 14 Q10 16 13 14" stroke="#fff" stroke-width="1" fill="none"/>
              </svg>
            </div>
            <el-avatar v-else :size="36" :icon="UserFilled" />
          </div>
          <div class="message-content">
            <div class="message-bubble" v-html="renderMarkdown(msg.content)" />
            <div class="message-time">{{ msg.time }}</div>
          </div>
        </div>

        <!-- 加载中 -->
        <div v-if="loading" class="message ai">
          <div class="message-avatar">
            <div class="avatar-ai">
              <svg width="20" height="20" viewBox="0 0 20 20" fill="none">
                <rect x="2" y="5" width="16" height="10" rx="2" stroke="#fff" stroke-width="1.5" fill="none"/>
                <circle cx="7" cy="10" r="1.5" fill="#fff"/>
                <circle cx="13" cy="10" r="1.5" fill="#fff"/>
              </svg>
            </div>
          </div>
          <div class="message-content">
            <div class="message-bubble typing">
              <span class="dot"></span>
              <span class="dot"></span>
              <span class="dot"></span>
            </div>
          </div>
        </div>
      </div>

      <!-- 底部输入栏 -->
      <div class="chat-input">
        <el-input v-model="inputText" type="textarea" :rows="2" placeholder="描述您的设备故障，例如：空压机排气温度过高怎么办？" :disabled="loading" @keyup.enter="handleKeyEnter" />
        <div class="input-actions">
          <el-button class="mic-btn" :icon="Microphone" circle @click="showVoice = true" :disabled="loading" />
          <el-button class="send-btn" type="primary" :icon="Promotion" :loading="loading" @click="sendMessage()">
            发送
          </el-button>
        </div>
      </div>
    </div>

    <VoiceInput v-model:visible="showVoice" @result="handleVoiceResult" />
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted } from 'vue'
import { UserFilled, Promotion, Microphone, ChatDotRound } from '@element-plus/icons-vue'
import { chatAiSSE } from '@/api/ai'
import VoiceInput from '@/components/common/VoiceInput.vue'
import { marked } from 'marked'
import DOMPurify from 'dompurify'

const messages = ref([])
const inputText = ref('')
const loading = ref(false)
const showVoice = ref(false)
const messagesRef = ref(null)

const quickQuestions = [
  '火花塞间隙标准是多少？',
  '发动机怎么拆卸？',
  '机油泵怎么检查？',
  '气门间隙如何调整？'
]

onMounted(() => {
  // 空白状态不显示初始消息
})

async function sendMessage(text) {
  const content = text || inputText.value
  if (!content.trim() || loading.value) return

  inputText.value = ''
  messages.value.push({ role: 'user', content: content.trim(), time: getTime() })
  scrollToBottom()

  loading.value = true
  
  const aiMessage = { role: 'ai', content: '', time: getTime() }
  messages.value.push(aiMessage)

  try {
    await chatAiSSE(content.trim(), {
      onDelta: (chunk) => {
        aiMessage.content += chunk
        scrollToBottom()
      },
      onError: (msg) => {
        aiMessage.content += '\n\n[服务器错误：' + msg + ']'
        scrollToBottom()
      },
      onEnd: () => {
        if (!aiMessage.content) {
          aiMessage.content = '暂无回答'
        }
        scrollToBottom()
      }
    })
  } catch (err) {
    console.error(err)
    if (!aiMessage.content) {
      aiMessage.content = '服务暂时不可用，请检查网络或联系管理员。'
    } else {
      aiMessage.content += '\n\n[网络连接已断开]'
    }
  } finally {
    loading.value = false
    scrollToBottom()
  }
}

function handleKeyEnter(e) {
  if (!e.shiftKey) { e.preventDefault(); sendMessage() }
}

function handleVoiceResult(text) {
  inputText.value = text
  sendMessage(text)
}

function renderMarkdown(text) {
  if (!text) return ''
  try {
    return DOMPurify.sanitize(marked(text))
  } catch {
    return DOMPurify.sanitize(text)
  }
}

function getTime() {
  const now = new Date()
  return `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
}

function scrollToBottom() {
  nextTick(() => { if (messagesRef.value) messagesRef.value.scrollTop = messagesRef.value.scrollHeight })
}
</script>

<style scoped>
.ai-chat {
  width: 100%;
  height: calc(100vh - 140px);
  display: flex;
  flex-direction: column;
}

.chat-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: var(--chat-bg, #f5f7fa);
  border: 1px solid var(--border-color, #e2e8f0);
  border-radius: 16px;
  box-shadow: 0 4px 20px var(--chat-shadow, rgba(0, 0, 0, 0.06));
  overflow: hidden;
}

/* 顶部标题区 */
.chat-header {
  padding: 16px 24px;
  border-bottom: 1px solid var(--border-color, #e2e8f0);
  background: var(--header-bg, #fff);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: linear-gradient(135deg, rgba(56, 189, 248, 0.12), rgba(129, 140, 248, 0.12));
  display: flex;
  align-items: center;
  justify-content: center;
}

.header-text h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: var(--heading-color, #1f2329);
}

.chat-subtitle {
  margin: 2px 0 0;
  font-size: 13px;
  color: var(--text-secondary, #6e7885);
}

/* 聊天消息区 */
.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* 空白状态 */
.chat-empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
}

.empty-illustration {
  position: relative;
  width: 160px;
  height: 100px;
  margin-bottom: 24px;
}

.illust-spark {
  position: absolute;
  right: 10px;
  top: 0;
  animation: float 3s ease-in-out infinite;
}

.illust-toolbox {
  position: absolute;
  left: 0;
  top: 20px;
  animation: float 3s ease-in-out infinite 0.5s;
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-6px); }
}

.empty-title {
  font-size: 15px;
  color: var(--text-secondary, #64748b);
  margin: 0 0 24px;
  text-align: center;
}

.quick-questions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
  max-width: 500px;
}

.quick-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 10px 16px;
  border-radius: 10px;
  border: 1px solid var(--btn-border, #e2e8f0);
  background: var(--btn-bg, #fff);
  color: var(--text-color, #374151);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
  box-shadow: 0 2px 6px var(--btn-shadow, rgba(0, 0, 0, 0.04));
}

.quick-btn:hover {
  border-color: #38bdf8;
  background: rgba(56, 189, 248, 0.08);
  color: #0284c7;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(56, 189, 248, 0.15);
}

/* 消息样式 */
.message {
  display: flex;
  gap: 12px;
  max-width: 80%;
}

.message.user {
  align-self: flex-end;
  flex-direction: row-reverse;
}

.message-avatar {
  flex-shrink: 0;
}

.avatar-ai {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: linear-gradient(135deg, #38bdf8, #818cf8);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 8px rgba(56, 189, 248, 0.3);
}

.message-content {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.message-bubble {
  padding: 14px 18px;
  border-radius: 16px;
  font-size: 14px;
  line-height: 1.7;
  word-break: break-word;
  box-shadow: 0 2px 8px var(--bubble-shadow, rgba(0, 0, 0, 0.06));
}

.message.user .message-bubble {
  background: linear-gradient(135deg, #1890ff, #096dd9);
  color: #fff;
  border-bottom-right-radius: 4px;
  box-shadow: 0 4px 12px rgba(24, 144, 255, 0.3);
}

.message.ai .message-bubble {
  background: var(--ai-bubble-bg, #f0f4f8);
  color: var(--text-color, #2c3e50);
  border-bottom-left-radius: 4px;
  border: 1px solid var(--ai-bubble-border, #d9e2ec);
}

.message-time {
  font-size: 11px;
  color: var(--time-color, #94a3b8);
  margin-top: 2px;
}

.message.user .message-time {
  text-align: right;
}

/* 打字动画 */
.typing {
  min-width: 60px;
  display: flex;
  gap: 4px;
  align-items: center;
  justify-content: center;
  padding: 14px 20px;
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #38bdf8;
  animation: bounce 1.4s infinite ease-in-out;
}

.dot:nth-child(1) { animation-delay: 0s; }
.dot:nth-child(2) { animation-delay: 0.2s; }
.dot:nth-child(3) { animation-delay: 0.4s; }

@keyframes bounce {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.4; }
  40% { transform: scale(1); opacity: 1; }
}

/* 底部输入栏 */
.chat-input {
  padding: 16px 24px;
  border-top: 1px solid var(--border-color, #e2e8f0);
  background: var(--input-bg, #fff);
}

.input-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
}

.mic-btn {
  background: var(--mic-bg, #f1f5f9);
  border-color: var(--mic-border, #e2e8f0);
  color: var(--text-secondary, #64748b);
}

.mic-btn:hover {
  background: #e2e8f0;
  color: #334155;
}

.send-btn {
  padding: 10px 24px;
  border-radius: 10px;
  background: linear-gradient(135deg, #38bdf8, #818cf8);
  border: none;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(56, 189, 248, 0.35);
}

.send-btn:hover {
  box-shadow: 0 6px 20px rgba(56, 189, 248, 0.5);
  transform: translateY(-1px);
}

/* Markdown图片样式 */
.message-bubble :deep(img) {
  max-width: 100%;
  height: auto;
  max-height: 300px;
  border-radius: 8px;
  margin: 12px 0;
  cursor: pointer;
  transition: transform 0.2s;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.message-bubble :deep(img):hover {
  transform: scale(1.02);
}

/* ========== 浅色主题 ========== */
:root .ai-chat {
  --chat-bg: #f5f7fa;
  --header-bg: #fff;
  --heading-color: #1f2329;
  --text-secondary: #6e7885;
  --text-color: #2c3e50;
  --border-color: #e2e8f0;
  --chat-shadow: rgba(0, 0, 0, 0.06);
  --ai-bubble-bg: #f0f4f8;
  --ai-bubble-border: #d9e2ec;
  --bubble-shadow: rgba(0, 0, 0, 0.06);
  --time-color: #94a3b8;
  --btn-bg: #fff;
  --btn-border: #e2e8f0;
  --btn-shadow: rgba(0, 0, 0, 0.04);
  --input-bg: #fff;
  --mic-bg: #f1f5f9;
  --mic-border: #e2e8f0;
  --illust-stroke: #94a3b8;
  --illust-fill: rgba(148, 163, 184, 0.1);
}

/* ========== 深色主题 ========== */
:root.dark .ai-chat,
.dark .ai-chat {
  --chat-bg: linear-gradient(180deg, #0f1419 0%, #1a2332 100%);
  --header-bg: rgba(30, 42, 56, 0.85);
  --heading-color: #e8f3ff;
  --text-secondary: #8fa4b8;
  --text-color: #e8e8e8;
  --border-color: rgba(56, 189, 248, 0.15);
  --chat-shadow: rgba(0, 0, 0, 0.3);
  --ai-bubble-bg: rgba(32, 52, 68, 0.75);
  --ai-bubble-border: rgba(56, 189, 248, 0.2);
  --bubble-shadow: rgba(0, 0, 0, 0.2);
  --time-color: #6b8299;
  --btn-bg: rgba(51, 65, 85, 0.5);
  --btn-border: rgba(71, 85, 105, 0.4);
  --btn-shadow: rgba(0, 0, 0, 0.2);
  --input-bg: rgba(30, 42, 56, 0.85);
  --mic-bg: rgba(51, 65, 85, 0.4);
  --mic-border: rgba(71, 85, 105, 0.3);
  --illust-stroke: #64748b;
  --illust-fill: rgba(100, 116, 139, 0.15);
}

.dark .chat-container {
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.4);
  border-color: rgba(56, 189, 248, 0.12);
}

.dark .chat-header {
  border-bottom-color: rgba(56, 189, 248, 0.1);
  background: rgba(30, 42, 56, 0.85);
}

.dark .chat-input {
  border-top-color: rgba(56, 189, 248, 0.1);
  background: rgba(30, 42, 56, 0.85);
}

.dark .quick-btn {
  background: rgba(51, 65, 85, 0.5);
  border-color: rgba(71, 85, 105, 0.4);
  color: #e2e8f0;
}

.dark .quick-btn:hover {
  background: rgba(56, 189, 248, 0.15);
  border-color: rgba(56, 189, 248, 0.4);
  color: #38bdf8;
}

.dark .message.user .message-bubble {
  background: linear-gradient(135deg, #1890ff, #096dd9);
}

.dark .avatar-ai {
  box-shadow: 0 2px 10px rgba(56, 189, 248, 0.4);
}

.dark :deep(.el-textarea__inner) {
  background: rgba(30, 42, 56, 0.85) !important;
  border-color: rgba(56, 189, 248, 0.2) !important;
  color: #e2e8f0 !important;
}

.dark :deep(.el-textarea__inner::placeholder) {
  color: #6b8299 !important;
}
</style>
