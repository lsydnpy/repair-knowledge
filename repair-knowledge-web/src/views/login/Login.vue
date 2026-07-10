<template>
  <div class="login-page">
    <div class="bg-grid"></div>
    <div class="bg-orb orb-left"></div>
    <div class="bg-orb orb-right"></div>
    <div class="bg-particles"></div>

    <div class="login-shell">
      <section class="promo-panel">
        <div class="badge">⚡ AI-POWERED SYSTEM v3.2</div>
        <h1>
          设备检修
          <span>智能检索</span>
          知识平台
        </h1>
        <p class="promo-desc">基于多模态大模型的工业级设备检修智能辅助系统，融合故障诊断、维修手册检索与专家知识图谱，赋能一线工程师高效解决复杂设备问题。</p>

        <div class="feature-list">
          <div class="feature-item">
            <div class="feature-icon"><el-icon><Tools /></el-icon></div>
            <div>
              <h3>智能故障诊断</h3>
              <p>AI 实时分析设备状态，精准定位故障根因。</p>
            </div>
          </div>
          <div class="feature-item">
            <div class="feature-icon"><el-icon><User /></el-icon></div>
            <div>
              <h3>海量知识检索</h3>
              <p>秒级匹配维修手册、技术文档与设备型号知识。</p>
            </div>
          </div>
          <div class="feature-item">
            <div class="feature-icon"><el-icon><Lock /></el-icon></div>
            <div>
              <h3>安全连接</h3>
              <p>权限隔离与加密传输，保障系统访问安全。</p>
            </div>
          </div>
        </div>

        <div class="stats-row">
          <div><strong>98.6%</strong><span>诊断准确率</span></div>
          <div><strong>10K+</strong><span>设备型号</span></div>
          <div><strong>&lt;0.3s</strong><span>检索响应</span></div>
        </div>
      </section>

      <section class="login-box">
        <!-- ====== 步骤1: 角色选择 ====== -->
        <Transition name="fade-slide" mode="out-in">
          <div v-if="currentStep === 'role'" key="role" class="step-role">
            <div class="login-header">
              <div class="login-icon">
                <el-icon :size="44" color="#38bdf8"><Tools /></el-icon>
              </div>
              <h2>设备检修知识检索系统</h2>
              <p class="login-subtitle">请选择您的身份以继续</p>
            </div>

            <div class="role-cards">
              <div
                v-for="r in roles"
                :key="r.code"
                class="role-card"
                @click="selectRole(r.code)"
              >
                <div class="role-card-icon" :style="{ background: r.bg }">
                  <el-icon :size="28"><component :is="r.icon" /></el-icon>
                </div>
                <div class="role-card-name">{{ r.name }}</div>
                <div class="role-card-desc">{{ r.desc }}</div>
                <div class="role-card-hint">点击进入 →</div>
              </div>
            </div>
          </div>

          <!-- ====== 步骤2: 登录表单 ====== -->
          <div v-else key="login" class="step-login">
            <div class="login-header">
              <div class="login-back" @click="backToRoles">
                <el-icon :size="18"><ArrowLeft /></el-icon>
                更换身份
              </div>
              <div class="login-role-badge" :style="{ background: currentRole?.bg + '22', borderColor: currentRole?.border }">
                <div class="badge-icon" :style="{ background: currentRole?.bg }">
                  <el-icon :size="16"><component :is="currentRole?.icon" /></el-icon>
                </div>
                <span>{{ currentRole?.name }} 登录</span>
              </div>
              <div class="status-pill">SYSTEM ONLINE · SECURE CONNECTION</div>
            </div>

            <el-form ref="formRef"
              :model="form"
              :rules="rules"
              label-position="top"
              size="large"
              @keyup.enter="handleLogin"
            >
              <el-form-item label="登录账号" prop="username">
                <el-input
                  v-model="form.username"
                  placeholder="请输入用户名"
                  :prefix-icon="User"
                />
              </el-form-item>

              <el-form-item label="密码" prop="password">
                <el-input
                  v-model="form.password"
                  type="password"
                  placeholder="请输入密码"
                  :prefix-icon="Lock"
                  show-password
                />
              </el-form-item>

              <el-form-item class="privacy-row">
                <el-checkbox v-model="agreePrivacy" size="small">
                  接受
                </el-checkbox>
                <span class="privacy-link" @click="showPrivacy">《隐私声明》</span>
              </el-form-item>

              <el-form-item>
                <el-button
                  type="primary"
                  class="login-btn"
                  :loading="loading"
                  @click="handleLogin"
                >
                  {{ selectedRoleLabel }} 登 录
                </el-button>
              </el-form-item>
            </el-form>

            <div class="register-link">
              <span>还没有账号？</span>
              <router-link to="/register">立即注册</router-link>
            </div>
          </div>
        </Transition>
      </section>
    </div>

    <PrivacyPolicy ref="privacyRef" />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { User, Lock, Tools, ArrowLeft, EditPen, Setting } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { ROLE, ROLE_NAMES } from '@/stores/user'

