# CPT202 学术项目协作平台

![Vue.js](https://img.shields.io/badge/Vue.js-3.5-4FC08D?style=flat-square&logo=vue.js)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?style=flat-square&logo=spring-boot)
![H2 Database](https://img.shields.io/badge/数据库-H2-004481?style=flat-square)

这是一个专门为高校师生打造的**学术科研项目协作平台**。通过该平台，教师可以轻松发布项目，学生可以查看并申请感兴趣的科研机会，管理员则负责系统的整体运行与策略配置。

---

## 🚀 快速开始

### 1. 环境准备
在运行项目之前，请确保你的电脑已安装：
- **Java JDK 21**: 后端开发与运行环境。
- **Node.js (v20 或 v22)**: 前端开发与构建工具。
- **Git**: 用于克隆代码仓库。

### 2. 下载代码
```bash
git clone https://github.com/tokisaka23/CPT202-Group-Work.git
cd CPT202-Group-Work
```

### 3. 如何运行
本项目支持前后端一键启动服务：

```bash
# 1. 安装项目根目录依赖
npm install

# 2. 同时启动前后端服务
npm run dev
```

> **提示**：启动成功后，前端地址为 `http://localhost:5173`，后端地址为 `http://localhost:8080`。

---

## 🔑 测试账号

为了方便你快速了解系统，可以使用以下预置账号进行登录：

| 身份 | 用户名 | 密码 | 权限描述 |
|------|-----------|-----------|--------------------|
| **学生** | `kanon.zhang24` | `Password123!` | 浏览项目、提交申请、管理简历 |
| **教师** | `prof.wang` | `Password123!` | 创建项目、审核学生申请、发送面试 |

> **提示**：如果需要创建新账号，请在登录页面点击“注册”。

---

## 📂 目录结构

```bash
CPT202-Group-Work/
├── backend/                # 后端代码 (Spring Boot)
│   ├── src/main/java       # Java 业务逻辑
│   └── data/               # 数据库文件保存位置
├── frontend/               # 前端代码 (Vue 3)
│   └── cpt202-frontend/    # Vue 项目源码
├── 对项目的了解/            # 需求文档与设计草案
└── vue工作流/              # 前端开发规范文档
```

---

## 🛠️ 后台控制台

- **前端界面**: [http://localhost:5173](http://localhost:5173)
- **后端接口**: [http://localhost:8080/api](http://localhost:8080/api)
- **H2 数据库管理**: [http://localhost:8080/h2-console](http://localhost:8080/h2-console)
  - JDBC URL: `jdbc:h2:file:./data/appdb;AUTO_SERVER=TRUE;MODE=MYSQL`
  - 用户名: `sa` / 密码: (留空)

---

## ❓ 常见问题

**Q: 还需要安装 MySQL 吗？**
A: 不需要。项目内置了 H2 数据库，会自动在 `backend/data` 生成本地数据库文件，开箱即用。

**Q: `npm install` 报错怎么办？**
A: 请检查你的 Node.js 版本（建议 20 以上），并尝试使用镜像源（如 `npm config set registry https://registry.npmmirror.com`）后再试。

---
**祝你开发顺利！**
