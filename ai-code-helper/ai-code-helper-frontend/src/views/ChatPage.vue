<template>
  <div class="app">
    <!-- 头部标题 + 登录/退出按钮 -->
    <div class="app-header">
      <div class="header-left">
        <h1 class="app-title">AI 编程小助手</h1>
        <div class="app-subtitle">帮助您解答编程学习和求职面试相关问题</div>
      </div>
      <!-- 登录/退出按钮区域 -->
      <div class="header-right">
        <!-- 未登录显示登录按钮 -->
        <button
            v-if="!token"
            class="login-btn"
            @click="goToLogin"
        >
          登录
        </button>
        <!-- 已登录显示退出按钮 + 管理员入口 -->
        <div v-else class="user-actions">
          <span class="user-status">
            {{ isAdmin ? '管理员' : '普通用户' }}
          </span>
          <button
              class="admin-btn"
              v-if="isAdmin"
              @click="goToAdmin"
          >
            管理后台
          </button>
          <button
              class="logout-btn"
              @click="logout"
          >
            退出
          </button>
        </div>
      </div>
    </div>

    <!-- 聊天区域 -->
    <div class="chat-container">
      <!-- 消息列表 -->
      <div class="messages-container" ref="messagesContainer">
        <div v-if="messages.length === 0" class="welcome-message">
          <div class="welcome-content">
            <div class="welcome-icon">🤖</div>
            <h2>欢迎使用 AI 编程小助手</h2>
            <p>我可以帮助您：</p>
            <ul>
              <li>解答编程技术问题</li>
              <li>提供代码示例和解释</li>
              <li>协助求职面试准备</li>
              <li>分享编程学习建议</li>
            </ul>
            <p>请随时向我提问吧！</p>
          </div>
        </div>

        <!-- 历史消息 -->
        <div
            v-for="message in messages"
            :key="message.id"
            class="chat-message"
            :class="{ 'user-message': message.isUser, 'ai-message': !message.isUser }"
        >
          <div class="message-avatar">
            <div class="avatar" :class="{ 'user-avatar': message.isUser, 'ai-avatar': !message.isUser }">
              {{ message.isUser ? '我' : 'AI' }}
            </div>
          </div>
          <div class="message-content">
            <div class="message-bubble" :class="{ 'user-bubble': message.isUser, 'ai-bubble': !message.isUser }">
              <div class="message-text message-markdown" v-html="message.isUser ? message.content : marked.parse(message.content)"></div>
              <div class="message-time">{{ formatTime(message.timestamp) }}</div>
            </div>
          </div>
        </div>

        <!-- AI 正在回复的消息 -->
        <div v-if="isAiTyping" class="chat-message ai-message">
          <div class="message-avatar">
            <div class="avatar ai-avatar">AI</div>
          </div>
          <div class="message-content">
            <div class="message-bubble ai-bubble">
              <div class="ai-typing-content">
                <div class="ai-response-text message-markdown" v-html="currentAiResponseRendered"></div>
                <div class="loading-dots" v-if="isStreaming">
                  <span>.</span><span>.</span><span>.</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 输入框 -->
      <div class="chat-input-container">
        <textarea
            class="chat-input"
            v-model="inputMessage"
            :disabled="isAiTyping"
            placeholder="请输入您的编程问题...（支持Markdown格式）"
            @keydown.enter.exact="handleSend"
            @keydown.enter.shift.exact="handleNewLine"
            rows="3"
        ></textarea>
        <button
            class="send-btn"
            :disabled="!inputMessage.trim() || isAiTyping"
            @click="handleSend"
        >
          {{ isAiTyping ? '发送中...' : '发送' }}
        </button>
      </div>
    </div>

    <!-- 连接状态提示 -->
    <div v-if="connectionError" class="connection-error">
      <div class="error-content">
        <span class="error-icon">⚠️</span>
        <span>连接服务器失败，请检查后端服务是否启动</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { marked } from 'marked'
