import { createRouter, createWebHistory } from 'vue-router'
import ChatPage from '../views/ChatPage.vue'
import LoginPage from '../views/LoginPage.vue'
import AdminPage from '../views/AdminPage.vue'
// 导入 RAG 管理页面组件
import RagManage from '../views/RagManage.vue'
import { isAuthenticated } from '../utils/auth'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: LoginPage
  },
  {
    path: '/',
    name: 'Chat',
    component: ChatPage,
    meta: { requiresAuth: true }
  },
  {
    path: '/admin',
    name: 'Admin',
    component: AdminPage,
    meta: { requiresAuth: true, isAdmin: true }
  },
  // 新增 RAG 数据库管理路由（管理员专属）
  {
    path: '/admin/rag-manage',
    name: 'RagManage',
    component: RagManage,
    meta: { requiresAuth: true, isAdmin: true } // 需登录 + 管理员权限
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 优化路由守卫（修复管理员权限判断逻辑）
router.beforeEach((to, from, next) => {
  // 1. 判断是否需要登录
  if (to.meta.requiresAuth && !isAuthenticated()) {
    next('/login')
    return
  }

  // 2. 判断是否需要管理员权限（修复：从localStorage解析用户信息，而非仅判断isAdmin）
  if (to.meta.isAdmin) {
    // 从localStorage获取用户信息（登录时需存储）
    const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')
    // 正确判断：userInfo.role === 1 代表管理员（与后端一致）
    if (!userInfo || userInfo.role !== 1) {
      next('/') // 非管理员跳转到聊天页
      return
    }
  }

  // 3. 所有校验通过，放行
  next()
})

export default router