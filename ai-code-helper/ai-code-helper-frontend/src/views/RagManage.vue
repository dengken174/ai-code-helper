<template>
  <div class="rag-container">
    <h2>RAG 知识库管理</h2>

    <!-- 新增文档 -->
    <div class="add-box">
      <input
          v-model="newDoc.title"
          placeholder="请输入文档标题"
          class="title-input"
      />

      <textarea
          v-model="newDoc.content"
          placeholder="请输入文档内容"
      />

      <button @click="addDoc">新增文档</button>
    </div>

    <!-- 文档表格 -->
    <table class="rag-table">
      <thead>
      <tr>
        <th>ID</th>
        <th>标题</th>
        <th>内容</th>
        <th>分段数</th>
        <th>状态</th>
        <th width="260">操作</th>
      </tr>
      </thead>
      <tbody>
      <tr v-for="item in list" :key="item.id">
        <td>{{ item.id }}</td>
        <td>{{ item.title }}</td>
        <td class="content">{{ item.content }}</td>
        <td>{{ item.segmentCount }}</td>
        <td>
          <span :class="item.isEnabled ? 'on' : 'off'">
            {{ item.isEnabled ? '启用' : '禁用' }}
          </span>
        </td>
        <td>
          <button @click="toggle(item)">
            {{ item.isEnabled ? '禁用' : '启用' }}
          </button>
          <button @click="embedding(item.id)">向量化</button>
          <button class="danger" @click="remove(item.id)">删除</button>
        </td>
      </tr>
      </tbody>
    </table>

    <!-- 分页 -->
    <div class="pager">
      <button :disabled="page === 1" @click="changePage(page - 1)">上一页</button>
      <span>第 {{ page }} 页</span>
      <button :disabled="page >= pages" @click="changePage(page + 1)">下一页</button>
    </div>
  </div>
</template>

<script>
import {
  getRagPage,
  addRagDocument,
  deleteRagDocument,
  enableRagDocument,
  embeddingRagDocument
} from '../api/ragApi'   // 👈 相对路径（避免 alias 问题）

export default {
  name: 'RagManage',

  data() {
    return {
      list: [],
      page: 1,
      size: 10,
      pages: 1,
      newDoc: {
        title: '',
        content: ''
      }
    }
  },

  methods: {
    async load() {
      const res = await getRagPage({
        page: this.page,
        size: this.size
      })
      this.list = res.records
      this.pages = res.pages
    },

    async addDoc() {
      if (!this.newDoc.title.trim()) {
        alert('请输入标题')
        return
      }
      if (!this.newDoc.content.trim()) {
        alert('请输入内容')
        return
      }

      await addRagDocument({
        title: this.newDoc.title,
        content: this.newDoc.content
      })

      this.newDoc.title = ''
      this.newDoc.content = ''
      this.load()
    },

    async remove(id) {
      if (!confirm('确认删除？')) return
      await deleteRagDocument(id)
      this.load()
    },

    async toggle(item) {
      await enableRagDocument(item.id, item.isEnabled ? 0 : 1)
      this.load()
    },

    async embedding(id) {
      await embeddingRagDocument(id)
      alert('已触发向量化')
      this.load()
    },

    changePage(p) {
      this.page = p
      this.load()
    }
  },

  mounted() {
    this.load()
  }
}
</script>

<style scoped>
.rag-container {
  padding: 20px;
}

.add-box {
  margin-bottom: 20px;
}

.title-input {
  width: 100%;
  margin-bottom: 8px;
  padding: 6px;
}

.add-box textarea {
  width: 100%;
  height: 80px;
}

.add-box button {
  margin-top: 8px;
}

.rag-table {
  width: 100%;
  border-collapse: collapse;
  margin-top: 20px;
}

.rag-table th,
.rag-table td {
  border: 1px solid #ddd;
  padding: 8px;
}

.content {
  max-width: 300px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.on { color: green; }
.off { color: red; }
.danger { color: red; }

.pager {
  margin-top: 16px;
}
</style>

