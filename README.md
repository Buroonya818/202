# CPT202 Group Work 项目说明

最后更新：2026-05-03

这个仓库是一个课程项目协作平台，技术上是：

- 前端：Vue 3 + Vite
- 后端：Spring Boot + Java 21 + Maven
- 数据库：本地 H2 文件数据库

从产品上看，它不是一个单页小作业，而是一条完整业务链：

学生登录 -> 完善资料 -> 浏览项目 -> 提交申请 -> 面试 -> offer -> 加入项目组 -> 进入 Workspace -> 上传成果 / 评价 / 退出申请 -> 最终展示
教师登录 -> 发布项目 -> 查看申请 -> 安排面试 -> 发 offer -> 管理项目成员 -> 处理退出 -> 查看成果
管理员登录 -> 管理账号和策略 -> 开启第二轮征集志愿 -> 管理 Q&A / 通知 / 日志

这个 README 的目标不是讲所有细节，而是帮助第一次接手这个项目的同学，尤其是没有写过全栈、甚至没怎么接触过 MVC 的同学，快速知道：

- 这个项目怎么跑起来
- 我负责的模块在哪里
- 一个功能从前端到后端是怎么串起来的
- 自己能改哪里，不能乱改哪里
- 如果完全没头绪，应该先看文档还是先用 Codex / AI

---

## 0. 必读：核心业务流程图

所有参与这个项目的同学，尤其是负责学生申请、教师申请处理、征集志愿、Workspace、管理员控制台的同学，都应该先看下面两份流程图文档。

- 通俗版：`workflow/ApplicationFlow/application_state_machine_readable_flowcharts.md`
- 技术版：`workflow/ApplicationFlow/application_state_machine_flowcharts.md`

建议阅读顺序：

1. 先看通俗版，理解学生端、教师端、管理员端分别点了什么按钮，页面会跳到哪里，状态会怎么变。
2. 再看技术版，理解数据库里的 `ApplicationStatus`、展示用的 `ApplicationPhase`、普通志愿、征集志愿、录取后退出之间的状态机关系。

这两份文档是当前项目最核心的业务地图。以后改申请流、offer、面试、征集志愿、退出项目、Workspace 成员关系之前，先对照这两份图确认自己改的是哪条状态转移，不要只凭页面文案或单个接口猜业务规则。

---

## 1. 如果你以前没写过全栈，先这样理解这个项目

### 1.1 这不是传统模板式 MVC，而是“前后端分离 + 分层后端”

你可以先把它理解成下面这条链：

```text
浏览器路由 -> Vue 页面 -> API 请求 -> Spring Controller -> Service -> Entity / Repository -> 数据库
```

更通俗一点：

- `router` 决定用户访问哪个页面
- `Vue view` 是用户看到的页面
- `API 请求` 把页面操作发给后端
- `Controller` 接住 HTTP 请求
- `Service` 处理真正的业务逻辑
- `Repository / Entity` 负责读写数据库

所以如果你要找“一个功能到底在哪”，最稳的方式不是全局瞎搜，而是顺着这条链往下找。

### 1.2 在这个项目里，最常见的追踪顺序

```text
前端路由 -> 对应的 Vue 页面 -> 页面里调用的 API / composable -> 后端 controller -> 后端 service -> repository / entity
```

比如你负责学生申请相关页面，你应该先看：

1. 前端 route 是什么
2. 对应的 Vue 文件在哪里
3. 这个页面调用了哪个 API
4. 后端哪个 controller 接了这个 API
5. controller 把逻辑交给了哪个 service
6. service 最后改了哪些状态、表、记录

---

## 2. 新人 30 分钟上手流程

如果你几乎没写过这个项目，建议不要一上来就改代码。先按下面顺序走。

### 第一步：先跑起来

环境要求：

- Java 21
- Node.js `^20.19.0` 或 `>=22.12.0`
- npm
- Git

安装依赖：

```powershell
cd frontend/cpt202-frontend
npm install

cd ../..
npm install
```

一键启动前后端：

```powershell
npm run dev
```

启动后默认地址：

- 后端：`http://localhost:8080`
- 前端：`http://localhost:5173`

也可以分开启动：

```powershell
#Windows
cd backend
.\mvnw.cmd spring-boot:run
#Mac或Linux
cd backend
chmod +x mvnw           # 仅首次运行需要
./mvnw spring-boot:run
```

```powershell
cd frontend/cpt202-frontend
npm run dev
```

### 第二步：用测试账号登录，先体验流程

种子数据主要来自：

