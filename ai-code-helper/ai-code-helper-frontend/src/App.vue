<template>
  <!-- 路由容器：所有页面（登录/聊天/管理员）都通过这里渲染 -->
  <router-view />
</template>

<script setup>
// 无需额外逻辑，仅作为路由出口
</script>

<style>
/* 全局样式（统一页面基础样式） */
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
}

body {
  background-color: #f5f7fa; /* 统一背景色 */
  color: #333;
  line-height: 1.6;
}

/* 全局按钮基础样式 */
button {
  cursor: pointer;
  border: none;
  border-radius: 4px;
  transition: all 0.2s ease;
}

button:disabled {
  cursor: not-allowed;
  opacity: 0.7;
}

/* 全局输入框基础样式 */
input, textarea {
  border: 1px solid #ddd;
  border-radius: 4px;
  padding: 8px 12px;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s ease;
}

input:focus, textarea:focus {
  border-color: #409eff;
}
</style>