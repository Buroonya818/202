# CPT202 学术项目协作平台 - 项目概览

## 1. 项目简介

CPT202是一个基于前后端分离架构的学术项目协作平台，用于大学师生之间的科研项目申请、审核和管理。系统实现了完整的项目申请流程，支持学生、教师、管理员三种角色，提供中英文双语界面。

**项目状态**：已完成开发，可正常运行

---

## 2. 技术栈

### 2.1 前端技术

| 技术 | 版本 | 用途 |
|------|------|------|
| Vue | 3.5.29 | 前端框架 |
| Element Plus | 2.13.5 | UI组件库 |
| Pinia | 3.0.4 | 状态管理 |
| Vue Router | 5.0.3 | 路由管理 |
| Axios | 1.13.6 | HTTP客户端 |
| Vite | 7.3.1 | 构建工具 |

### 2.2 后端技术

| 技术 | 版本 | 用途 |
|------|------|------|
| Spring Boot | 3.5.11 | 应用框架 |
| Spring Data JPA | - | ORM框架 |
| Spring Security Crypto | - | 密码加密 |
| JJWT | 0.12.7 | JWT实现 |
| H2 Database | - | 嵌入式数据库 |
| Lombok | - | 代码简化 |

---

## 3. 系统功能

### 3.1 学生端功能

学生端包含11个完整页面，实现了项目申请的全流程管理：

| 功能模块 | 页面 | 说明 |
|---------|------|------|
| 仪表盘 | StudentDashboard | 侧边栏导航、通知中心 |
| 首页 | StudentHomeView | 个性化主页、推荐项目 |
| 项目大厅 | StudentHallView | 项目浏览、搜索、筛选 |
| 项目详情 | StudentProjectDetailView | 查看项目完整信息 |
| 申请追踪 | StudentTrackerView | 查看申请状态、撤回申请 |
| 我的收藏 | StudentFavoritesView | 管理收藏的项目 |
| 工作空间 | StudentWorkspaceView | 查看已录取的项目 |
| 录取通知 | StudentOfferView | 查看并接受/拒绝Offer |
| 个人资料 | StudentProfileView | 编辑个人信息、上传简历 |
| 设置 | StudentSettingsView | 系统偏好设置 |
| 帮助 | StudentSupportView | 使用帮助文档 |

**核心功能**：
- 浏览和搜索科研项目
- 提交项目申请，选择简历并填写申请理由
- 实时追踪申请状态（审核中、待面试、已录取等）
- 响应教师发送的面试邀请
- 接受或拒绝录取Offer
- 收藏感兴趣的项目
- 管理个人资料和简历

### 3.2 教师端功能

教师端包含7个完整页面，实现了项目管理与申请审核：

| 功能模块 | 页面 | 说明 |
|---------|------|------|
| 仪表盘 | TeacherDashboard | 侧边栏导航、通知中心 |
| 首页 | TeacherWelcomeView | 数据概览 |
| 申请审批 | TeacherApplicationsView | 查看并审核学生申请 |
| 项目管理 | TeacherProjectsView | 创建和编辑项目 |
| 工作空间 | TeacherWorkspaceView | 查看已录取学生 |
| 设置 | TeacherSettingsView | 个人设置 |
| 帮助 | TeacherSupportView | 使用帮助文档 |

**核心功能**：
- 创建、编辑、发布科研项目
- 查看所有学生申请
- 审核申请，发送面试邀请
- 为学生安排面试时间
- 批量发放录取通知
- 查看已录取的学生列表

### 3.3 管理员端功能

管理员端包含9个完整页面，实现了系统管理功能：

| 功能模块 | 页面 | 说明 |
|---------|------|------|
| 仪表盘 | AdminDashboard | 侧边栏导航 |
| 系统总览 | AdminWelcomeView | 查看系统运行状态 |
| 账户管理 | AdminAccountsView | 管理所有用户账户 |
| 二轮征集 | AdminSecondRoundView | 控制二轮申请流程 |
| 盲审设置 | AdminBlindRecruitingView | 开启/关闭盲审模式 |
| 问答审核 | AdminQaModerationView | 审核社区内容 |
| 推荐策略 | AdminRecommendationView | 配置推荐算法 |
| 特殊请求 | AdminSpecialRequestsView | 处理特殊申请 |
| 操作日志 | AdminOperationLogsView | 查看系统操作记录 |
| 系统设置 | AdminSettingsView | 配置系统参数 |

### 3.4 通用功能

- **用户认证**：注册、登录、JWT身份认证
- **密码安全**：BCrypt加密、密保问题找回
- **通知系统**：紧急通知、流程状态通知
- **双语支持**：中英文界面切换
- **响应式设计**：支持桌面端和移动端

---

## 4. 系统架构

### 4.1 整体架构