- `backend/src/main/resources/init-data.json`
- 后端 `DataLoader`

测试账号：

| 身份 | 用户名 | 密码 | 推荐先看什么 |
| --- | --- | --- | --- |
| Student | `kanon.zhang24` | `Password123!` | dashboard、项目大厅、申请、Workspace、Showcase |
| Teacher | `prof.wang` | `Password123!` | dashboard、发布项目、申请处理、Workspace |
| Admin | `ADMIN` | `Xjtu2026!` | 管理员控制台、全局策略、Q&A 管理 |

如果你完全不懂代码，先不要急着看仓库。先登录系统，走一遍你负责模块对应的真实页面。先知道“这个功能给用户看起来是什么样”，再去找代码。

### 第三步：确认自己负责哪个模块

这个项目当前按产品和业务责任拆成 9 个模块。你先明确自己是哪一个模块，不要一上来就从数据库或 shared 目录开始看。

### 第四步：只追一个小功能

第一次上手时，建议只追一个最小功能闭环，比如：

- 登录按钮点下去之后发生了什么
- 学生在项目大厅点开项目详情之后调用了哪些接口
- 教师在申请列表里点一次操作按钮，状态怎么变化

只追一条链，你会快很多。

---

## 3. 模块边界总览

下面这张表是新人最该先看的表。

| Module | 负责人 | 负责内容 | 前端主要目录 | 后端主要目录 |
| --- | --- | --- | --- | --- |
| Module 1 | cj | 登录、注册、账号认证、找回密码 | `frontend/cpt202-frontend/src/views/module1/` | `backend/src/main/java/com/cpt202/backend/module1/` |
| Module 2 | 胡 | Dashboard、Profile、学生/教师个人资料 | `frontend/cpt202-frontend/src/views/module2/` | `backend/src/main/java/com/cpt202/backend/module2/` |
| Module 3 | 黄金龙 | Browse Projects hall, student favorites, and teacher project browsing | `frontend/cpt202-frontend/src/views/module3/` | `backend/src/main/java/com/cpt202/backend/module3/` |
| Module 4 | hao | Student application flow, including student-side second-round submission | `frontend/cpt202-frontend/src/views/module4/` | `backend/src/main/java/com/cpt202/backend/module4/` |
| Module 5 | xu | Teacher application decisions, teacher-side second-round opening, and direct acceptance | `frontend/cpt202-frontend/src/views/module5/` | `backend/src/main/java/com/cpt202/backend/module5/` |
| Module 6 | lly | 教师端辅助工具：发布项目、面试安排、候选人资料 | `frontend/cpt202-frontend/src/views/module6/` | `backend/src/main/java/com/cpt202/backend/module6/` |
| Module 7 | 黄金龙 | Display pages only: Project Detail/Q&A and Past Showcase | `frontend/cpt202-frontend/src/views/module7/` | `backend/src/main/java/com/cpt202/backend/module7/` |
| Module 8 | 邹嘉豪 | Workspace | `frontend/cpt202-frontend/src/views/module8/` | `backend/src/main/java/com/cpt202/backend/module8/` |
| Module 9 | bce | 管理员后台、全局策略、管理员治理 | `frontend/cpt202-frontend/src/views/module9/` | `backend/src/main/java/com/cpt202/backend/module9/` |

### 重要理解

- 这里的模块划分是“产品边界”划分，不是“数据库归属”划分。
- 也就是说，一个模块拥有某个页面和某个 controller/service，并不代表它“拥有某张表”。
- 当前数据库层仍然基本是共享基础设施，不要因为某个 service 用到某张表，就说那张表完全归属于某个模块。

---

## 4. 每个模块应该怎么上手

如果你知道自己是哪个模块的负责人，最稳的上手方式是下面这样。

### 4.1 先找页面

先打开你模块对应的前端目录，例如：

- `frontend/cpt202-frontend/src/views/module4/`
- `frontend/cpt202-frontend/src/views/module8/`
- `frontend/cpt202-frontend/src/views/module9/`

看一眼里面有哪些 `.vue` 文件，它们大概率就是用户真实能看到的页面。

### 4.2 再看路由

然后去看：

- `frontend/cpt202-frontend/src/router/index.js`

确认这些页面对应的 route 是什么。这样你就知道一个页面是从哪里进入的。

### 4.3 再找接口

页面里通常会调用 API。常见入口包括：

- `frontend/cpt202-frontend/src/lib/api.js`
- 某个模块本地的 API helper
- `composables/` 里的数据读取逻辑

你的目标是找到：这个页面到底调了哪个后端路径。