import PrivacyPolicy from '@/components/common/PrivacyPolicy.vue'

const router = useRouter()
const userStore = useUserStore()

const currentStep = ref('role')
const formRef = ref(null)
const loading = ref(false)
const agreePrivacy = ref(false)
const privacyRef = ref(null)
const selectedRole = ref(null)
let timer = null

const roles = [
  { code: ROLE.ADMIN, name: ROLE_NAMES[ROLE.ADMIN], desc: '系统配置 · 用户管理 · 审计日志', icon: Setting, bg: 'linear-gradient(135deg, #f59e0b, #d97706)', border: '#f59e0b' },
  { code: ROLE.SUPERVISOR, name: ROLE_NAMES[ROLE.SUPERVISOR], desc: '流程管理 · 案例审核 · 检修统计', icon: EditPen, bg: 'linear-gradient(135deg, #3b82f6, #2563eb)', border: '#3b82f6' },
  { code: ROLE.WORKER, name: ROLE_NAMES[ROLE.WORKER], desc: '知识检索 · 执行作业 · 检修记录', icon: Tools, bg: 'linear-gradient(135deg, #10b981, #059669)', border: '#10b981' },
]

const currentRole = computed(() => roles.find(r => r.code === selectedRole.value))

const selectedRoleLabel = computed(() => {
  return ROLE_NAMES[selectedRole.value] || ''
})

function selectRole(code) {
  selectedRole.value = code
  currentStep.value = 'login'
}

function backToRoles() {
  currentStep.value = 'role'
}

const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 32, message: '用户名长度在2-32位之间', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度在6-32位之间', trigger: 'blur' }
  ]
}

function showPrivacy() {
  privacyRef.value?.open()
}

async function handleLogin() {
  if (!agreePrivacy.value) {
    ElMessage.warning('请先同意隐私声明')
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const userData = await userStore.login(form)
    if (userData.userInfo.role !== selectedRole.value) {
      loading.value = false
      const actualRole = ROLE_NAMES[userData.userInfo.role] || '未知'
      ElMessage.error(`所选身份「${ROLE_NAMES[selectedRole.value]}」与您的账号角色「${actualRole}」不匹配，请重新选择`)
      userStore.logout()
      return
    }
    ElMessage.success('登录成功')
    const path = userData.userInfo.role === ROLE.ADMIN ? '/admin/dashboard' : '/dashboard'
    router.push(path)
  } catch (e) {
    loading.value = false
    if (e?.response?.status === 401) {
      ElMessage.error('用户名或密码错误')
    } else if (e?.message) {
      ElMessage.error(e.message)
    } else {
      ElMessage.error('登录失败，请检查网络或联系管理员')
    }
  } finally {
    loading.value = false
  }
}

onUnmounted(() => {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
})
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background:
    radial-gradient(circle at top left, rgba(56,189,248,0.14), transparent 28%),
    radial-gradient(circle at bottom right, rgba(6,182,212,0.10), transparent 26%),
    linear-gradient(180deg, #040816 0%, #07111f 48%, #040816 100%);
  position: relative;
}

