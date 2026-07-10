<template>
  <div class="dashboard-shell">
    <div class="dashboard-grid"></div>
    <div class="dashboard-glow dashboard-glow-left"></div>
    <div class="dashboard-glow dashboard-glow-right"></div>

    <div class="dashboard">
      <div class="hero-section">
        <div class="hero-badge">
          <span class="hero-badge-dot"></span>
          AI 驱动 · 多模态设备知识平台
        </div>
        <div class="hero-title">
          <h1>设备检修知识检索系统</h1>
          <p>基于多模态大模型的设备检修智能辅助工具</p>
        </div>

        <div class="hero-search">
          <SearchBar
            v-model="keyword"
            placeholder="请输入关键词或设备型号，如：排气温度过高、LG-75A..."
            @search="handleSearch"
            @voice="showVoice = true"
          />
          <VoiceInput v-model:visible="showVoice" @result="handleVoiceResult" />
          <div class="hot-keywords" v-if="hotKeywords.length > 0">
            <span class="hot-label">热门搜索：</span>
            <span
              class="hot-tag"
              v-for="item in hotKeywords"
              :key="item.keyword"
              @click="clickHot(item.keyword)"
            >
              {{ item.keyword }}
            </span>
          </div>
        </div>
      </div>

      <div class="quick-entry">
        <el-row :gutter="18">
          <el-col :xs="24" :sm="12" :lg="6">
            <el-card shadow="never" class="entry-card" @click="$router.push('/knowledge/search')">
              <div class="entry-icon entry-icon-blue">
                <el-icon :size="30" color="#67d8ff"><Search /></el-icon>
              </div>
              <div class="entry-info">
                <h3>知识检索</h3>
                <p>多模态检索设备资料</p>
              </div>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="12" :lg="6">
            <el-card shadow="never" class="entry-card" @click="$router.push('/workflow/process')">
              <div class="entry-icon entry-icon-green">
                <el-icon :size="30" color="#7ee6b5"><List /></el-icon>
              </div>
              <div class="entry-info">
                <h3>标准化作业</h3>
                <p>规范化检修操作流程</p>
              </div>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="12" :lg="6">
            <el-card shadow="never" class="entry-card" @click="$router.push('/diagnosis')">
              <div class="entry-icon entry-icon-cyan">
                <el-icon :size="30" color="#67d8ff"><Camera /></el-icon>
              </div>
              <div class="entry-info">
                <h3>拍照识故障</h3>
                <p>拍照上传，AI 诊断故障</p>
              </div>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="12" :lg="6">
            <el-card shadow="never" class="entry-card" @click="$router.push('/workflow/record')">
              <div class="entry-icon entry-icon-purple">
                <el-icon :size="30" color="#c9a4ff"><Document /></el-icon>
              </div>
              <div class="entry-info">
                <h3>我的记录</h3>
                <p>查看检修历史记录</p>
              </div>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="12" :lg="6" v-if="userStore.canAudit">
            <el-card shadow="never" class="entry-card" @click="$router.push('/knowledgebase/upload')">
              <div class="entry-icon entry-icon-orange">
                <el-icon :size="30" color="#ffbf6b"><Upload /></el-icon>
              </div>
              <div class="entry-info">
                <h3>上传案例</h3>
                <p>沉淀检修经验知识</p>
              </div>
            </el-card>
          </el-col>
        </el-row>
      </div>

      <div class="latest-section">
        <div class="section-header">
          <h2>最新知识</h2>
          <el-button type="primary" @click="$router.push('/knowledge/search')">
            查看全部 <el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>

        <el-row :gutter="20" v-if="latestList.length > 0">
          <el-col :xs="24" :md="12" v-for="item in latestList" :key="item.id + '-' + (item.dataType || 'knowledge')" class="latest-col">
            <div class="latest-card" @click="goLatestDetail(item)">
              <!-- 左侧主题色条 -->
              <div class="card-accent" :style="{ background: `linear-gradient(180deg, ${getCardColor(item.deviceModel)[0]}, ${getCardColor(item.deviceModel)[1]})` }"></div>

              <div class="card-body">
                <!-- 顶部区域：标签 + 图标 -->
                <div class="card-header">
                  <div class="card-tags">
                    <span class="card-tag tag-case">案例</span>
                    <span class="card-tag tag-hot" v-if="item.viewCount > 100">热门</span>
                  </div>
                  <div class="card-icon" :style="{ background: `linear-gradient(135deg, ${getCardColor(item.deviceModel)[0]}22, ${getCardColor(item.deviceModel)[1]}22)`, color: getCardColor(item.deviceModel)[0] }">
                    <el-icon :size="20"><component :is="getDeviceIcon(item.deviceModel)" /></el-icon>
                  </div>
                </div>

                <!-- 标题区域 -->
                <h4 class="card-title">{{ item.title }}</h4>

                <!-- 摘要 -->
                <p class="card-summary" v-if="item.description || item.content">
                  {{ (item.description || item.content).slice(0, 56) }}...
                </p>
                <div v-else class="card-summary-spacer"></div>

                <!-- 底部信息区域 -->
                <div class="card-footer">
                  <div class="footer-info">
                    <span class="info-item">
                      <el-icon :size="12"><Monitor /></el-icon>
                      {{ item.deviceModel || '通用设备' }}
                    </span>
                    <span class="info-item">
                      <el-icon :size="12"><Clock /></el-icon>
                      {{ formatDate(item.createTime) }}
                    </span>
                  </div>
                  <div class="footer-stats">
                    <span class="stat-item">
                      <el-icon :size="12"><View /></el-icon>
                      {{ item.viewCount || 0 }}
                    </span>
                  </div>
                </div>
              </div>
            </div>
          </el-col>
        </el-row>

        <el-skeleton :rows="3" animated v-else />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Monitor, View, Search, List, Upload, Document, Clock, Cpu, Setting, Van, Tools, SwitchButton, DataLine, Camera } from '@element-plus/icons-vue'