### 4.4 再找后端入口

找到了 API path 之后，再去对应模块找：

- `controller/`
- `service/`

一个简单理解是：

- `controller` 决定“哪个 URL 由我接”
- `service` 决定“这件事的业务规则怎么处理”

### 4.5 最后再看共享逻辑和数据库

只有当你已经追到了 service，才建议继续看：

- `backend/src/main/java/com/cpt202/backend/shared/`
- `backend/src/main/java/com/cpt202/backend/entity/`
- `backend/src/main/java/com/cpt202/backend/repository/`

否则一开始就看 shared 和 entity，很容易被全局复杂度淹没。

---

## 5. 这个项目里的“边界感”非常重要

很多新人最容易犯的错不是不会写代码，而是不知道哪些东西可以动，哪些东西不要乱动。

### 5.1 默认不要随便改这些

- 不要随便改 public route path
- 不要随便改 public API path
- 不要因为自己模块方便，就把 shared entity / repository / DTO 硬搬到自己模块里
- 不要随便 stage 或删除 `backend/data/appdb.*`
- 不要随便 stage 或删除 `backend/uploads/**`

### 5.2 当前共享区在哪里

现在一些跨模块支持逻辑明确放在：

- `backend/src/main/java/com/cpt202/backend/shared/controller/`
- `backend/src/main/java/com/cpt202/backend/shared/service/`

这些通常包括：

- 通知
- 日志
- membership side effect
- phase resolver
- rate limit
- 某些 support / notice / special request 入口

如果你改的是跨模块行为，不要只盯着自己的 module 目录，shared 很可能也会被影响。

### 5.3 数据库仍然是共享基础设施

当前数据库相关目录：

- `backend/src/main/java/com/cpt202/backend/entity/`
- `backend/src/main/java/com/cpt202/backend/repository/`
- `backend/src/main/resources/application.yml`
- `backend/src/main/resources/init-data.json`

当前本地数据库：

- H2 file database
- JDBC URL: `jdbc:h2:file:./data/appdb;AUTO_SERVER=TRUE;MODE=MYSQL`
- H2 console: `http://localhost:8080/h2-console`
- username: `sa`
- password: empty

如果你要理解数据库当前结构，请优先看：

- `ai_memory/database_structure_current.md`
- `workflow/DatabaseRedesign/current_database_entity_structure_relationships.md`：当前数据库总结，包含总览版 ER 图、分组图和实体关系说明。

不要只看根目录历史文档 `database.md` 和 `database_schema.md`，它们可能已经落后。

---

## 6. 推荐的“改一个需求”的实际流程

如果老师、队友或自己想改一个需求，推荐按这个顺序走。

### 情况 A：你只懂一点前端

1. 先登录系统，走一遍对应页面
2. 找到 route 和 `.vue` 文件
3. 先看这个页面调了哪些 API
4. 不懂后端时，至少先把接口路径和参数整理出来
5. 再去找 controller/service，理解状态变化

### 情况 B：你只懂一点后端

1. 不要先从 service 猜业务
2. 先看这个功能对应哪个前端页面
3. 搞清楚这个按钮是从哪里点下来的
4. 再追到 API path 和 controller
5. 再看 service 和数据库逻辑

### 情况 C：你几乎不懂全栈

最推荐的第一步不是直接写代码，而是先做“追踪和解释”：

1. 找到一个真实页面
2. 找到它调用的 API
3. 找到 controller
4. 找到 service
5. 用自己的话写出“这个功能是怎么跑通的”

只要你能把这五步说清楚，你就已经比“只会瞎改代码”安全很多了。

---

## 7. 完全没头绪时，到底先看文档还是先用 Codex / AI

最稳的答案是：**先看文档建立方向，再用 Codex / AI 帮你读代码和解释局部，不要一上来就让 AI 整个乱改。**

### 7.1 先看的文档

推荐阅读顺序：

1. `README.md`
2. `project_introduction_for_teammates/01_平台功能介绍与重构基线.md`
3. `project_introduction_for_teammates/02_全流程功能线总结.md`
4. `ai_memory/long_term.md`
5. `ai_memory/short_term.md`
6. `ai_memory/database_structure_current.md`

如果你是负责报告或整理思路，还可以看：

- `project_introduction_for_teammates/05_软件设计与工程实践_详细说明.md`
- `project_introduction_for_teammates/06_软件设计与工程实践_提纲版.md`

### 7.2 Codex / AI 最适合帮你的地方

如果你不熟项目，AI 最适合帮你做这些事：

