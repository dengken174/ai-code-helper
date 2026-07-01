// src/utils/auth.js
export function login(token, isAdmin = false) {
  localStorage.setItem('token', token)
  if (isAdmin) {
    localStorage.setItem('isAdmin', 'true')
  } else {
    localStorage.removeItem('isAdmin')  // 确保非管理员时移除该项
  }
}

export function logout() {
  localStorage.removeItem('token')
  localStorage.removeItem('isAdmin')
}

export function isAuthenticated() {
  return !!localStorage.getItem('token')
}

export function isAdmin() {
  return localStorage.getItem('isAdmin') === 'true'  // 判断是否为管理员
}

export function getAuthHeader() {
  return {
    'Authorization': `Bearer ${localStorage.getItem('token')}`
  }
}
