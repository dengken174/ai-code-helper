<template>
  <div class="login-container">
    <div class="login-card">
      <h2>AI编程小助手 - 登录</h2>
      <form @submit.prevent="handleLogin">
        <div class="form-group">
          <label for="username">用户名</label>
          <input
              type="text"
              id="username"
              v-model="username"
              required
              placeholder="请输入用户名"
              @input="clearError"
          >
        </div>
        <div class="form-group">
          <label for="password">密码</label>
          <input
              type="password"
              id="password"
              v-model="password"
              required
              placeholder="请输入密码"
              @input="clearError"
          >
        </div>
        <button type="submit" :disabled="isLoading" class="login-button">
          <span v-if="!isLoading">登录</span>
          <span v-if="isLoading">登录中...</span>
        </button>
        <div v-if="errorMessage" class="error-message">{{ errorMessage }}</div>
      </form>
    </div>
  </div>
</template>

<script>
import { loginUser } from '../api/chatApi'
import { login } from '../utils/auth'

export default {
  name: 'LoginPage',
  data() {
    return {
      username: '',
      password: '',
      isLoading: false,
      errorMessage: ''
    }
  },
  methods: {
    // 清空错误提示
    clearError() {
      this.errorMessage = ''
    },
    // 核心登录逻辑
    async handleLogin() {
      // 基础校验
      if (!this.username.trim() || !this.password.trim()) {
        this.errorMessage = '用户名和密码不能为空'
        return
      }

      this.isLoading = true
      this.errorMessage = ''
      try {
        // 调用登录接口
        const response = await loginUser(this.username, this.password)

        // 校验接口返回数据
        if (!response || !response.token) {
          throw new Error('登录失败，未获取到令牌')
        }

        // 存储登录信息（Token + 用户信息 + 管理员标识）
        const userInfo = {
          username: this.username,
          role: response.user?.role || (response.isAdmin ? 1 : 0), // 1=管理员，0=普通用户
          isAdmin: response.isAdmin || (response.user?.role === 1)
        }

        // 调用auth工具存储（也可直接存储）
        login(response.token, userInfo.isAdmin)
        // 额外存储完整用户信息（供路由守卫判断）
        localStorage.setItem('userInfo', JSON.stringify(userInfo))

        // 路由跳转：管理员→/admin，普通用户→/
        this.$router.push(userInfo.isAdmin ? '/admin' : '/')

        // 登录成功提示（可选）
        this.$message?.success?.('登录成功！') || alert('登录成功！')

      } catch (error) {
        // 精细化错误处理
        if (error.response) {
          // 后端返回的错误（4xx/5xx）
          this.errorMessage = error.response.data?.message ||
              error.response.data?.msg ||
              `登录失败（${error.response.status}）`
        } else if (error.message) {
          // 前端逻辑错误
          this.errorMessage = error.message
        } else {
          // 未知错误
          this.errorMessage = '登录失败，请检查网络或账号信息'
        }
      } finally {
        this.isLoading = false
      }
    }
  },
  mounted() {
    // 若需要退出登录后清空表单
    this.username = ''
    this.password = ''
    this.errorMessage = ''
  }
}
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  margin: 0;
  padding: 0 20px;
  background-color: #f0f2f5;
  font-family: "Microsoft Yahei", sans-serif;
}

.login-card {
  background-color: #ffffff;
  padding: 2.5rem;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  width: 100%;
  max-width: 420px;
  box-sizing: border-box;
}

h2 {
  text-align: center;
  margin-bottom: 2rem;
  color: #1f2937;
  font-size: 1.8rem;
  font-weight: 600;
}

.form-group {
  margin-bottom: 1.5rem;
}

label {
  display: block;
  margin-bottom: 0.75rem;
  color: #4b5563;
  font-size: 0.95rem;
  font-weight: 500;
}

input {
  width: 100%;
  padding: 0.9rem 1rem;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  font-size: 1rem;
  box-sizing: border-box;
  transition: border-color 0.2s;
}

input:focus {
  outline: none;
  border-color: #007bff;
  box-shadow: 0 0 0 3px rgba(0, 123, 255, 0.1);
}

.login-button {
  width: 100%;
  padding: 0.9rem;
  background-color: #007bff;
  color: #ffffff;
  border: none;
  border-radius: 8px;
  font-size: 1rem;
  font-weight: 500;
  cursor: pointer;
  transition: background-color 0.2s;
  margin-top: 0.5rem;
}

.login-button:hover:not(:disabled) {
  background-color: #0056b3;
}

.login-button:disabled {
  background-color: #94a3b8;
  cursor: not-allowed;
}

.error-message {
  color: #dc2626;
  text-align: center;
  margin-top: 1.2rem;
  font-size: 0.9rem;
  line-height: 1.4;
  padding: 0.5rem;
  border-radius: 4px;
  background-color: #fef2f2;
}

/* 响应式适配 */
@media (max-width: 480px) {
  .login-card {
    padding: 1.5rem;
  }
  h2 {
    font-size: 1.5rem;
    margin-bottom: 1.5rem;
  }
}
</style>
