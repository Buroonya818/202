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
  - **如果你没有下载过 npm**: 请前往 [Node.js 官网](https://nodejs.org/) 下载并安装 **LTS (Recommended For Most Users)** 版本。安装完成后，打开命令行输入 `node -v` 和 `npm -v` 检查是否成功。
- **Git**: 用于克隆代码仓库。

### 2. 下载与切换分支
```bash
# 克隆代码
git clone https://github.com/tokisaka23/CPT202-Group-Work.git
cd CPT202-Group-Work

# 切换到开发分支 (以 jiahao 分支为例)
git fetch              # 获取远程分支更新
git branch -a          # 查看所有可用分支
git stash              # 暂存如果你本地有未提交的修改 (避免冲突)
git checkout jiahao    # 切换到对应的功能分支
```

### 3. 如何运行

本项目需要先安装依赖，然后可以根据你的操作系统选择相应的启动方式。

#### 依赖安装 (所有系统)
```bash
# 1. 安装前端核心依赖 (必须在此目录下执行)
cd frontend/cpt202-frontend
npm install

# 2. 安装根目录工具 (用于一键启动)
cd ../..
npm install
```

#### 启动服务 (不同系统有差异)

**Windows 用户 (推荐使用一键启动)**
直接在项目根目录运行即可同时开启前后端：
```bash
npm run dev
```

**Mac / Linux 用户 (推荐分两个终端手动开启)**
由于 Mac 系统权限及 Shell 环境差异，建议开启**两个独立的终端窗口**分别启动：

- **终端窗口 1 (启动后端服务)**:
  ```bash
  cd backend
  chmod +x mvnw           # 仅首次运行需要
  ./mvnw spring-boot:run
  ```

- **终端窗口 2 (启动前端服务)**:
  ```bash
  cd frontend/cpt202-frontend
  npm run dev
  ```

> **提示**：启动成功后，前端地址为 `http://localhost:5173`，后端地址为 `http://localhost:8080`。如果 Mac 用户在一键启动时遇到 `Permission denied`，请按上述分终端方案操作。

---

## 🔑 测试账号

为了方便你快速了解系统，可以使用以下预置账号进行登录：

| 身份 | 用户名 | 密码 | 权限描述 |
|------|-----------|-----------|--------------------|
| **学生** | `kanon.zhang24` | `Password123!` | 浏览项目、提交申请、管理简历 |
| **教师** | `prof.wang` | `Password123!` | 创建项目、审核学生申请、发送面试 |

---

## 📂 目录结构

```bash
CPT202-Group-Work/
├── backend/                # 后端代码 (Spring Boot)
│   ├── src/main/java       # Java 业务逻辑
│   └── data/               # 数据库文件保存位置
├── frontend/               # 前端代码 (Vue 3)
│   └── cpt202-frontend/    # Vue 项目源码 (依赖需在此安装)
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

**Q: Mac/Linux 用户遇到 `Permission denied` 或 `mvnw.cmd: command not found`？**
A: 这是因为脚本权限或操作系统差异导致的，请尝试以下步骤：
1. **赋予执行权限**: 在项目根目录运行 `chmod -R 755 node_modules/.bin/` 和 `chmod +x backend/mvnw`。
2. **Node.js 缺失**: 如果提示 `zsh: command not found: npm`，说明你没装 Node.js。Mac 用户建议通过 [官网下载](https://nodejs.org/) 或使用 `brew install node` 安装。
3. **Conda 环境错误**: 如果看到 `Error while loading conda entry point`，这是你的 Conda 环境损坏了。建议**关闭当前终端**，打开一个全新的、非 Conda 的终端窗口（如原生的 Terminal 或 iTerm2）再操作。
4. **代理报错 (ECONNREFUSED)**: 如果看到 Vite 提示代理错误，通常是因为后端服务没跑起来。请确保后端控制台没有报错。

**Q: 登录后卡在 "Sign In" 页面，或者控制台报错无限重定向 (Infinite Redirect Loop)？**
A: 这是因为学生账号在数据库中缺少必填信息（如 `studentNo` 学号），导致前端路由判定“个人信息未完善”，从而陷入 `学生主页 <-> 资料补全页` 的死循环。
**解决办法**：系统已修复该路由拦截逻辑，并更新了 `backend/src/main/resources/init-data.json` 中的初始数据。如果你是在修复前运行的项目，请清空 `backend/data` 目录下的数据库文件并重启后端，系统会重新读取完整的初始化数据。或者你可以手动在 `init-data.json` 为其他测试账号添加 `"studentNo": "xxxxx"` 字段。

**Q: 登录后点击侧边栏菜单（如 `/student/hall` 项目大厅），页面无法跳转，感觉像是“网络问题”？**
A: 这不是网络问题，而是系统的安全拦截机制（路由守卫）。对于新注册或未完善资料的学生账号，在补全真实的学号、年级、专业等基础信息之前，系统会禁止你访问除了主面板 (`Dashboard`) 之外的任何核心业务页面，所有跨页面的跳转都会被重定向回来。
**解决办法**：在登录后自动弹出的“完善个人信息”窗口中，或进入右上角的个人中心 (Profile)，把必填信息补充完整并保存。资料完善后，系统会自动解除拦截，即可自由访问各个页面。

**Q: 如何让同一局域网内的其他设备（如手机、另一台电脑）访问该平台？**
A: Vite 前端配置了 `host: '0.0.0.0'`，原生支持局域网访问。只要其他设备和运行代码的电脑连在同一个 Wi-Fi 下，直接在浏览器中输入启动终端里提示的 Network IP（例如 `http://10.13.35.171:5173`）即可访问。系统的 API 请求会自动被代理到本地的后端服务，无需修改代码。

---
**祝你开发顺利！**
