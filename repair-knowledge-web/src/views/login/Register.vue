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
        <div class="login-header">
          <div class="login-icon">
            <el-icon :size="44" color="#38bdf8"><Tools /></el-icon>
          </div>
          <h2>设备检修知识检索系统</h2>
          <p class="login-subtitle">基于多模态大模型的设备检修智能辅助工具</p>
          <div class="status-pill">SYSTEM ONLINE · SECURE CONNECTION</div>
        </div>

        <el-form ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          size="large"
          @keyup.enter="handleRegister"
        >
          <el-form-item label="登录账号" prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入用户名"
              :prefix-icon="User"
            />
          </el-form-item>

          <el-form-item label="真实姓名" prop="realName">
            <el-input
              v-model="form.realName"
              placeholder="请输入真实姓名"
              :prefix-icon="User"
            />
          </el-form-item>

          <el-form-item label="手机号" prop="phone">
            <el-input
              v-model="form.phone"
              placeholder="请输入手机号"
              :prefix-icon="Iphone"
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

          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              placeholder="请再次输入密码"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              class="login-btn"
              :loading="loading"
              @click="handleRegister"
            >
              注 册
            </el-button>
          </el-form-item>
        </el-form>

        <div class="register-link">
          <span>已有账号？</span>
          <router-link to="/login">立即登录</router-link>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { User, Lock, Tools, Iphone } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { registerApi } from '@/api/user'

const router = useRouter()

const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  username: '',
  realName: '',
  phone: '',
  password: '',
  confirmPassword: ''
})

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 32, message: '用户名长度在3-32位之间', trigger: 'blur' }
  ],
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' },
    { min: 1, max: 50, message: '真实姓名长度在1-50位之间', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度在6-32位之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

async function handleRegister() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await registerApi({
      username: form.username,
      password: form.password,
      realName: form.realName,
      phone: form.phone
    })
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch (e) {
    // error handled by interceptor
  } finally {
    loading.value = false
  }
}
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
  gap: 16px;
  align-items: flex-start;
}

.feature-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: rgba(56,189,248,0.10);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: #38bdf8;
  font-size: 20px;
}

.feature-item h3 {
  margin: 0 0 4px;
  font-size: 15px;
  color: #e2e8f0;
}

.feature-item p {
  margin: 0;
  font-size: 13px;
  color: #8ea1b7;
  line-height: 1.5;
}

.stats-row {
  display: flex;
  gap: 32px;
  margin-top: 32px;
}

.stats-row div {
  display: flex;
  flex-direction: column;
}

.stats-row strong {
  font-size: 26px;
  color: #38bdf8;
  font-weight: 700;
}

.stats-row span {
  font-size: 12px;
  color: #64748b;
  margin-top: 4px;
}

.login-box {
  background: rgba(10, 20, 36, 0.72);
  border: 1px solid rgba(56,189,248,0.10);
  border-radius: 20px;
  padding: 36px 32px 28px;
  backdrop-filter: blur(16px);
}

.login-header {
  text-align: center;
  margin-bottom: 26px;
}

.login-icon {
  width: 64px;
  height: 64px;
  border-radius: 16px;
  background: rgba(56,189,248,0.08);
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 14px;
}

.login-header h2 {
  margin: 0 0 6px;
  font-size: 20px;
  color: #f1f5f9;
  font-weight: 600;
}

.login-subtitle {
  margin: 0 0 10px;
  font-size: 13px;
  color: #64748b;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 12px;
  border-radius: 999px;
  background: rgba(16,185,129,0.10);
  border: 1px solid rgba(16,185,129,0.18);
  color: #34d399;
  font-size: 11px;
  letter-spacing: 0.06em;
}

.login-btn {
  width: 100%;
  height: 46px;
  font-size: 16px;
  border-radius: 10px;
  letter-spacing: 0.08em;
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