import { chatWithSSE } from '../api/chatApi.js'
import { generateMemoryId } from '../utils/index.js'

// 初始化路由
const router = useRouter()

// 配置marked解析规则
marked.setOptions({
  breaks: true,
  gfm: true,
  sanitize: false,
  highlight: function(code, lang) {
    // 简单代码高亮（可扩展为prism.js等）
    return `<pre><code class="language-${lang}">${code}</code></pre>`
  }
})

// 响应式数据
const messages = ref([])          // 消息列表
const inputMessage = ref('')      // 输入框内容
const memoryId = ref(null)        // 聊天室ID
const isAiTyping = ref(false)     // AI是否正在回复
const isStreaming = ref(false)    // 是否正在流式接收消息
const currentAiResponse = ref('') // AI当前回复内容
const currentEventSource = ref(null) // SSE连接实例
const connectionError = ref(false) // 连接错误状态
const token = ref(localStorage.getItem('token')) // 登录token
const isAdmin = ref(localStorage.getItem('isAdmin') === 'true') // 是否管理员

// 计算属性：解析AI回复的Markdown内容
const currentAiResponseRendered = computed(() => {
  if (!currentAiResponse.value) return ''
  return marked.parse(currentAiResponse.value)
})

// 方法：格式化时间
const formatTime = (timestamp) => {
  const date = new Date(timestamp)
  return date.toLocaleTimeString('zh-CN', {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  })
}

// 方法：添加消息到列表
const addMessage = (content, isUser = false) => {
  const message = {
    id: Date.now() + Math.random(),
    content: content.trim(),
    isUser,
    timestamp: new Date()
  }
  messages.value.push(message)
  scrollToBottom()
}

// 方法：滚动到消息底部
const scrollToBottom = () => {
  nextTick(() => {
    const container = document.querySelector('.messages-container')
    if (container) {
      container.scrollTop = container.scrollHeight
    }
  })
}

// 方法：发送消息
const handleSend = () => {
  const message = inputMessage.value.trim()
  if (!message || isAiTyping.value) return

  // 添加用户消息
  addMessage(message, true)
  // 清空输入框
  inputMessage.value = ''
  // 启动AI回复
  startAiResponse(message)
}

// 方法：换行（Shift+Enter）
const handleNewLine = (e) => {
  e.preventDefault()
  inputMessage.value += '\n'
}

// 方法：启动AI回复（SSE连接）
const startAiResponse = (userMessage) => {
  isAiTyping.value = true
  isStreaming.value = true
  currentAiResponse.value = ''
  connectionError.value = false

  // 关闭之前的连接
  if (currentEventSource.value) {
    currentEventSource.value.close()
  }

  // 建立SSE连接
  try {
    currentEventSource.value = chatWithSSE(
        memoryId.value,
        userMessage,
        handleAiMessage,
        handleAiError,
        handleAiClose
    )
  } catch (error) {
    handleAiError(error)
  }
}

// 方法：处理AI消息
const handleAiMessage = (data) => {
  currentAiResponse.value += data
  scrollToBottom()
}

// 方法：处理AI错误
const handleAiError = (error) => {
  console.error('AI回复错误:', error)
  connectionError.value = true
  finishAiResponse()

  // 5秒后自动隐藏错误提示
  setTimeout(() => {
    connectionError.value = false
  }, 5000)
}

// 方法：处理AI连接关闭
const handleAiClose = () => {
  finishAiResponse()
}

// 方法：结束AI回复
const finishAiResponse = () => {
  isStreaming.value = false

  // 将AI回复添加到消息列表
  if (currentAiResponse.value.trim()) {
    addMessage(currentAiResponse.value.trim(), false)
  }

  // 重置状态
  isAiTyping.value = false
  currentAiResponse.value = ''
  connectionError.value = false

  // 关闭SSE连接
  if (currentEventSource.value) {
    currentEventSource.value.close()
    currentEventSource.value = null
  }
}

// 登录相关方法
const goToLogin = () => {
  router.push('/login')
}

