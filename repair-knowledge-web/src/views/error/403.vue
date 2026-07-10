<template>
  <div class="page-error">
    <h1>403</h1>
    <p>抱歉，您没有权限访问此页面</p>
    <el-button type="primary" @click="$router.push('/login')">返回登录</el-button>
  </div>
</template>

<style scoped>
.page-error {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100vh;
}
.page-error h1 {
  font-size: 80px;
  color: #409EFF;
  margin-bottom: 16px;
}
.page-error p {
  font-size: 18px;
  color: #909399;
  margin-bottom: 24px;
}
</style>