- 解释某个页面的调用链
- 帮你从 route 追到 controller/service
- 帮你总结某个模块边界
- 帮你检查某个改动可能影响哪些地方
- 帮你先写测试思路、验证步骤、commit 描述

### 7.3 不建议一上来就让 AI 做的事

- 不要一句“帮我把整个模块重构了”
- 不要在没搞清边界时让 AI 改 shared 或数据库
- 不要不验证就直接接受 AI 输出

### 7.4 比较安全的提问方式

如果你要用 Codex / AI，尽量问小一点、明确一点。

例如：

- “帮我解释 `StudentWorkspaceView.vue` 到后端 service 的调用链”
- “我负责 module4，学生点击申请按钮后，后端状态是怎么变化的”
- “这个接口 `/api/flow/student/applications` 在 second-round 模式下和普通模式有什么区别”
- “请只帮我分析，不要改代码”

这种问法比“帮我把整个项目看懂”要高效很多。

---

## 8. 团队协作建议

这个项目真实踩过一些坑，所以这里直接写得实用一点。

### 8.1 改动前

- 先确认你改的是哪个模块
- 先确认这个功能是不是会碰到 shared
- 先确认是不是会影响状态机

### 8.2 分支建议

- 一条分支只做一个小主题
- 不要让分支活太久
- 改共享热点文件前，先和相关人对齐

### 8.3 commit 建议

提交信息至少让别人看得懂你改了什么，例如：

- `feat(module4): add student application validation`
- `fix(module8): correct workspace exit status display`
- `docs(readme): add teammate onboarding guide`

### 8.4 状态机沟通建议

application、interview、offer、second-round 这些流程，如果有争议，不要只靠聊天说。
优先画流程图，用 Draw.io 这种工具把下面几件事画清楚：

- 谁能点哪个按钮
- 点完之后状态怎么变
- 哪些角色会受到影响
- 正常志愿和 second-round 下是否一样

---

## 9. 常用验证命令

后端 compile：

```powershell
cd backend
.\mvnw.cmd -DskipTests compile
```

前端 build：

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

查看当前改动：

```powershell
git status --short
```

对于复杂业务，build/compile 通过不等于功能正确。
如果你改的是申请流程、second-round、Workspace、管理员策略这类核心逻辑，最好额外跑对应测试或做一次冒烟验证。

---

## 10. 项目结构速查

```text
CPT202-Group-Work/
|-- AGENTS.md
|-- README.md
|-- package.json
|-- ai_memory/
|   |-- README.md
|   |-- long_term.md
|   |-- short_term.md
|   |-- development_workflow.md
|   |-- database_structure_current.md
|   `-- legacy_docs.md
|-- backend/
|   |-- pom.xml
|   |-- data/                         # 本地 H2 runtime 文件，不属于任何 Module
|   |-- uploads/                      # 本地上传文件，不属于任何 Module
|   |-- src/main/resources/
|   |   |-- application.yml
|   |   `-- init-data.json
|   `-- src/main/java/com/cpt202/backend/
|       |-- module1/
|       |-- module2/
|       |-- module3/
|       |-- module4/
|       |-- module5/
|       |-- module6/
|       |-- module7/
|       |-- module8/
|       |-- module9/
|       |-- shared/
|       |   |-- controller/
|       |   `-- service/
|       |-- entity/
|       |-- repository/
|       |-- dto/
|       |-- enums/
|       |-- config/
|       |-- exception/
|       `-- util/
|-- frontend/
|   `-- cpt202-frontend/
|       |-- package.json
|       |-- vite.config.js
|       |-- public/posters/
|       `-- src/
|           |-- router/index.js
|           |-- lib/api.js
|           |-- stores/
|           |-- composables/
|           `-- views/
|               |-- module1/
|               |-- module2/
|               |-- module3/
|               |-- module4/
|               |-- module5/
|               |-- module6/
|               |-- module8/
|               |-- module9/
|               |-- StudentSupportView.vue
|               |-- TeacherSupportView.vue
|               |-- StudentSettingsView.vue
|               `-- TeacherSettingsView.vue
|-- workflow/
`-- project_introduction_for_teammates/
```

---

## 11. 最后一句给新人的建议

第一次接手这个项目时，不要想着“我先把整个仓库看懂”。
更有效的方法是：

1. 先找到自己负责的模块
2. 先跑起来并登录体验
3. 先追一条小功能链
4. 先知道边界，再动代码
5. 文档看方向，Codex / AI 看局部解释，最后自己本地验证

这样上手速度会快很多，也更不容易把共享逻辑改坏。