import SearchBar from '@/components/knowledge/SearchBar.vue'
import VoiceInput from '@/components/common/VoiceInput.vue'
import { getHotKeywords, searchKnowledge } from '@/api/knowledge'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const keyword = ref('')
const showVoice = ref(false)

// 根据设备类型返回图标
function getDeviceIcon(deviceModel) {
  if (!deviceModel) return Monitor
  const model = deviceModel.toLowerCase()
  if (model.includes('发动机') || model.includes('motor') || model.includes('电机')) return Cpu
  if (model.includes('火花塞') || model.includes('spark') || model.includes('阀') || model.includes('控制')) return Setting
  if (model.includes('泵') || model.includes('输送') || model.includes('传送')) return Van
  if (model.includes('压缩机') || model.includes('减速机') || model.includes('轴承')) return Tools
  if (model.includes('变压器') || model.includes('换热') || model.includes('器')) return SwitchButton
  if (model.includes('数据') || model.includes('分析')) return DataLine
  return Monitor
}

// 根据设备类型返回卡片主题色
function getCardColor(deviceModel) {
  if (!deviceModel) return ['#38bdf8', '#06b6d4']
  const model = deviceModel.toLowerCase()
  if (model.includes('发动机') || model.includes('motor') || model.includes('电机')) return ['#a78bfa', '#818cf8']
  if (model.includes('火花塞') || model.includes('阀') || model.includes('控制')) return ['#fbbf24', '#f59e0b']
  if (model.includes('泵') || model.includes('输送') || model.includes('传送')) return ['#34d399', '#10b981']
  if (model.includes('压缩机') || model.includes('减速机') || model.includes('轴承')) return ['#f87171', '#ef4444']
  if (model.includes('变压器') || model.includes('换热')) return ['#22d3ee', '#06b6d4']
  return ['#38bdf8', '#06b6d4']
}

