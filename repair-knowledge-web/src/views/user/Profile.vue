<template>
  <div class="profile-page">
    <div class="profile-grid">
      <!-- 左侧个人信息 -->
      <div class="card profile-card">
        <div class="profile-avatar">
          <el-upload class="avatar-uploader" :show-file-list="false" :http-request="handleAvatarUpload" accept="image/*">
            <div class="avatar-wrap">
              <el-avatar :size="72" :src="avatarUrl" :icon="User" />
              <div class="avatar-mask"><el-icon><Camera /></el-icon></div>
            </div>
          </el-upload>
        </div>
        <div class="profile-name">{{ userInfo.realName || userInfo.username }}</div>
        <div class="profile-role">{{ roleName }}</div>
        <div class="profile-meta">
          <div><span class="pm-label">用户名</span><span class="pm-value">{{ userInfo.username }}</span></div>
          <div><span class="pm-label">角色</span><span class="pm-value">{{ roleName }}</span></div>
          <div><span class="pm-label">注册时间</span><span class="pm-value">{{ formatTime(userInfo.createTime) }}</span></div>
          <div v-if="userInfo.role === 2 && userInfo.supervisorName"><span class="pm-label">所属班组长</span><span class="pm-value">{{ userInfo.supervisorName }}</span></div>
        </div>
      </div>

      <!-- 右侧表单 -->
      <div class="right-col">
        <div class="card form-card">
          <div class="card-title">基本信息</div>
          <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-width="80px" class="compact-form">
            <el-form-item label="真实姓名" prop="realName">
              <el-input v-model="profileForm.realName" placeholder="请输入真实姓名" />
            </el-form-item>
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="profileForm.phone" placeholder="请输入手机号" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="profileLoading" @click="handleUpdateProfile">保存修改</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="card form-card">
          <div class="card-title">修改密码</div>
          <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="100px" class="compact-form">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="pwdForm.oldPassword" type="password" placeholder="请输入原密码" show-password />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwdForm.newPassword" type="password" placeholder="请输入新密码" show-password />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input v-model="pwdForm.confirmPassword" type="password" placeholder="请再次输入新密码" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="pwdLoading" @click="handleUpdatePassword">确认修改</el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { User, Camera } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { updateProfileApi, updatePasswordApi, uploadFileApi } from '@/api/user'

const userStore = useUserStore()
const userInfo = ref(userStore.userInfo || {})
const roleName = userStore.roleName

const avatarUrl = computed(() => {
  const av = userStore.userInfo?.avatar
  if (!av) return ''
  if (av.startsWith('http') || av.startsWith('/api/') || av.startsWith('data:')) return av
  return '/api' + av
})

const profileFormRef = ref(null)
const profileLoading = ref(false)
const profileForm = reactive({ realName: userInfo.value.realName || '', phone: userInfo.value.phone || '' })
const profileRules = {
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }, { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

const pwdFormRef = ref(null)
const pwdLoading = ref(false)
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })
const validateConfirm = (rule, value, callback) => { value !== pwdForm.newPassword ? callback(new Error('两次输入的密码不一致')) : callback() }
const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [{ required: true, message: '请输入新密码', trigger: 'blur' }, { min: 6, max: 32, message: '密码长度在6-32位之间', trigger: 'blur' }],
  confirmPassword: [{ required: true, message: '请确认新密码', trigger: 'blur' }, { validator: validateConfirm, trigger: 'blur' }]
}

onMounted(() => { if (userStore.userInfo) { profileForm.realName = userStore.userInfo.realName || ''; profileForm.phone = userStore.userInfo.phone || '' } })

function formatTime(t) { if (!t) return '-'; return t.replace('T', ' ').substring(0, 19) }
function fileToDataURL(file) { return new Promise((resolve, reject) => { const reader = new FileReader(); reader.onload = () => resolve(reader.result); reader.onerror = reject; reader.readAsDataURL(file) }) }