.bg-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(14,165,233,0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(14,165,233,0.04) 1px, transparent 1px);
  background-size: 54px 54px;
  opacity: 0.55;
}

.bg-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(30px);
  opacity: 0.6;
  pointer-events: none;
}

.orb-left {
  width: 320px;
  height: 320px;
  left: -80px;
  bottom: -60px;
  background: rgba(14,165,233,0.12);
}

.orb-right {
  width: 260px;
  height: 260px;
  right: 20px;
  top: 30px;
  background: rgba(34,211,238,0.08);
}

.bg-particles {
  position: absolute;
  inset: 0;
  background-image: radial-gradient(circle, rgba(56,189,248,0.8) 0 1px, transparent 1.5px);
  background-size: 120px 120px;
  opacity: 0.12;
}

.login-shell {
  position: relative;
  z-index: 2;
  width: min(1320px, calc(100vw - 48px));
  display: grid;
  grid-template-columns: 1.05fr 0.95fr;
  gap: 42px;
  align-items: center;
}

/* ===== Left promo panel ===== */
.promo-panel {
  color: #dbe7f4;
  padding: 22px 16px 22px 12px;
}

.badge {
  display: inline-flex;
  align-items: center;
  padding: 8px 14px;
  border-radius: 999px;
  background: rgba(17, 28, 48, 0.82);
  border: 1px solid rgba(245, 158, 11, 0.16);
  color: #f5c84c;
  font-size: 12px;
  letter-spacing: 0.08em;
  margin-bottom: 22px;
}

.promo-panel h1 {
  margin: 0;
  font-size: 62px;
  line-height: 1.04;
  font-weight: 800;
  letter-spacing: 0.02em;
  color: #f3f7fb;
}

.promo-panel h1 span {
  color: #38bdf8;
  display: block;
}

.promo-desc {
  max-width: 520px;
  margin: 22px 0 28px;
  font-size: 14px;
  line-height: 1.9;
  color: #8ea1b7;
}

.feature-list {
  display: grid;
  gap: 18px;
  max-width: 520px;
}

.feature-item {
  display: flex;
  gap: 14px;
  align-items: flex-start;
}

.feature-icon {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #38bdf8;
  background: linear-gradient(135deg, rgba(14,165,233,0.18), rgba(34,211,238,0.08));
  border: 1px solid rgba(125,211,252,0.22);
  flex-shrink: 0;
}

.feature-item h3 {
  margin: 2px 0 4px;
  font-size: 15px;
  color: #ecf4ff;
}

.feature-item p {
  margin: 0;
  font-size: 12px;
  line-height: 1.65;
  color: #7f92aa;
}

.stats-row {
  display: flex;
  gap: 18px;
  margin-top: 34px;
  padding-top: 24px;
  border-top: 1px solid rgba(125,211,252,0.14);
}