const logout = () => {
  // 清除登录状态
  localStorage.removeItem('token')
  localStorage.removeItem('isAdmin')
  token.value = null
  isAdmin.value = false
  // 提示退出成功
  alert('退出登录成功！')
}

const goToAdmin = () => {
  router.push('/admin')
}

// 初始化聊天室
const initializeChat = () => {
  memoryId.value = generateMemoryId()
  console.log('聊天室ID:', memoryId.value)
}

// 监听localStorage变化（多标签页同步）
const handleStorageChange = (e) => {
  if (e.key === 'token') {
    token.value = e.newValue
  }
  if (e.key === 'isAdmin') {
    isAdmin.value = e.newValue === 'true'
  }
}

// 生命周期
onMounted(() => {
  initializeChat()
  window.addEventListener('storage', handleStorageChange)
})

onUnmounted(() => {
  // 组件销毁前关闭SSE连接
  if (currentEventSource.value) {
    currentEventSource.value.close()
  }
  window.removeEventListener('storage', handleStorageChange)
})
</script>

<style scoped>
/* 全局样式 */
.app {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: #f5f5f5;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
}

/* 头部样式 */
.app-header {
  background-color: #fff;
  padding: 16px 24px;
  border-bottom: 1px solid #e1e5e9;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.header-left {
  flex: 1;
}

.app-title {
  font-size: 22px;
  font-weight: 600;
  color: #2d3748;
  margin: 0 0 4px 0;
}

.app-subtitle {
  font-size: 14px;
  color: #718096;
  margin: 0;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.user-status {
  font-size: 14px;
  color: #4a5568;
}

/* 按钮样式 */
.login-btn, .logout-btn, .admin-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.2s ease;
}

.login-btn {
  background-color: #4299e1;
  color: white;
}

.login-btn:hover {
  background-color: #3182ce;
}

.logout-btn {
  background-color: #e53e3e;
  color: white;
}

.logout-btn:hover {
  background-color: #c53030;
}

.admin-btn {
  background-color: #48bb78;
  color: white;
}

.admin-btn:hover {
  background-color: #38a169;
}

/* 聊天容器 */
.chat-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 0 16px;
}

/* 消息列表 */
.messages-container {
  flex: 1;
  overflow-y: auto;
  padding: 16px 0;
  margin-bottom: 8px;
}

/* 欢迎消息 */
.welcome-message {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  padding: 0 20px;
}

.welcome-content {
  text-align: center;
  max-width: 500px;
  color: #718096;
  padding: 24px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.08);
}

.welcome-icon {
  font-size: 48px;
  margin-bottom: 16px;
}

.welcome-content h2 {
  font-size: 20px;
  margin-bottom: 12px;
  color: #2d3748;
}

.welcome-content p {
  margin-bottom: 8px;
  line-height: 1.6;
}

.welcome-content ul {
  text-align: left;
  margin: 12px 0;
  padding-left: 20px;
}

.welcome-content li {
  margin-bottom: 4px;
}

/* 消息样式 */
.chat-message {
  display: flex;
  margin-bottom: 16px;
  padding: 0 8px;
}

.user-message {
  justify-content: flex-end;
}

.ai-message {
  justify-content: flex-start;
}

.message-avatar {
  display: flex;
  align-items: flex-start;
  margin: 0 10px;
  flex-shrink: 0;
}

.avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 600;
  color: white;
}

.user-avatar {
  background-color: #4299e1;
}

.ai-avatar {
  background-color: #718096;
}

.message-content {
  max-width: 70%;
  min-width: 100px;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 18px;
  position: relative;
  word-wrap: break-word;
  word-break: break-word;
  box-shadow: 0 1px 2px rgba(0,0,0,0.05);
}

.user-bubble {
  background-color: #4299e1;
  color: white;
  border-bottom-right-radius: 4px;
}

.ai-bubble {
  background-color: white;
  color: #2d3748;
  border-bottom-left-radius: 4px;
}

.message-text {
  font-size: 14px;
  line-height: 1.6;
}