async function handleAvatarUpload(options) {
  try {
    const dataUrl = await fileToDataURL(options.file)
    const res = await uploadFileApi(options.file)
    const serverUrl = res.data?.url || ''
    await updateProfileApi({ nickname: profileForm.realName, phone: profileForm.phone, avatar: serverUrl || dataUrl })
    userStore.setUserInfo({ ...userStore.userInfo, avatar: dataUrl })
    ElMessage.success('头像更新成功')
  } catch (e) { ElMessage.error(e?.message || '头像上传失败') }
}

async function handleUpdateProfile() {
  const valid = await profileFormRef.value.validate().catch(() => false)
  if (!valid) return
  profileLoading.value = true
  try {
    await updateProfileApi({ nickname: profileForm.realName, phone: profileForm.phone, avatar: userStore.userInfo?.avatar || '' })
    ElMessage.success('个人信息更新成功')
    userStore.setUserInfo({ ...userStore.userInfo, realName: profileForm.realName, phone: profileForm.phone })
  } catch {} finally { profileLoading.value = false }
}

async function handleUpdatePassword() {
  const valid = await pwdFormRef.value.validate().catch(() => false)
  if (!valid) return
  pwdLoading.value = true
  try {
    await updatePasswordApi({ oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    ElMessage.success('密码修改成功')
    pwdForm.oldPassword = ''; pwdForm.newPassword = ''; pwdForm.confirmPassword = ''
  } catch {} finally { pwdLoading.value = false }
}
</script>

<style scoped>
/* ===== 变量 ===== */
.profile-page { --p-bg: rgba(22,34,52,0.9); --p-border: rgba(56,189,248,0.12); --p-title: #e8f3ff; --p-text: #e2e8f0; --p-dim: #8899aa; --p-divider: rgba(56,189,248,0.06); }
html.light .profile-page { --p-bg: #ffffff; --p-border: #e2e8f0; --p-title: #1e293b; --p-text: #2c3e50; --p-dim: #64748b; --p-divider: #f1f5f9; }

.profile-page { padding: 16px; }
.profile-grid { display: grid; grid-template-columns: 280px 1fr; gap: 16px; }

/* ===== 卡片 ===== */
.card { background: var(--p-bg); border: 1px solid var(--p-border); border-radius: 8px; }
.card-title { padding: 14px 20px; font-size: 15px; font-weight: 700; color: var(--p-title); border-bottom: 1px solid var(--p-divider); }

/* ===== 左侧个人信息 ===== */
.profile-card { padding: 24px 20px; text-align: center; }
.profile-avatar { display: flex; justify-content: center; margin-bottom: 12px; }
.avatar-uploader :deep(.el-upload) { display: block; }
.avatar-wrap { position: relative; width: 72px; height: 72px; border-radius: 50%; overflow: hidden; cursor: pointer; }
.avatar-mask { position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; background: rgba(0,0,0,0.45); color: #fff; opacity: 0; transition: opacity 0.2s; border-radius: 50%; }
.avatar-wrap:hover .avatar-mask { opacity: 1; }
.avatar-mask .el-icon { font-size: 18px; }
.profile-name { font-size: 17px; font-weight: 600; color: var(--p-text); margin-bottom: 2px; }
.profile-role { font-size: 12px; color: var(--p-dim); margin-bottom: 14px; }
.profile-meta { display: flex; flex-direction: column; gap: 8px; text-align: left; }
.profile-meta > div { display: flex; justify-content: space-between; font-size: 13px; }
.pm-label { color: var(--p-dim); }
.pm-value { color: var(--p-text); font-weight: 500; }

/* ===== 右侧表单 ===== */
.right-col { display: flex; flex-direction: column; gap: 12px; }
.form-card :deep(.el-card__body), .form-card .compact-form { padding: 16px 20px 12px; }
.compact-form :deep(.el-form-item) { margin-bottom: 14px; }
.compact-form :deep(.el-form-item__label) { color: var(--p-dim); }
</style>
