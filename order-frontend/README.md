# 订单管理系统前端

基于 Vue 3 + Element Plus 构建的机票订单管理前端应用。

## 技术栈

- **Vue 3** - 渐进式 JavaScript 框架
- **Vite** - 下一代前端构建工具
- **Element Plus** - 基于 Vue 3 的组件库
- **Vue Router** - 官方路由管理器
- **Axios** - HTTP 客户端
- **Day.js** - 轻量级日期处理库

## 项目结构

```
order-frontend/
├── src/
│   ├── api/              # API 接口
│   │   └── order.js      # 订单相关接口
│   ├── router/           # 路由配置
│   │   └── index.js
│   ├── utils/            # 工具函数
│   │   └── request.js    # Axios 封装
│   ├── views/            # 页面组件
│   │   └── OrderList.vue # 订单列表页
│   ├── App.vue           # 根组件
│   └── main.js           # 入口文件
├── index.html
├── vite.config.js        # Vite 配置
└── package.json
```

## 快速开始

### 1. 安装依赖

```bash
cd order-frontend
npm install
```

### 2. 启动开发服务器

```bash
npm run dev
```

访问: http://localhost:3000

### 3. 构建生产版本

```bash
npm run build
```

## 功能特性

### ✅ 已实现

1. **订单列表展示**
   - 表格显示订单信息
   - 支持分页
   - 点击行查看详情

2. **搜索过滤**
   - 按订单号搜索
   - 按用户ID搜索
   - 按订单状态筛选

3. **订单操作**
   - 查看订单详情
   - 取消订单
   - 删除订单

4. **UI/UX**
   - 响应式设计
   - 中文界面
   - 加载状态提示
   - 操作确认对话框

### 🚧 待实现

- 新建订单表单
- 批量操作
- 导出Excel
- 订单统计图表

## API 代理配置

开发环境下,API请求会代理到后端服务:

```javascript
// vite.config.js
server: {
  port: 3000,
  proxy: {
    '/api': {
      target: 'http://localhost:8081', // order-center 服务地址
      changeOrigin: true
    }
  }
}
```

**注意**: 确保 order-center 后端服务已启动在 8081 端口。

## 订单状态说明

| 状态码 | 状态名称 | 标签颜色 |
|--------|----------|----------|
| 0      | 待支付   | Info(灰色) |
| 1      | 已支付   | Warning(橙色) |
| 2      | 已出票   | Primary(蓝色) |
| 3      | 已完成   | Success(绿色) |
| 4      | 已取消   | Danger(红色) |
| 5      | 已退款   | Info(灰色) |

## 模拟数据

如果后端API未就绪,系统会自动使用模拟数据展示。

修改 `OrderList.vue` 中的 `getMockOrders()` 函数可以自定义模拟数据。

## 样式定制

项目使用 Element Plus 默认主题,可以通过以下方式定制:

### 方式一: CSS 变量

```css
:root {
  --el-color-primary: #409eff;
  --el-color-success: #67c23a;
  /* ... */
}
```

### 方式二: SCSS 变量

创建 `src/styles/variables.scss`:

```scss
$--color-primary: #409eff;
$--color-success: #67c23a;
```

## 浏览器支持

- Chrome >= 87
- Firefox >= 78
- Safari >= 14
- Edge >= 88

## 部署

### Nginx 配置示例

```nginx
server {
    listen 80;
    server_name your-domain.com;
    
    root /usr/share/nginx/html;
    index index.html;
    
    location / {
        try_files $uri $uri/ /index.html;
    }
    
    # API 代理
    location /api/ {
        proxy_pass http://localhost:8081/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

## 常见问题

### 1. 页面空白

检查:
- 是否正确安装了依赖
- 控制台是否有报错
- 后端服务是否启动

### 2. API 请求失败

检查:
- `vite.config.js` 中的代理配置
- 后端服务地址和端口是否正确
- CORS 配置

### 3. 样式错乱

检查:
- Element Plus 是否正确引入
- CSS 文件是否正常加载

## 开发规范

### 命名规范

- 组件名: PascalCase (如 `OrderList.vue`)
- 文件名: camelCase (如 `order.js`)
- 变量名: camelCase (如 `orderList`)
- 常量名: UPPER_SNAKE_CASE (如 `API_BASE_URL`)

### 代码风格

遵循 ESLint + Prettier 配置(需额外配置)。

## 更新日志

### v1.0.0 (2026-06-19)

- ✅ 初始版本发布
- ✅ 订单列表页面
- ✅ 搜索和过滤功能
- ✅ 订单详情查看
- ✅ 订单取消和删除

## 许可证

MIT
