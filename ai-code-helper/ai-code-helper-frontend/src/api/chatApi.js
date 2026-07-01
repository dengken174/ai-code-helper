// src/api/chatApi.js
import axios from 'axios'

// ========== 基础配置 ==========
// 后端接口基础地址（优先读取环境变量，无则用默认值）
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'

// 创建axios实例（统一配置请求）
const request = axios.create({
    baseURL: API_BASE_URL,
    timeout: 15000, // 请求超时时间
    headers: {
        'Content-Type': 'application/json;charset=utf-8'
    }
})

// ========== 请求拦截器（添加token、处理请求前逻辑） ==========
request.interceptors.request.use(
    (config) => {
        // 登录后自动携带token到请求头
        const token = localStorage.getItem('token')
        if (token) {
            config.headers.Authorization = `Bearer ${token}`
        }
        return config
    },
    (error) => {
        console.error('请求拦截器错误:', error)
        return Promise.reject(error)
    }
)

// ========== 响应拦截器（统一处理返回结果、错误） ==========
request.interceptors.response.use(
    (response) => {
        // 后端返回结构统一处理（假设后端返回 { code: 200, data: ..., msg: ... }）
        const res = response.data
        // 非200状态码视为失败
        if (res.code !== 200) {
            // 提示错误信息
            window.alert(res.msg || '请求失败')
            return Promise.reject(res)
        }
        // 只返回核心数据（简化前端使用）
        return res.data
    },
    (error) => {
        console.error('响应拦截器错误:', error)
        // 401未授权：自动跳登录页
        if (error.response?.status === 401) {
            localStorage.removeItem('token')
            localStorage.removeItem('isAdmin')
            window.location.href = '/login'
            window.alert('登录已过期，请重新登录')
        }
        // 网络错误/超时提示
        if (!error.response) {
            window.alert('网络异常，请检查连接')
        }
        return Promise.reject(error)
    }
)

// ========== 认证相关接口（登录/登出） ==========
/**
 * 用户登录
 * @param {string} username 用户名
 * @param {string} password 密码
 * @returns {Promise<{token: string, isAdmin: boolean}>}
 */
// 用户登录
// src/api/chatApi.js
export function loginUser(username, password) {
    // 改为通过params传递查询参数
    return request.post('/api/user/login', {}, {
        params: {
            username,
            password
        }
    })
}

// ========== AI聊天核心接口 ==========
/**
 * 使用 SSE 方式调用聊天接口
 * @param {number} memoryId 聊天室ID
 * @param {string} message 用户消息
 * @param {Function} onMessage 接收消息的回调函数
 * @param {Function} onError 错误处理回调函数
 * @param {Function} onClose 连接关闭回调函数
 * @returns {EventSource} 返回 EventSource 对象，用于手动关闭连接
 */
export function chatWithSSE(memoryId, message, onMessage, onError, onClose) {
    // 构建URL参数
    const params = new URLSearchParams({
        memoryId: memoryId,
        message: message
    })

    // 创建 EventSource 连接
    const eventSource = new EventSource(`${API_BASE_URL}/api/ai/chat?${params}`)

    // 处理接收到的消息
    eventSource.onmessage = function(event) {
        try {
            const data = event.data
            if (data && data.trim() !== '') {
                onMessage(data)
            }
        } catch (error) {
            console.error('解析消息失败:', error)
            onError && onError(error)
        }
    }

    // 处理错误
    eventSource.onerror = function(error) {
        console.log('SSE 连接状态:', eventSource.readyState)
        // 只有在连接状态不是正常关闭时才报错
        if (eventSource.readyState !== EventSource.CLOSED) {
            console.error('SSE 连接错误:', error)
            onError && onError(error)
        } else {
            console.log('SSE 连接正常结束')
        }

        // 确保连接关闭
        if (eventSource.readyState !== EventSource.CLOSED) {
            eventSource.close()
        }
    }

    // 处理连接关闭
    eventSource.onclose = function() {
        console.log('SSE 连接已关闭')
        onClose && onClose()
    }

    return eventSource
}

/**
 * 检查后端服务是否可用
 * @returns {Promise<boolean>} 返回服务是否可用
 */
export async function checkServiceHealth() {
    try {
        const response = await axios.get(`${API_BASE_URL}/health`, {
            timeout: 5000
        })
        return response.status === 200
    } catch (error) {
        console.error('服务健康检查失败:', error)
        return false
    }
}
// ========== 管理员专属接口 ==========

/**
 * 获取管理员统计数据（总对话数/活跃用户/今日对话）
 * @returns {Promise<{totalChats: number, activeUsers: number, todayChats: number}>}
 */
export function getAdminStats() {
    // 真实后端接口（有后端时启用）
    return request.get('/api/admin/stats');

    // 模拟数据（无后端时启用）
    // return new Promise(resolve => {
    //     setTimeout(() => {
    //         resolve({
    //             totalChats: 128,
    //             activeUsers: 36,
    //             todayChats: 18
    //         });
    //     }, 800);
    // });
}

/**
 * 获取所有用户聊天记录
 * @param {Object} params
 * @param {number} params.page - 当前页码
 * @param {number} params.size - 每页大小
 * @returns {Promise<Array<{id: number, createTime: string, lastMessage: string}>>}
 */
export function getAllChats({ page, size }) {
    // 真实后端接口（有后端时启用）
    return request.get('/api/admin/chats/page', {
        params: { page, size }
    });

    // 模拟数据（无后端时启用）
    // return new Promise(resolve => {
    //     setTimeout(() => {
    //         resolve([
    //             { id: 1, createTime: new Date().toLocaleString(), lastMessage: '怎么学Vue3？' },
    //             { id: 2, createTime: new Date().toLocaleString(), lastMessage: 'JavaScript闭包是什么？' },
    //             { id: 3, createTime: new Date().toLocaleString(), lastMessage: 'React和Vue哪个好？' }
    //         ]);
    //     }, 800);
    // });
}

// ========== 导出备用 ==========
export default request