.stats-row div {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.stats-row strong {
  color: #38bdf8;
  font-size: 28px;
}

.stats-row span {
  color: #7f92aa;
  font-size: 12px;
}

/* ===== Right panel (shared) ===== */
.login-box {
  position: relative;
  padding: 44px 48px 38px;
  border-radius: 28px;
  background: linear-gradient(180deg, rgba(6,14,28,0.90), rgba(10,20,38,0.96));
  border: 1px solid rgba(125,211,252,0.28);
  box-shadow:
    0 0 0 1px rgba(56,189,248,0.10),
    0 36px 90px rgba(0,0,0,0.62),
    0 0 90px rgba(14,165,233,0.18),
    inset 0 1px 0 rgba(255,255,255,0.05);
  backdrop-filter: blur(28px);
}

.login-header {
  text-align: center;
  margin-bottom: 28px;
}

.login-icon {
  width: 86px;
  height: 86px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 16px;
  background: radial-gradient(circle, rgba(56,189,248,0.22), rgba(56,189,248,0.05) 70%);
  border: 1px solid rgba(56,189,248,0.32);
  box-shadow: 0 0 24px rgba(56,189,248,0.16);
}

.login-header h2 {
  margin: 0 0 8px;
  color: #f3f7fb;
  font-size: 22px;
}

.login-subtitle {
  margin: 0;
  color: #73859c;
  font-size: 13px;
}

/* ===== Step 1: Role selection ===== */
.step-role {
  min-height: 300px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.role-cards {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.role-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 18px 20px;
  border-radius: 14px;
  background: rgba(255,255,255,0.03);
  border: 1px solid rgba(125,211,252,0.12);
  cursor: pointer;
  transition: all 0.25s;
  user-select: none;
  position: relative;
}

.role-card:hover {
  border-color: rgba(125,211,252,0.40);
  background: rgba(255,255,255,0.07);
  transform: translateX(4px);
}

.role-card:active {
  transform: translateX(2px) scale(0.99);
}

.role-card-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  flex-shrink: 0;
}

.role-card-name {
  font-size: 16px;
  font-weight: 700;
  color: #e8eff8;
}

.role-card-desc {
  font-size: 12px;
  color: #6f859f;
  margin-top: 2px;
}

.role-card-hint {
  position: absolute;
  right: 20px;
  font-size: 13px;
  color: #38bdf8;
  opacity: 0;
  transition: opacity 0.25s;
}

.role-card:hover .role-card-hint {
  opacity: 1;
}

/* ===== Step 2: Login form ===== */
.step-login {
  animation: fadeIn 0.3s ease;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(8px); }
  to   { opacity: 1; transform: translateY(0); }
}

.login-back {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: #6f859f;
  cursor: pointer;
  transition: color 0.2s;
  margin-bottom: 12px;
}

.login-back:hover {
  color: #38bdf8;
}

.login-role-badge {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 8px 18px 8px 8px;
  border-radius: 999px;
  border: 1px solid;
  margin-bottom: 14px;
}

.badge-icon {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}

.login-role-badge span {
  font-size: 15px;
  font-weight: 600;
  color: #e8eff8;
}

.status-pill {
  display: inline-flex;
  padding: 7px 14px;
  border-radius: 999px;
  background: rgba(14,165,233,0.10);
  border: 1px solid rgba(14,165,233,0.22);
  color: #38bdf8;
  font-size: 12px;
  letter-spacing: 0.08em;
}

.login-btn {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.16em;
  border: none;
  border-radius: 12px;
  background: linear-gradient(135deg, #22d3ee 0%, #0ea5e9 45%, #0369a1 100%);
  box-shadow: 0 10px 28px rgba(14,165,233,0.35), 0 0 48px rgba(14,165,233,0.10);
}

.privacy-row {
  display: flex;
  align-items: center;
  margin-bottom: 0;
}

.privacy-row :deep(.el-checkbox__label) {
  color: #64748b;
  font-size: 12px;
  padding-left: 4px;
}

.privacy-link {
  color: #38bdf8;
  font-size: 12px;
  cursor: pointer;
  margin-left: 2px;
}

.privacy-link:hover {
  text-decoration: underline;
}

.register-link {
  text-align: center;
  margin-top: 18px;
  font-size: 14px;
  color: #8ea1b7;
}

.register-link a {
  color: #38bdf8;
  text-decoration: none;
  margin-left: 4px;
}

.register-link a:hover {
  text-decoration: underline;
}

/* ===== Transition ===== */
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.3s ease;
}
.fade-slide-enter-from {
  opacity: 0;
  transform: translateX(30px);
}
.fade-slide-leave-to {
  opacity: 0;
  transform: translateX(-30px);
}

/* ===== Responsive ===== */
@media (max-width: 1100px) {
  .login-shell {
    grid-template-columns: 1fr;
    gap: 22px;
  }

  .promo-panel {
    padding: 0 8px;
  }

  .promo-panel h1 {
    font-size: 42px;
  }
}
</style>
