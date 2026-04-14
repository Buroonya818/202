# CPT202-Group-Work 仓库结构分析

## 1. 整体架构概述
当前仓库是一个典型的前后端分离（Full-Stack）项目，包含一个基于 **Java Spring Boot** 的后端服务和一个基于 **Vue 3 + Vite** 的前端单页面应用。根目录通过 `package.json` 管理前后端服务的并发启动。

## 2. 核心技术栈
### 前端 (`frontend/cpt202-frontend/`)
- **核心框架:** Vue 3
- **构建工具:** Vite
- **状态管理:** Pinia
- **路由管理:** Vue Router
- **UI 组件库:** Element Plus
- **网络请求:** Axios

### 后端 (`backend/`)
- **核心语言与框架:** Java 21, Spring Boot 3.5.11
- **构建工具:** Maven 
- **数据访问与数据库:** Spring Data JPA, H2 Database (开发阶段常用数据库)
- **安全与身份认证:** Spring Security, io.jsonwebtoken (JWT Token Authentication)
- **开发效率辅助:** Lombok, Springdoc (Swagger/OpenAPI 文档)

## 3. 目录与文件结构解析

```text
d:\01_Workspace\code\CPT202-Group-Work\
├── backend/                         # 后端 Spring Boot 项目根目录
│   ├── src/main/java/com/cpt202/    # 后端 Java 源代码目录
│   ├── pom.xml                      # Maven 依赖配置文件
│   ├── mvnw / mvnw.cmd              # Maven Wrapper
│   └── data/ / target/              # 运行数据或编译产出目录
│
├── frontend/                        # 前端项目承载目录
│   └── cpt202-frontend/             # 具体的 Vue 3 前端工程
│       ├── src/                     # 前端源代码 (App.vue, main.js)
│       │   ├── assets/              # 静态资源
│       │   ├── components/          # Vue 通用组件
│       │   ├── views/               # 页面级路由组件
│       │   ├── router/              # Vue Router 路由配置
│       │   ├── stores/              # Pinia 状态管理
│       │   ├── composables/         # Vue3 组合式 API (Hooks)
│       │   └── lib/                 # 工具类或第三方封装
│       ├── package.json             # 前端项目依赖与脚本
│       └── vite.config.js           # Vite 配置文件
│
├── package.json                     # ★ 根目录工程流管理配置
├── 所有人的pdi.md                   # ★ 核心需求文档 (Product Backlog Items)
└── 工具/                            # 工具或补充资料缓存目录
```

## 4. 关键文件详细说明

### `所有人的pdi.md`
这是整个项目最核心的**需求说明和敏捷开发待办清单**。里面按模块详细划分为：
1. **Module 1**: 用户鉴权与管理 (注册/登录/分权限路由)
2. **Module 2**: 学生档案与仪表盘 (档案完善/收藏项目)
3. **Module 3**: 项目发布与学术管理 (教师端发项目/状态变更)
4. **Module 5**: 面试预约与录取管理 (申请人筛选/下发面试)
5. **Module 6**: 学生录取与注册流程 (接受/拒绝/48小时倒计时)
6. **Module 7**: 候补阶段与名额分配 (Vacancy Allocation)
7. **Module 8**: 全局管理与进阶政策 (盲筛/后台管控)
8. **Module 9**: 项目展示与互评 (问答社区/往期优秀项目)

### 根目录的 `package.json`
包含了用于便捷开发的一键启动脚本（利用 `concurrently` 库）：
```json
"scripts": {
  "start:front": "cd frontend/cpt202-frontend && npm run dev",
  "start:back": "cd backend && mvnw.cmd spring-boot:run",
  "dev": "concurrently ... \"npm run start:back\" \"npm run start:front\""
}
```
这意味着在项目根目录下只需要执行 `npm run dev`，就可以同时在后台跑起 Spring Boot 并且在前端跑起 Vite 调试服务。

## 5. 项目运行指南
1. 确保系统安装了 **Node.js** (适配 v20 或 v22 以上) 和 **JDK 21**。
2. 在 `frontend/cpt202-frontend` 下运行过 `npm install` 或者是根目录拥有相应的依赖。
3. 在**项目根目录**运行：
   ```bash
   npm run dev
   ```
4. 如果一切顺利，后端会监听在 `localhost` 的某个端口（比如 8080），前端会默认暴露在 `localhost:5173`。
