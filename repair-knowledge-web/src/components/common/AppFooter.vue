<template>
  <div class="app-footer">
    <span>© 2026 设备检修知识检索系统</span>
    <span class="footer-divider">|</span>
    <span>基于多模态大模型的设备检修智能辅助工具</span>
  </div>
</template>

<style scoped>
.app-footer {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 48px;
  font-size: 13px;
  color: var(--text-secondary, #8a9caf);
  background: linear-gradient(180deg, var(--panel-bg, rgba(8, 20, 36, 0.98)), var(--panel-bg, rgba(6, 15, 28, 1)));
  border-top: 1px solid var(--border-color, rgba(56,189,248,0.12));
}
.footer-divider {
  margin: 0 12px;
  color: var(--border-color, rgba(56,189,248,0.3));
}
</style>
