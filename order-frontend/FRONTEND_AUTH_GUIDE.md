# 前端JWT认证配置说明

## ✅ 已完成的修改

### 1. **request.js** - HTTP请求拦截器
**文件**: `order-frontend/src/utils/request.js`

**功能**:
- ✅ 自动在所有请求头中添加 `Authorization: Bearer {token}`
- ✅ 捕获401错误(Token过期/无效)
- ✅ 自动清除Token并跳转到登录页

**关键代码**:
```javascript
// 请求拦截器 - 自动添加Token
request.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截器 - 处理401错误
if (error.response?.status === 401) {
  ElMessage.error('登录已过期,请重新登录')
  localStorage.removeItem('token')
  localStorage.removeItem('userInfo')
  router.push('/login')
}
```

---

### 2. **Login.vue** - 登录页面
**文件**: `order-frontend/src/views/Login.vue`

**功能**:
- ✅ 用户登录表单
- ✅ 用户注册对话框
- ✅ 登录成功后保存Token和用户信息
- ✅ 自动跳转到订单列表页

**登录流程**:
```javascript
const res = await login(loginForm)

if (res.success && res.data) {
  // 保存Token和用户信息
  localStorage.setItem('token', res.data.token)
  localStorage.setItem('userInfo', JSON.stringify({
    userId: res.data.userId,
    username: res.data.username,
    nickname: res.data.nickname
  }))
  
  // 跳转到订单列表页
  router.push('/orders')
}
```

---

### 3. **auth.js** - 认证API
**文件**: `order-frontend/src/api/auth.js`

**接口**:
- `login(data)` - 用户登录
- `register(data)` - 用户注册
- `getUserInfo(userId)` - 获取用户信息

---

### 4. **router/index.js** - 路由守卫
**文件**: `order-frontend/src/router/index.js`

**功能**:
- ✅ 添加登录页路由
- ✅ 路由守卫检查登录状态
- ✅ 未登录自动跳转到登录页
- ✅ 已登录访问登录页跳转到订单页

**路由配置**:
```javascript
{
  path: '/login',
  name: 'Login',
  component: () => import('@/views/Login.vue'),
  meta: { requiresAuth: false }
},
{
  path: '/orders',
  name: 'Orders',
  component: () => import('@/views/OrderList.vue'),
  meta: { requiresAuth: true }  // 需要登录
}

// 路由守卫
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  
  if (to.meta.requiresAuth && !token) {
    next('/login')  // 未登录跳转登录页
  } else if (to.path === '/login' && token) {
    next('/orders')  // 已登录跳转订单页
  } else {
    next()
  }
})
```

---

### 5. **OrderList.vue** - 订单列表页
**文件**: `order-frontend/src/views/OrderList.vue`

**修改点**:
- ✅ 显示当前登录用户信息
- ✅ 添加退出登录按钮
- ✅ 移除userId搜索框(后端自动使用当前用户ID)
- ✅ 查询订单时自动携带Token

**用户信息显示**:
```vue
<div class="user-info">
  <span>欢迎, {{ currentUser?.nickname || currentUser?.username }}</span>
  <el-button type="danger" size="small" @click="handleLogout">
    <el-icon><SwitchButton /></el-icon>
    退出登录
  </el-button>
</div>
```

**退出登录**:
```javascript
const handleLogout = () => {
  ElMessageBox.confirm('确定要退出登录吗?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
    ElMessage.success('已退出登录')
    router.push('/login')
  })
}
```

---

## 🎯 使用说明

### 1. 启动前端

```bash
cd D:\project\ticket\order-frontend
npm run dev
```

默认访问: http://localhost:3000

---

### 2. 首次访问

访问 http://localhost:3000 会自动跳转到 http://localhost:3000/login

---

### 3. 登录

**测试账号**(需要先启动base-service):
- 用户名: `admin`
- 密码: `123456`

或者:
- 用户名: `test`
- 密码: `123456`

---

### 4. 登录后

- 看到订单列表页面
- 顶部显示当前用户昵称
- 可以点击右上角"退出登录"

---

### 5. Token过期

如果Token过期(24小时),系统会:
1. 弹出提示"登录已过期,请重新登录"
2. 自动清除Token
3. 跳转到登录页

---

## 🔧 配置说明