// 格式化日期
function formatDate(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${month}-${day}`
}
const hotKeywords = ref([])
const latestList = ref([])

onMounted(async () => {
  try {
    const res = await getHotKeywords()
    hotKeywords.value = res.data
  } catch {}
  try {
    const res = await searchKnowledge({ page: 1, pageSize: 6 })
    latestList.value = res.data.records
  } catch {}
})

function handleSearch(kw) {
  if (kw.trim()) {
    router.push({ path: '/knowledge/search', query: { keyword: kw } })
  }
}

function handleVoice() {
}

function handleVoiceResult(text) {
  keyword.value = text
  handleSearch(text)
}

function clickHot(kw) {
  keyword.value = kw
  handleSearch(kw)
}

function goLatestDetail(item) {
  if (item.dataType === 'case') {
    router.push(`/knowledgebase/case/${item.id}`)
  } else {
    router.push(`/knowledge/detail/${item.id}`)
  }
}
</script>

<style scoped>
.dashboard-shell {
  position: relative;
  min-height: calc(100vh - 64px);
  overflow: hidden;
  background:
    radial-gradient(circle at top, var(--glow-color, rgba(56,189,248,0.08)), transparent 26%),
    linear-gradient(180deg, var(--bg-color, #04111f) 0%, var(--bg-color, #05101c) 48%, var(--bg-color, #030b16) 100%);
}

.dashboard-shell :deep(.el-card) {
  --el-card-border-color: transparent;
  border: none;
  background: transparent;
}

.dashboard-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(var(--glow-color, rgba(56,189,248,0.05)) 1px, transparent 1px),
    linear-gradient(90deg, var(--glow-color, rgba(56,189,248,0.05)) 1px, transparent 1px);
  background-size: 56px 56px;
  opacity: 0.35;
  pointer-events: none;
}

.dashboard-glow {
  position: absolute;
  width: 520px;
  height: 520px;
  border-radius: 50%;
  filter: blur(60px);
  opacity: 0.16;
  pointer-events: none;
}

.dashboard-glow-left {
  left: -220px;
  top: 60px;
  background: var(--primary-blue, rgba(14,165,233,0.85));
}

.dashboard-glow-right {
  right: -240px;
  top: 240px;
  background: rgba(59,130,246,0.75);
}

.dashboard {
  position: relative;
  z-index: 1;
  max-width: 1480px;
  margin: 0 auto;
  padding: 18px 28px 34px;
}

.hero-section {
  text-align: center;
  padding: 44px 0 34px;
}

.hero-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 7px 14px;
  border-radius: 999px;
  color: var(--primary-blue, #8edcff);
  background: var(--panel-bg, rgba(8, 30, 52, 0.72));
  border: 1px solid var(--border-color, rgba(56,189,248,0.22));
  box-shadow: 0 0 18px var(--glow-color, rgba(14,165,233,0.08));
  font-size: 12px;
  letter-spacing: 0.03em;
}

.hero-badge-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--primary-blue, #38bdf8);
  box-shadow: 0 0 12px var(--primary-blue, #38bdf8);
}

.hero-title h1 {
  font-size: 34px;
  font-weight: 800;
  letter-spacing: 0.02em;
  color: var(--text-color, #f5fbff);
  margin: 18px 0 10px;
  text-shadow: 0 0 24px var(--glow-color, rgba(56,189,248,0.10));
}

.hero-title p {
  font-size: 14px;
  color: var(--text-secondary, #8b9eb8);
  margin-bottom: 26px;
}

.hero-search {
  max-width: 820px;
  margin: 0 auto;
}

.hot-keywords {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 16px;
  font-size: 13px;
  flex-wrap: wrap;
  justify-content: center;
}

.hot-label {
  color: #fbbf24;
  white-space: nowrap;
}

.hot-tag {
  color: var(--text-color, #d7ecff);
  cursor: pointer;
  padding: 6px 12px;
  border-radius: 999px;
  background: var(--panel-bg, rgba(11, 28, 48, 0.9));
  border: 1px solid var(--border-color, rgba(56,189,248,0.16));
  transition: all 0.2s ease;
}

.hot-tag:hover {
  background: var(--el-table-row-hover-bg-color, rgba(14,165,233,0.18));
  border-color: var(--border-color, rgba(56,189,248,0.36));
  transform: translateY(-1px);
}

.quick-entry {
  margin: 26px 0 32px;
}

.entry-card {
  cursor: pointer;
  text-align: center;
  border: none;
  border-radius: 18px;
  background: linear-gradient(180deg, var(--panel-bg, rgba(8, 23, 39, 0.95)), var(--panel-bg, rgba(7, 18, 32, 0.98)));
  box-shadow: 0 18px 40px rgba(0,0,0,0.26);
  transition: transform 0.2s ease, box-shadow 0.2s ease, filter 0.2s ease;
}

.entry-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 22px 48px rgba(0,0,0,0.34), 0 0 24px var(--glow-color, rgba(14,165,233,0.08));
}

.entry-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 72px;
  height: 72px;
  border-radius: 18px;
  margin: 8px 0 14px;
  border: 1px solid var(--border-color, rgba(125,211,252,0.15));
}
.entry-icon-blue { background: linear-gradient(135deg, rgba(14,165,233,0.14), rgba(14,165,233,0.04)); }
.entry-icon-cyan { background: linear-gradient(135deg, rgba(6,182,212,0.14), rgba(6,182,212,0.04)); }
.entry-icon-green { background: linear-gradient(135deg, rgba(34,197,94,0.14), rgba(34,197,94,0.04)); }
.entry-icon-orange { background: linear-gradient(135deg, rgba(245,158,11,0.14), rgba(245,158,11,0.04)); }
.entry-icon-purple { background: linear-gradient(135deg, rgba(168,85,247,0.14), rgba(168,85,247,0.04)); }

.entry-info h3 {
  font-size: 16px;
  color: var(--text-color, #edf7ff);
  margin-bottom: 6px;
}

.entry-info p {
  font-size: 13px;
  color: var(--text-secondary, #8898ad);
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
}

.section-header h2 {
  font-size: 18px;
  color: var(--text-color, #f5fbff);
  padding-left: 12px;
  border-left: 3px solid var(--primary-blue, #38bdf8);
}

.latest-col {
  margin-bottom: 20px;
}

.latest-card {
  cursor: pointer;
  min-height: 200px;
  border-radius: 16px;
  background: var(--card-bg, #ffffff);
  border: 1px solid var(--border-color, rgba(226, 232, 240, 0.8));
  box-shadow: 0 4px 16px var(--card-shadow, rgba(0, 0, 0, 0.06));
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  position: relative;
  overflow: hidden;
}

.latest-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 32px var(--card-shadow-hover, rgba(0, 0, 0, 0.12)), 0 0 0 1px var(--primary-blue, #38bdf8);
}

.card-accent {
  width: 4px;
  flex-shrink: 0;
  transition: width 0.3s ease, opacity 0.3s ease;
  opacity: 0.85;
}

.latest-card:hover .card-accent {
  width: 6px;
  opacity: 1;
}

.card-body {
  flex: 1;
  padding: 18px 20px 16px;
  display: flex;
  flex-direction: column;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 10px;
}

.card-tags {
  display: flex;
  gap: 8px;
}

.card-tag {
  font-size: 11px;
  font-weight: 600;
  padding: 3px 8px;
  border-radius: 6px;
  letter-spacing: 0.5px;
}

.tag-case {
  color: #f59e0b;
  background: rgba(245, 158, 11, 0.12);
  border: 1px solid rgba(245, 158, 11, 0.25);
}

.tag-hot {
  color: #ef4444;
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid rgba(239, 68, 68, 0.2);
}

.card-icon {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform 0.3s ease;
}

.latest-card:hover .card-icon {
  transform: scale(1.08) rotate(-4deg);
}

.card-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--text-color, #1e293b);
  margin: 0 0 8px 0;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-summary {
  font-size: 13px;
  line-height: 1.5;
  color: var(--text-secondary, #64748b);
  margin: 0 0 12px 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  flex: 1;
}

.card-summary-spacer {
  flex: 1;
  min-height: 20px;
}

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 12px;
  border-top: 1px solid var(--border-color, rgba(226, 232, 240, 0.5));
  margin-top: auto;
}

.footer-info {
  display: flex;
  gap: 12px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--text-secondary, #64748b);
}

.footer-stats {
  display: flex;
  gap: 8px;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--text-secondary, #64748b);
}

/* 深色主题 */
:root.dark .latest-card,
.dark .latest-card {
  background: var(--card-bg, rgba(30, 41, 59, 0.95));
  border-color: var(--border-color, rgba(71, 85, 105, 0.3));
  box-shadow: 0 4px 16px var(--card-shadow, rgba(0, 0, 0, 0.3));
}

:root.dark .latest-card:hover,
.dark .latest-card:hover {
  box-shadow: 0 12px 32px var(--card-shadow-hover, rgba(0, 0, 0, 0.5)), 0 0 0 1px var(--primary-blue, #38bdf8);
}

:root.dark .card-title,
.dark .card-title {
  color: var(--text-color, #f1f5f9);
}

:root.dark .card-summary,
.dark .card-summary {
  color: var(--text-secondary, #94a3b8);
}

:root.dark .info-item,
.dark .info-item,
:root.dark .stat-item,
.dark .stat-item {
  color: var(--text-secondary, #94a3b8);
}

:root.dark .card-footer,
.dark .card-footer {
  border-top-color: var(--border-color, rgba(71, 85, 105, 0.3));
}
</style>
