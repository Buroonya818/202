# CPT202 前端项目

本项目是 CPT202 学术协作平台的前端部分，基于 **Vue 3 + Vite** 构建。

## 🛠️ 环境要求

- **Node.js**: v20.0.0+ 或 v22.0.0+
- **IDE 推荐**: [VS Code](https://code.visualstudio.com/) + [Vue - Official 插件](https://marketplace.visualstudio.com/items?itemName=Vue.volar)

## 🚀 开发环境启动

1.  **安装依赖**:
    ```bash
    npm install
    ```

2.  **启动服务**:
    ```bash
    npm run dev
    ```

3.  **访问地址**:
    项目默认启动在 [http://localhost:5173](http://localhost:5173)。

## 📦 项目构建

如果你需要打包项目以供部署：
```bash
npm run build
```

## 📂 项目结构

- `src/components`: 通用 UI 组件
- `src/views`: 页面级别组件 (学生、教师、管理员各模块)
- `src/stores`: Pinia 状态管理 (用户登录、申请状态等)
- `src/router`: 路由配置
- `src/lib`: 工具类与 Axios 拦截器设置

## 🔧 开发规范

本项目目前采用 Vue 3 组合式 API (Composition API)。修改样式时，请优先使用全局变量或 Element Plus 的主题配置。

---

> 更多关于整个项目（含后端）的运行说明，请参考[项目根目录的 README](../../README.md)。