### API代理配置

**文件**: `vite.config.js`

```javascript
server: {
  proxy: {
    '/api': {
      target: 'http://localhost:8081',  // 网关地址
      changeOrigin: true
    }
  }
}
```

所有 `/api/*` 请求会被代理到网关 `http://localhost:8081`

---

### Token存储

**位置**: `localStorage`

**存储内容**:
- `token` - JWT Token字符串
- `userInfo` - 用户信息JSON对象

**示例**:
```javascript
// 保存
localStorage.setItem('token', 'eyJhbGciOiJIUzI1NiJ9...')
localStorage.setItem('userInfo', JSON.stringify({
  userId: 1,
  username: 'admin',
  nickname: '管理员'
}))

// 读取
const token = localStorage.getItem('token')
const userInfo = JSON.parse(localStorage.getItem('userInfo'))

// 清除
localStorage.removeItem('token')
localStorage.removeItem('userInfo')
```

---

## 📊 请求流程示例

### 1. 用户登录

```
浏览器 → POST /api/auth/login → 网关 → base-service
                                    ↓
浏览器 ← { token, userId, username } ← 网关 ← base-service
         ↓
    保存到localStorage
```

---

### 2. 查询订单(自动携带Token)

```
浏览器 → GET /api/orders
         Authorization: Bearer xxx
         ↓
      网关(验证Token)
         ↓ X-User-Id: 1
      order-center
         ↓
浏览器 ← { orders: [...] }
```

---

### 3. Token过期

```
浏览器 → GET /api/orders
         Authorization: Bearer xxx(过期)
         ↓
      网关(验证失败)
         ↓ 401
浏览器 ← { code: 401, message: "无效的Token" }
         ↓
    自动跳转 /login
```

---

## ⚠️ 注意事项

### 1. 必须先启动后端服务

**启动顺序**:
1. base-service (端口8082) - 登录服务
2. order-center (端口8080) - 订单服务
3. api-gateway (端口8081) - 网关
4. order-frontend (端口3000) - 前端

---

### 2. 网关白名单

确保以下路径在网关白名单中(不需要Token):
- `/api/auth/login`
- `/api/auth/register`

已在 `JwtAuthGlobalFilter.java` 中配置。

---

### 3. 前端开发调试

如果需要查看Token信息,打开浏览器控制台:
```javascript
// 查看Token
console.log(localStorage.getItem('token'))

// 查看用户信息
console.log(JSON.parse(localStorage.getItem('userInfo')))

// 手动清除Token
localStorage.clear()
```

---

### 4. 跨域问题

前端通过Vite代理解决跨域,不需要额外配置。

**生产环境部署**时需要配置Nginx反向代理:
```nginx
location /api/ {
    proxy_pass http://gateway:8081/;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
}
```

---

## 🎨 界面预览

### 登录页
- 渐变背景
- 居中的登录卡片
- 用户名/密码输入框
- 登录/注册按钮

### 订单列表页
- 顶部显示欢迎信息和退出按钮
- 搜索栏(订单号、状态)
- 订单表格
- 分页组件

---

## 🚀 下一步优化

1. **添加Loading状态** - 登录时显示loading
2. **记住我功能** - 7天内自动登录
3. **忘记密码** - 密码重置功能
4. **个人中心** - 修改密码、个人信息
5. **权限控制** - 根据角色显示不同菜单

---

## 📦 相关文件清单

| 文件 | 说明 | 状态 |
|------|------|------|
| `src/utils/request.js` | HTTP拦截器 | ✅ 已修改 |
| `src/views/Login.vue` | 登录页面 | ✅ 已创建 |
| `src/api/auth.js` | 认证API | ✅ 已创建 |
| `src/router/index.js` | 路由配置+守卫 | ✅ 已修改 |
| `src/views/OrderList.vue` | 订单列表页 | ✅ 已修改 |
| `FRONTEND_AUTH_GUIDE.md` | 本文档 | ✅ 已创建 |

---

## ✨ 总结

✅ **已完成**:
- Token自动携带
- 401错误自动处理
- 登录/注册页面
- 路由守卫
- 用户信息显示
- 退出登录功能

🎯 **效果**:
- 用户体验流畅
- 安全性高
- 代码简洁易维护

🚀 **现在可以启动前端测试了!**
