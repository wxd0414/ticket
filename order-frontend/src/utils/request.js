import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

const request = axios.create({
  baseURL: '/api',
  timeout: 30000
})

// 请求拦截器 - 自动添加Token
request.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => {
    console.error('请求错误:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器 - 处理各种错误
request.interceptors.response.use(
  response => {
    return response.data
  },
  error => {
    const status = error.response?.status
    const data = error.response?.data
    
    // 处理401未授权错误(Token过期或无效)
    if (status === 401) {
      ElMessage.error('登录已过期,请重新登录')
      // 清除Token
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      // 跳转到登录页
      router.push('/login')
      return Promise.reject(error)
    }
    
    // 处理503服务不可用（熔断降级）
    if (status === 503) {
      const message = data?.message || '服务暂时不可用，请稍后重试'
      ElMessage.warning(message)
      console.warn('服务降级响应:', data)
      return Promise.reject(error)
    }
    
    // 处理429请求过多（限流）
    if (status === 429) {
      const message = data?.message || '请求过于频繁，请稍后重试'
      ElMessage.warning(message)
      return Promise.reject(error)
    }
    
    // 处理404
    if (status === 404) {
      ElMessage.error('请求的资源不存在')
      return Promise.reject(error)
    }
    
    // 处理500服务器错误
    if (status === 500) {
      const message = data?.message || '服务器内部错误'
      ElMessage.error(message)
      return Promise.reject(error)
    }
    
    // 其他错误：显示后端返回的具体消息
    const message = data?.message || error.message || '网络请求失败'
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

export default request
