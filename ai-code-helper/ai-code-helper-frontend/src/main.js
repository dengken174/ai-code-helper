// src/main.js
import { createApp } from 'vue'
import App from './App.vue'
// 1. 导入路由配置（关键：之前漏了这步）
import router from './router/index.js'

// 2. 创建应用实例 + 挂载路由 + 挂载到DOM
const app = createApp(App)
app.use(router) // 必须调用use(router)，否则路由不生效
app.mount('#app')