.message-time {
  font-size: 12px;
  margin-top: 4px;
  opacity: 0.7;
  text-align: right;
}

/* AI输入中样式 */
.ai-typing-content {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.loading-dots {
  display: flex;
  gap: 2px;
  align-items: center;
  height: 20px;
}

.loading-dots span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background-color: #718096;
  animation: blink 1.4s infinite both;
}

.loading-dots span:nth-child(2) {
  animation-delay: 0.2s;
}

.loading-dots span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes blink {
  0% { opacity: 0.2; }
  20% { opacity: 1; }
  100% { opacity: 0.2; }
}

/* 输入框样式 */
.chat-input-container {
  display: flex;
  gap: 8px;
  padding: 8px 0;
  background: white;
  border-radius: 8px;
  box-shadow: 0 -1px 4px rgba(0,0,0,0.05);
  padding: 12px;
}

.chat-input {
  flex: 1;
  padding: 12px;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  resize: none;
  font-size: 14px;
  line-height: 1.5;
  transition: border-color 0.2s;
}

.chat-input:focus {
  outline: none;
  border-color: #4299e1;
}

.send-btn {
  padding: 12px 24px;
  background-color: #4299e1;
  color: white;
  border: none;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: background-color 0.2s;
  align-self: flex-end;
}

.send-btn:disabled {
  background-color: #a0aec0;
  cursor: not-allowed;
}

.send-btn:not(:disabled):hover {
  background-color: #3182ce;
}

/* 错误提示 */
.connection-error {
  position: fixed;
  top: 20px;
  left: 50%;
  transform: translateX(-50%);
  background-color: #e53e3e;
  color: white;
  padding: 12px 20px;
  border-radius: 8px;
  z-index: 1000;
  animation: slideDown 0.3s ease-out;
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
}

.error-content {
  display: flex;
  align-items: center;
  gap: 8px;
}

.error-icon {
  font-size: 16px;
}

@keyframes slideDown {
  from {
    transform: translateX(-50%) translateY(-100%);
    opacity: 0;
  }
  to {
    transform: translateX(-50%) translateY(0);
    opacity: 1;
  }
}

/* Markdown样式 */
.message-markdown h1,
.message-markdown h2,
.message-markdown h3,
.message-markdown h4 {
  margin: 8px 0;
  font-weight: 600;
}

.message-markdown h1 { font-size: 18px; }
.message-markdown h2 { font-size: 16px; }
.message-markdown h3 { font-size: 15px; }
.message-markdown h4 { font-size: 14px; }

.message-markdown p {
  margin: 4px 0;
}

.message-markdown ul,
.message-markdown ol {
  margin: 4px 0;
  padding-left: 20px;
}

.message-markdown li {
  margin: 2px 0;
}

.message-markdown code {
  background-color: rgba(0,0,0,0.05);
  padding: 2px 4px;
  border-radius: 3px;
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 13px;
}

.message-markdown pre {
  background-color: #f7fafc;
  padding: 12px;
  border-radius: 6px;
  overflow-x: auto;
  margin: 8px 0;
}

.message-markdown pre code {
  background-color: transparent;
  padding: 0;
}

.message-markdown blockquote {
  border-left: 4px solid #e2e8f0;
  padding-left: 12px;
  margin: 8px 0;
  color: #718096;
}

/* 滚动条样式 */
.messages-container::-webkit-scrollbar {
  width: 6px;
}

.messages-container::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 3px;
}

.messages-container::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 3px;
}

.messages-container::-webkit-scrollbar-thumb:hover {
  background: #a8a8a8;
}

/* 响应式适配 */
@media (max-width: 768px) {
  .app-header {
    padding: 12px 16px;
  }

  .app-title {
    font-size: 18px;
  }

  .message-content {
    max-width: 85%;
  }

  .chat-input-container {
    flex-direction: column;
  }

  .send-btn {
    align-self: stretch;
  }

  .welcome-content {
    padding: 16px;
    margin: 0 16px;
  }
}
</style>