```
┌─────────────────────────────────────────┐
│            前端层 (Vue 3)               │
│  学生端 / 教师端 / 管理员端             │
└───────────────┬─────────────────────────┘
                │ REST API
┌───────────────┴─────────────────────────┐
│          后端层 (Spring Boot)           │
│  Controller / Service / Repository      │
└───────────────┬─────────────────────────┘
                │ JPA
┌───────────────┴─────────────────────────┐
│         数据库层 (H2 Database)           │
└─────────────────────────────────────────┘
```

### 4.2 目录结构

**后端 (backend/)**
```
backend/
├── src/main/java/com/cpt202/backend/
│   ├── config/          # 配置类
│   ├── controller/      # REST控制器
│   ├── dto/            # 数据传输对象
│   ├── entity/         # JPA实体
│   ├── enums/          # 枚举类型
│   ├── repository/     # 数据访问层
│   ├── service/        # 业务逻辑层
│   └── util/           # 工具类
└── src/main/resources/
    ├── application.yml # 应用配置
    └── data/           # 数据文件
```

**前端 (frontend/cpt202-frontend/)**
```
frontend/cpt202-frontend/
├── src/
│   ├── components/     # 可复用组件
│   ├── composables/    # 组合式函数
│   ├── lib/           # 工具库
│   ├── router/        # 路由配置
│   ├── stores/        # Pinia状态管理
│   └── views/         # 页面组件
├── public/            # 静态资源
└── vite.config.js    # Vite配置
```

---

## 5. 数据库设计

系统使用H2文件数据库，包含16个核心数据表：

| 表名 | 说明 |
|------|------|
| account | 账户信息 |
| student | 学生详细信息 |
| teacher | 教师详细信息 |
| project | 项目信息 |
| application | 申请记录 |
| project_member | 项目成员 |
| project_question | 项目相关问题 |
| project_like | 项目点赞 |
| favorite_project | 收藏项目 |
| qa_post | 问答帖子 |
| emergency_notice | 紧急通知 |
| operation_log | 操作日志 |
| system_policy_settings | 系统策略 |
| special_project_request | 特殊申请 |
| action_rate_limit_record | 操作频率限制 |
| evaluation | 评价记录 |

---

## 6. API接口

### 6.1 认证接口

| 接口 | 方法 | 说明 |
|------|------|------|
| /api/auth/register | POST | 用户注册 |
| /api/auth/login | POST | 用户登录 |
| /api/auth/me | GET | 获取当前用户信息 |
| /api/auth/profile | POST | 更新个人信息 |
| /api/auth/profile/resume | POST | 上传简历 |
| /api/auth/reset-password | POST | 重置密码 |

### 6.2 流程控制接口

| 接口 | 方法 | 说明 |
|------|------|------|
| /api/flow/student/dashboard | GET | 学生仪表盘 |
| /api/flow/teacher/dashboard | GET | 教师仪表盘 |
| /api/flow/student/applications | POST | 提交申请 |
| /api/flow/student/favorites/{code} | POST | 添加收藏 |
| /api/flow/student/applications/{id}/withdraw | POST | 撤回申请 |
| /api/flow/student/applications/{id}/interview-response | POST | 响应面试 |
| /api/flow/student/applications/{id}/offer-response | POST | 响应Offer |

### 6.3 管理员接口

| 接口 | 方法 | 说明 |
|------|------|------|
| /api/admin/dashboard | GET | 管理员仪表盘 |
| /api/admin/accounts | GET | 账户列表 |
| /api/admin/notice/publish | POST | 发布通知 |
| /api/admin/logs | GET | 操作日志 |

---

## 7. 快速开始

### 7.1 环境要求

- Node.js 20.19.0+ 或 22.12.0+
- Java 21
- Maven 3.6+

### 7.2 启动项目

```bash
# 安装依赖
npm install
cd backend && ./mvnw.cmd install

# 同时启动前后端
npm run dev
```

### 7.3 访问地址

- 前端：http://localhost:5173
- 后端API：http://localhost:8080/api
- H2控制台：http://localhost:8080/h2-console

---

## 8. 开发规范

### 8.1 代码规范

- **Java**：遵循Google Java Style Guide
- **Vue**：使用Composition API，组件命名使用PascalCase
- **API**：遵循RESTful设计规范

### 8.2 Git提交规范

```
<type>(<scope>): <subject>

feat: 新功能
fix: Bug修复
docs: 文档更新
style: 代码格式
refactor: 重构
test: 测试
chore: 构建/工具
```

---

## 9. 项目统计

| 统计项 | 数量 |
|-------|------|
| 前端页面 | 27个 |
| 后端接口 | 59个 |
| 数据库表 | 16个 |
| 代码行数 | 约15,000行 |

---

**文档版本**：2.0
**更新日期**：2026-04-18
