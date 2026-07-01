<template>
  <div class="admin-container">
    <!-- 头部 -->
    <div class="admin-header">
      <h1>管理员面板</h1>
      <div class="header-buttons">
        <button class="rag-manage-button" @click="goToRagManage">
          RAG 知识库管理
        </button>
        <button class="logout-button" @click="handleLogout">
          退出登录
        </button>
      </div>
    </div>

    <!-- 统计信息 -->
    <div class="admin-stats">
      <div class="stat-card">
        <h3>总对话数</h3>
        <p>{{ stats.totalChats || 0 }}</p>
      </div>
      <div class="stat-card">
        <h3>活跃用户</h3>
        <p>{{ stats.activeUsers || 0 }}</p>
      </div>
      <div class="stat-card">
        <h3>今日对话</h3>
        <p>{{ stats.todayChats || 0 }}</p>
      </div>
    </div>

    <!-- 对话历史 -->
    <div class="chat-history">
      <h2>对话历史</h2>

      <div v-if="loading" class="loading-message">
        正在加载...
      </div>

      <div v-if="!loading && chats.length === 0" class="empty-message">
        暂无对话记录
      </div>

      <div v-if="!loading" class="chat-list">
        <div
            v-for="chat in chats"
            :key="chat.id"
            class="chat-item"
        >
          <div class="chat-info">
            <span>ID：{{ chat.sessionId }}</span>
            <span>{{ formatDate(chat.createTime) }}</span>
          </div>
          <div class="chat-content">
            {{ chat.content || chat.lastMessage || '—' }}
          </div>
        </div>
      </div>

      <!-- 分页 -->
      <div v-if="!loading" class="pagination">
        <button
            :disabled="page <= 1"
            @click="changePage(page - 1)"
        >
          上一页
        </button>
        <span>第 {{ page }} / {{ totalPages }} 页</span>
        <button
            :disabled="page >= totalPages"
            @click="changePage(page + 1)"
        >
          下一页
        </button>
      </div>
    </div>
  </div>
</template>

<script>
import { getAdminStats, getAllChats } from '../api/chatApi'
import { logout, isAdmin } from '../utils/auth'
import { formatTime } from '../utils/index'

export default {
  name: 'AdminView',

  data() {
    return {
      stats: {},
      chats: [],
      loading: false,
      page: 1,
      size: 10,
      totalPages: 1
    }
  },

  methods: {
    // 跳转 RAG 管理
    goToRagManage() {
      if (this.$router) {
        this.$router.push('/admin/rag-manage')
      } else {
        window.open('/rag-manage.html', '_blank')
      }
    },

    // 加载统计 + 分页聊天
    async fetchData() {
      if (!isAdmin()) {
        alert('无管理员权限')
        this.handleLogout()
        return
      }

      this.loading = true
      try {
        const [statsRes, chatPage] = await Promise.all([
          getAdminStats(),
          getAllChats({
            page: this.page,
            size: this.size
          })
        ])

        //
        this.stats = statsRes || {}

        this.chats = chatPage.records || []
        this.totalPages = Math.ceil(
            (chatPage.total || 0) / this.size
        )
      } catch (e) {
        console.error('管理员数据加载失败', e)
        alert(e.message || '加载失败')

        if (e.response?.status === 401) {
          this.handleLogout()
        }
      } finally {
        this.loading = false
      }
    },

    // 翻页
    changePage(newPage) {
      if (newPage < 1 || newPage > this.totalPages) return
      this.page = newPage
      this.fetchData()
    },

    // 退出登录
    handleLogout() {
      logout()
      if (this.$router) {
        this.$router.push('/login')
      } else {
        window.location.href = '/login.html'
      }
    },

    // 时间格式化
    formatDate(time) {
      if (!time) return '—'
      return formatTime(new Date(time))
    }
  },

  mounted() {
    if (!isAdmin()) {
      this.handleLogout()
      return
    }
    this.fetchData()
  }
}
</script>

<style scoped>
.admin-container {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
  background: #f8f9fa;
}

.admin-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.header-buttons {
  display: flex;
  gap: 10px;
}

.rag-manage-button {
  background: #28a745;
  color: #fff;
  border: none;
  padding: 8px 16px;
  border-radius: 6px;
  cursor: pointer;
}

.logout-button {
  background: #dc3545;
  color: #fff;
  border: none;
  padding: 8px 16px;
  border-radius: 6px;
  cursor: pointer;
}

.admin-stats {
  display: flex;
  gap: 20px;
  margin-bottom: 24px;
}

.stat-card {
  flex: 1;
  background: #fff;
  padding: 20px;
  border-radius: 8px;
  text-align: center;
}

.chat-history {
  background: #fff;
  padding: 20px;
  border-radius: 8px;
}

.chat-item {
  padding: 12px 0;
  border-bottom: 1px solid #eee;
}

.chat-info {
  display: flex;
  justify-content: space-between;
  color: #666;
  font-size: 13px;
  margin-bottom: 6px;
}

.pagination {
  margin-top: 16px;
  text-align: center;
}

.pagination button {
  margin: 0 6px;
  padding: 6px 12px;
}
</style>

