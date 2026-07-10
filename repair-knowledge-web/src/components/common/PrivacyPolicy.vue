<template>
  <el-dialog
    v-model="visible"
    title="隐私声明"
    width="600px"
    class="privacy-dialog"
    :close-on-click-modal="true"
    destroy-on-close
  >
    <div class="privacy-content">
      <h4>【设备检修知识平台用户协议】</h4>
      <p class="update-time">最近更新：2024年8月</p>

      <p>
        欢迎您注册和使用<strong>设备检修知识平台</strong>（以下简称"本平台"或"我们"）。本平台由相关技术团队运营，旨在为工业设备检修领域提供智能辅助服务。本协议中的"您"与"用户"指任何使用和/或访问本平台的个人或组织。
      </p>

      <h4>【协议目的】</h4>
      <p>
        本用户协议、隐私声明及本平台发布的其他政策（以下合称为"本协议"）是我们为您提供服务所依据的条款。通过本协议，您将了解我们向您提供服务的方式、服务所允许及禁止的活动、应对问题的措施及其他重要信息。请仔细阅读本协议。若您使用本平台服务，则视为您已与我们达成具有法律约束力的协议。若您不接受本协议，请勿使用本平台服务。
      </p>

      <h4>【适用范围】</h4>
      <p>
        我们授予您依照本协议访问及使用本平台的有限的、非排他性、不可转让、不可转授，但可撤销的许可。您需遵守相关法律法规使用本平台服务。您可以通过本平台登录使用我们提供的设备检修知识检索、故障诊断辅助等服务，具体以您使用的产品或服务时的服务条款为准。
      </p>

      <h4>【账号安全】</h4>
      <p>
        您应当通过真实身份信息认证注册账号，并承诺妥善保管您的账号用户名、密码、验证码和此账号相关信息（包括但不限于此账号登录过的设备信息，操作记录等），不得与任何人分享此类信息。我们建议您选择安全等级高的密码并妥善保管该密码。若您将上述信息告知第三方或设备被盗用，由此导致的损失由您自行承担。
      </p>

      <h4>【信息收集与使用】</h4>
      <p>
        我们重视您的隐私保护。在您使用本平台服务时，我们可能会收集以下信息：
      </p>
      <ul>
        <li>账号注册信息（用户名、密码等）</li>
        <li>设备检修相关的查询记录</li>
        <li>系统操作日志</li>
        <li>用于保障服务安全的技术信息</li>
      </ul>
      <p>
        我们承诺严格遵守相关法律法规，对您的个人信息进行保护，不会将您的个人信息出售或提供给第三方，除非获得您的明确授权或法律法规要求。
      </p>

      <h4>【知识产权】</h4>
      <p>
        本平台中的所有内容，包括但不限于文字、图片、音频、视频、软件、程序、版面设计等，均受知识产权法律法规保护。未经我们书面许可，任何单位或个人不得以任何方式复制、转载、摘编或使用上述内容。
      </p>

      <h4>【免责声明】</h4>
      <p>
        本平台提供的设备检修知识仅供参考，不构成专业维修建议。实际操作请以设备制造商的官方手册为准。因使用本平台内容导致的任何损失，我们不承担法律责任。
      </p>

      <h4>【协议修改】</h4>
      <p>
        我们保留随时修改本协议的权利。修改后的协议将在本平台上公布，自公布之日起生效。若您不同意修改后的协议，请停止使用本平台服务。
      </p>

      <h4>【联系我们】</h4>
      <p>
        若您对本协议有任何疑问，欢迎通过本平台提供的反馈渠道与我们联系。
      </p>
    </div>
    <template #footer>
      <el-button type="primary" @click="visible = false">我已阅读并同意</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'

const visible = ref(false)

function open() {
  visible.value = true
}

function close() {
  visible.value = false
}

defineExpose({ open, close })
</script>

<style scoped>
.privacy-content {
  max-height: 500px;
  overflow-y: auto;
  padding-right: 10px;
  line-height: 1.8;
  color: #e2e8f0;
}

.privacy-content h4 {
  color: #38bdf8;
  margin: 16px 0 8px;
  font-size: 15px;
}

.privacy-content h4:first-child {
  margin-top: 0;
}

.privacy-content p {
  margin: 8px 0;
  text-align: justify;
  font-size: 14px;
}

.privacy-content .update-time {
  color: #94a3b8;
  font-size: 13px;
  margin-bottom: 12px;
}

.privacy-content ul {
  margin: 8px 0;
  padding-left: 20px;
}

.privacy-content li {
  margin: 4px 0;
  font-size: 14px;
}

.privacy-content strong {
  color: #38bdf8;
}
</style>

<style>
.privacy-dialog .el-dialog__header {
  background: linear-gradient(135deg, #0f172a, #1e293b);
  border-bottom: 1px solid rgba(125,211,252,0.2);
  margin-right: 0;
  padding: 16px 20px;
}

.privacy-dialog .el-dialog__title {
  color: #e2e8f0;
  font-weight: 600;
}

.privacy-dialog .el-dialog__headerbtn .el-dialog__close {
  color: #94a3b8;
}

.privacy-dialog .el-dialog__headerbtn .el-dialog__close:hover {
  color: #e2e8f0;
}

.privacy-dialog .el-dialog__body {
  background: linear-gradient(180deg, #0f172a, #1e293b);
  padding: 20px;
}

.privacy-dialog .el-dialog__footer {
  background: linear-gradient(180deg, #1e293b, #0f172a);
  border-top: 1px solid rgba(125,211,252,0.2);
  padding: 16px 20px;
}

.privacy-dialog .el-button--primary {
  background: linear-gradient(135deg, #0ea5e9, #0284c7);
  border: none;
}

.privacy-dialog .el-button--primary:hover {
  background: linear-gradient(135deg, #38bdf8, #0ea5e9);
}
</style>
