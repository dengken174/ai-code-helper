<template>
  <button 
    class="logout-btn" 
    @click="handleLogout"
  >
    退出登录
  </button>
</template>

<script setup>
import { useRouter } from 'vue';
import { ElMessage } from 'element-plus'; // 若使用Element Plus

const router = useRouter();

const handleLogout = () => {
  // 清除本地存储的登录状态
  localStorage.removeItem('token');
  localStorage.removeItem('userInfo');
  
  // 调用后端退出接口
  // await api.logout();
  
  ElMessage.success('退出登录成功');
  router.push('/login'); // 跳转到登录页
};
</script>

<style scoped>
.logout-btn {
  padding: 6px 12px;
  background-color: #f56c6c;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
}

.logout-btn:hover {
  background-color: #e45151;
}
</style>