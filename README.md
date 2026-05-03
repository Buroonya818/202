# CPT202 Group Work 项目说明

最后更新：2026-05-03

这是一个 CPT202 学术项目协作平台，包含 Spring Boot 后端和 Vue 前端。当前代码已经按 1-9 个 Module 做了主要业务边界拆分，方便每位组员快速找到自己负责的前端页面、后端 controller 和 service。

重要说明：数据库目前还没有按 Module 确定归属。`entity`、`repository`、`enum`、`dto`、H2 schema 和本地运行数据库仍然是共享基础设施。不能因为某个 Module 的 service 读写某张表，就直接认为这张表属于该 Module。数据库归属需要以后单独设计和调整。

## 快速启动

### 环境要求

- Java 21
- Node.js `^20.19.0` 或 `>=22.12.0`
- npm
- Git

### 安装依赖

```powershell
cd frontend/cpt202-frontend
npm install

cd ../..
npm install
```

### 一键启动前后端

在项目根目录运行：

```powershell
npm run dev
```

启动后：

- 后端：`http://localhost:8080`
- 前端：`http://localhost:5173`

也可以分两个终端启动：

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

```powershell
cd frontend/cpt202-frontend
npm run dev
```

### 常用验证命令

```powershell
cd backend
.\mvnw.cmd -DskipTests compile
```

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

```powershell
git status --short
```

## 测试账号

种子数据来自 `backend/src/main/resources/init-data.json` 和后端 `DataLoader`。

| 身份 | 用户名 | 密码 | 可测试板块 |
| --- | --- | --- | --- |
| Student | `kanon.zhang24` | `Password123!` | 学生 dashboard、项目大厅、申请、Workspace、Showcase |
| Teacher | `prof.wang` | `Password123!` | 教师 dashboard、发布项目、申请处理、Workspace |
| Admin | `ADMIN` | `Xjtu2026!` | 管理员控制台和全局策略 |

## Module 分工总览

Module 拆分的目标是产品和业务归属清晰，不是数据库归属拆分。现有 public 前端 route path 和 public API path 在拆分时保持不变。

| Module | 负责人 | 负责板块 | 前端位置 | 后端位置 |
| --- | --- | --- | --- | --- |
| Module 1 | cj | 登录、注册、账号入口、密码找回 | `frontend/cpt202-frontend/src/views/module1/` | `backend/src/main/java/com/cpt202/backend/module1/` |
| Module 2 | 胡 | Profile 和学生/教师 Dashboard 读模型 | `frontend/cpt202-frontend/src/views/module2/` | `backend/src/main/java/com/cpt202/backend/module2/` |
| Module 3 | lby | BrowseProjects、项目大厅、收藏 | `frontend/cpt202-frontend/src/views/module3/` | `backend/src/main/java/com/cpt202/backend/module3/` |
| Module 4 | hao | 学生普通申请流程 | `frontend/cpt202-frontend/src/views/module4/` | `backend/src/main/java/com/cpt202/backend/module4/` |
| Module 5 | 徐 | 教师主申请处理、offer/reject、教师触发的申请状态变化 | `frontend/cpt202-frontend/src/views/module5/` | `backend/src/main/java/com/cpt202/backend/module5/` |
| Module 6 | lly | 教师端辅助工具：发布项目、面试排期、候选人资料 | `frontend/cpt202-frontend/src/views/module6/` | `backend/src/main/java/com/cpt202/backend/module6/` |
| Module 7 | 黄金龙 | 征集志愿 / second-round / collection-stage 规则 | 目前没有独立 `views/module7/` | `backend/src/main/java/com/cpt202/backend/module7/` |
| Module 8 | 邹嘉豪 | Workspace、Project Detail/Q&A、Past Showcase | `frontend/cpt202-frontend/src/views/module8/` | `backend/src/main/java/com/cpt202/backend/module8/` |
| Module 9 | bce | Admin 控制台、管理员策略、管理端审核 | `frontend/cpt202-frontend/src/views/module9/` | `backend/src/main/java/com/cpt202/backend/module9/` |

## 各 Module 详细说明

### Module 1：登录、注册和账号入口

负责人：cj

前端界面：

- `frontend/cpt202-frontend/src/views/module1/LoginView.vue`
- `frontend/cpt202-frontend/src/views/module1/RegisterView.vue`
- `frontend/cpt202-frontend/src/views/module1/ForgotPasswordDialog.vue`
- `frontend/cpt202-frontend/src/views/module1/authApi.js`
- `frontend/cpt202-frontend/src/views/module1/authRouting.js`

前端路由：

- `/login`
- `/register`

后端文件：

- `backend/src/main/java/com/cpt202/backend/module1/controller/AuthRegistrationController.java`
- `backend/src/main/java/com/cpt202/backend/module1/controller/AuthSessionController.java`
- `backend/src/main/java/com/cpt202/backend/module1/controller/PasswordRecoveryController.java`
- `backend/src/main/java/com/cpt202/backend/module1/service/AuthenticationService.java`
- `backend/src/main/java/com/cpt202/backend/module1/service/RegistrationService.java`
- `backend/src/main/java/com/cpt202/backend/module1/service/PasswordRecoveryService.java`

后端逻辑：

- 注册
- 登录、登出、当前会话
- `/api/auth/me`
- password hint
- security-question password recovery
- 登录后返回角色跳转信息

### Module 2：Profile 和 Dashboard

负责人：胡

前端界面：

- `frontend/cpt202-frontend/src/views/module2/student/StudentDashboard.vue`
- `frontend/cpt202-frontend/src/views/module2/student/StudentHomeView.vue`
- `frontend/cpt202-frontend/src/views/module2/student/StudentProfileView.vue`
- `frontend/cpt202-frontend/src/views/module2/teacher/TeacherDashboard.vue`
- `frontend/cpt202-frontend/src/views/module2/teacher/TeacherWelcomeView.vue`
- `frontend/cpt202-frontend/src/views/module2/teacher/TeacherProfileView.vue`

前端路由：

- `/student/dashboard`
- `/student/profile`
- `/teacher/dashboard`
- `/teacher/profile`

后端文件：

- `backend/src/main/java/com/cpt202/backend/module2/controller/AccountProfileController.java`
- `backend/src/main/java/com/cpt202/backend/module2/controller/DashboardController.java`
- `backend/src/main/java/com/cpt202/backend/module2/controller/StudentDelegatedReviewController.java`
- `backend/src/main/java/com/cpt202/backend/module2/service/ProfileService.java`
- `backend/src/main/java/com/cpt202/backend/module2/service/DashboardQueryService.java`
- `backend/src/main/java/com/cpt202/backend/module2/service/StudentDashboardQueryService.java`
- `backend/src/main/java/com/cpt202/backend/module2/service/TeacherDashboardQueryService.java`

后端逻辑：

- 学生和教师 profile 读取、更新
- 头像上传
- 学生简历上传、删除、默认简历选择
- 学生 dashboard 和 overview 读取
- 学生消息读取，消息映射复用 shared notification service
- 教师 dashboard 聚合读取
- 老的 student delegated reviews 兼容读取路径

主要 API：

- `/api/auth/profile...`
- `/api/flow/student/dashboard`
- `/api/flow/student/overview`
- `/api/flow/student/messages`
- `/api/flow/student/delegated-reviews`
- `/api/flow/teacher/dashboard`

### Module 3：BrowseProjects、项目大厅和收藏

负责人：lby

前端界面：

- `frontend/cpt202-frontend/src/views/module3/student/StudentHallView.vue`
- `frontend/cpt202-frontend/src/views/module3/student/StudentFavoritesView.vue`
- `frontend/cpt202-frontend/src/views/module3/teacher/TeacherBrowseProjectsView.vue`

前端路由：

- `/student/hall`
- `/student/favorites`
- `/teacher/browse-projects`

后端文件：

- `backend/src/main/java/com/cpt202/backend/module3/controller/BrowseProjectsStudentController.java`
- `backend/src/main/java/com/cpt202/backend/module3/controller/BrowseProjectsTeacherController.java`
- `backend/src/main/java/com/cpt202/backend/module3/controller/BrowseProjectsFlowCompatibilityController.java`
- `backend/src/main/java/com/cpt202/backend/module3/service/BrowseProjectsStudentQueryService.java`
- `backend/src/main/java/com/cpt202/backend/module3/service/BrowseProjectsTeacherQueryService.java`
- `backend/src/main/java/com/cpt202/backend/module3/service/BrowseProjectsQuerySupport.java`
- `backend/src/main/java/com/cpt202/backend/module3/service/BrowseProjectsFavoriteService.java`
- `backend/src/main/java/com/cpt202/backend/module3/service/BrowseProjectsApplicationService.java`

后端逻辑：

- 学生项目大厅列表、搜索、筛选、排序
- 学生收藏列表
- add favorite / remove favorite
- 教师 browse-projects 列表
- 兼容旧路径：`/api/flow/student/projects`、`/api/flow/student/favorites*`、`/api/flow/teacher/projects/browse`
- 项目大厅里和征集志愿相关的可见性、资格判断调用 Module 7
- quick apply 是 Module 3 的页面/API 入口，但真正创建申请委托给 Module 4

主要 API：

- `/api/browse-projects/student/...`
- `/api/browse-projects/teacher/...`
- legacy `/api/flow/student/projects`
- legacy `/api/flow/student/favorites...`
- legacy `/api/flow/teacher/projects/browse`

不属于 Module 3：

- Project Detail 和 Project Q&A 属于 Module 8。
- 申请状态机属于 Module 4 / Module 5 / Module 7。

### Module 4：学生普通申请流程

负责人：hao

前端界面：

- `frontend/cpt202-frontend/src/views/module4/student/StudentTrackerView.vue`
- `frontend/cpt202-frontend/src/views/module4/student/StudentOfferView.vue`

前端路由：

- `/student/tracker`
- `/student/offer`

后端文件：

- `backend/src/main/java/com/cpt202/backend/module4/controller/StudentApplicationController.java`
- `backend/src/main/java/com/cpt202/backend/module4/service/StudentApplicationService.java`

后端逻辑：

- 学生申请列表
- 学生申请 summary
- 学生提交普通申请
- 学生撤回单个申请
- 学生撤回全部 pending 申请
- 学生接受/拒绝面试
- 学生接受/拒绝 offer
- 学生端 withdrawn display type 和 accepted-offer 状态展示映射

主要 API：

- `/api/flow/student/applications`
- `/api/flow/student/application-summary`
- `/api/flow/student/applications/{applicationId}/withdraw`
- `/api/flow/student/applications/withdraw-all`
- `/api/flow/student/applications/{applicationId}/interview-response`
- `/api/flow/student/applications/{applicationId}/offer-response`

跨模块关系：

- BrowseProjects quick apply 调用 Module 4 创建申请。
- second-round mode 和 one-preference 规则调用 Module 7。
- second-round application creation/write 委托 Module 7，public path 仍然是 `/api/flow/student/applications`。
- 接受 offer 后的 membership side effect 调用 shared `ApplicationMembershipSupportService`。

### Module 5：教师主申请处理

负责人：徐

前端界面：

- `frontend/cpt202-frontend/src/views/module5/teacher/TeacherApplicationsView.vue`

前端路由：

- `/teacher/applications`
- `/teacher/projects` 重定向到 `/teacher/applications`

后端文件：

- `backend/src/main/java/com/cpt202/backend/module5/controller/TeacherApplicationDecisionController.java`
- `backend/src/main/java/com/cpt202/backend/module5/controller/DelegatedOfferDecisionController.java`
- `backend/src/main/java/com/cpt202/backend/module5/service/TeacherApplicationDecisionService.java`

后端逻辑：

- 教师普通 offer / reject 决策
- 教师触发的 interview invite / schedule 状态写入，供 Module 6 页面入口复用
- delegated offer 兼容路径
- second-round direct acceptance 委托 Module 7
- accepted member 相关 side effect 委托 shared membership support

主要 API：

- `/api/flow/teacher/offers`
- `/api/flow/student/delegated/offers`

### Module 6：教师辅助工具

负责人：lly

前端界面：

- `frontend/cpt202-frontend/src/views/module6/teacher/TeacherPublishProjectView.vue`
- `frontend/cpt202-frontend/src/views/module6/teacher/TeacherInterviewView.vue`
- `frontend/cpt202-frontend/src/views/module6/teacher/TeacherCandidateProfileView.vue`

前端路由：

- `/teacher/applications/publish`
- `/teacher/applications/interview`
- `/teacher/applications/candidates/:applicationId`

后端文件：

- `backend/src/main/java/com/cpt202/backend/module6/controller/TeacherApplicationToolsController.java`
- `backend/src/main/java/com/cpt202/backend/module6/service/TeacherApplicationToolsService.java`
- `backend/src/main/java/com/cpt202/backend/module6/service/TeacherProjectPublishService.java`

后端逻辑：

- 教师发布项目
- 教师面试排期页面入口
- 单个 interview invite 兼容入口
- 候选人 profile / resume review 页面所需数据入口

主要 API：

- `/api/flow/teacher/projects`
- `/api/flow/teacher/schedule`
- `/api/flow/teacher/applications/{applicationId}/interview`

跨模块关系：

- publish-project 写操作属于 Module 6。
- interview invitation / scheduling 状态变化属于教师触发的申请状态机，因此委托 Module 5。

### Module 7：征集志愿 / Second Round / Collection Stage

负责人：黄金龙

前端界面：

- 目前没有独立的 `frontend/cpt202-frontend/src/views/module7/` 文件夹。
- Module 7 的功能嵌在其他模块页面里：
  - 管理员 second-round 页面在 Module 9
  - 教师 applications 页面在 Module 5
  - 学生 hall/favorites 在 Module 3
  - 学生 tracker/offer 申请状态展示在 Module 4

后端文件：

- `backend/src/main/java/com/cpt202/backend/module7/controller/SecondRoundCollectionController.java`
- `backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundCollectionService.java`

后端逻辑：

- 教师为未满员项目开启 second-round collection
- 管理员初始化 second-round 时，实际状态变更逻辑由 Module 7 执行
- 学生 second-round eligibility
- 学生 one-preference 规则
- student second-round application creation/write delegated from Module 4
- BrowseProjects 使用的 second-round 项目可见性判断
- vacancy count
- 教师 direct acceptance of second-round applications

主要 API：

- `/api/flow/teacher/projects/{projectCode}/second-round-request`

边界说明：

- Module 7 没有独立前端文件夹不是遗漏，而是因为它的可见入口嵌入在学生、教师、管理员页面里。
- special requests 不自动归入 Module 7。当前 admin second-round 页面明确说明 special request 保持原流程，不并入征集志愿。

### Module 8：Workspace、Project Detail/Q&A 和 Showcase

负责人：邹嘉豪

前端界面：

- `frontend/cpt202-frontend/src/views/module8/student/StudentWorkspaceView.vue`
- `frontend/cpt202-frontend/src/views/module8/teacher/TeacherWorkspaceView.vue`
- `frontend/cpt202-frontend/src/views/module8/teacher/TeacherWorkspaceProjectView.vue`
- `frontend/cpt202-frontend/src/views/module8/shared/StudentProjectDetailView.vue`
- `frontend/cpt202-frontend/src/views/module8/shared/SharedShowcaseView.vue`

前端路由：

- `/student/workspace`
- `/teacher/workspace`
- `/teacher/workspace/projects/:projectCode`
- `/student/projects/:projectCode`
- `/teacher/projects/:projectCode`
- `/student/showcase`
- `/teacher/showcase`

后端文件：

- `backend/src/main/java/com/cpt202/backend/module8/controller/WorkspaceController.java`
- `backend/src/main/java/com/cpt202/backend/module8/controller/ProjectDetailController.java`
- `backend/src/main/java/com/cpt202/backend/module8/controller/ShowcaseController.java`
- `backend/src/main/java/com/cpt202/backend/module8/service/WorkspaceService.java`
- `backend/src/main/java/com/cpt202/backend/module8/service/ProjectDetailService.java`
- `backend/src/main/java/com/cpt202/backend/module8/service/ShowcaseService.java`

后端逻辑：

- student workspace read
- teacher workspace read
- Workspace artifact upload
- poster upload
- project summary save
- final artifact selection
- poster publication decision
- closure survey
- open evaluation stage
- student/teacher project evaluation
- accepted member termination request
- teacher termination decision
- project detail read
- project Q&A read
- student submit question
- teacher answer question
- showcase dashboard
- like/unlike showcase project

跨模块关系：

- Workspace 的 accepted-member termination approval 会调用 shared `ApplicationMembershipSupportService` 同步 membership count。
- admin second-round initialization、admin special-request approval、admin Q&A moderation 不属于 Module 8。

### Module 9：Admin 控制台和管理员策略

负责人：bce

前端界面：

- `frontend/cpt202-frontend/src/views/module9/admin/AdminDashboard.vue`
- `frontend/cpt202-frontend/src/views/module9/admin/AdminWelcomeView.vue`
- `frontend/cpt202-frontend/src/views/module9/admin/AdminAccountsView.vue`
- `frontend/cpt202-frontend/src/views/module9/admin/AdminSecondRoundView.vue`
- `frontend/cpt202-frontend/src/views/module9/admin/AdminBlindRecruitingView.vue`
- `frontend/cpt202-frontend/src/views/module9/admin/AdminQaModerationView.vue`
- `frontend/cpt202-frontend/src/views/module9/admin/AdminRecommendationView.vue`
- `frontend/cpt202-frontend/src/views/module9/admin/AdminSpecialRequestsView.vue`
- `frontend/cpt202-frontend/src/views/module9/admin/AdminOperationLogsView.vue`
- `frontend/cpt202-frontend/src/views/module9/admin/AdminSettingsView.vue`
- `frontend/cpt202-frontend/src/views/module9/admin/useAdminDashboard.js`

前端路由：

- `/admin/overview`
- `/admin/accounts`
- `/admin/second-round`
- `/admin/blind-recruiting`
- `/admin/qa-moderation`
- `/admin/recommendation`
- `/admin/special-requests`
- `/admin/logs`
- `/admin/settings`

后端文件：

- `backend/src/main/java/com/cpt202/backend/module9/controller/AdminController.java`
- `backend/src/main/java/com/cpt202/backend/module9/service/AdminPolicyService.java`
- `backend/src/main/java/com/cpt202/backend/module9/service/EmergencyNoticeService.java`

后端逻辑：

- admin dashboard
- account management
- global second-round initialization entry point
- blind recruiting policy
- recommendation policy
- Q&A moderation
- special-request admin list and decision entry points
- operation log view
- emergency notice publish/state
- CSV export entry points

主要 API：

- `/api/admin/...`

跨模块关系：

- Admin second-round route 属于 Module 9，但 second-round 状态变更委托 Module 7。
- `NoticeController` 是学生/教师消费 notice 的 shared controller，但底层调用 Module 9-owned `EmergencyNoticeService`。

## Shared 和暂未拆分区域

下面这些区域目前有意保持 shared，或者还没有正式归给某个 Module：

- `backend/src/main/java/com/cpt202/backend/shared/controller/FlowNotificationController.java`
- `backend/src/main/java/com/cpt202/backend/shared/controller/NoticeController.java`
- `backend/src/main/java/com/cpt202/backend/shared/controller/QaController.java`
- `backend/src/main/java/com/cpt202/backend/shared/controller/SpecialProjectRequestController.java`
- `backend/src/main/java/com/cpt202/backend/shared/service/ActionRateLimitService.java`
- `backend/src/main/java/com/cpt202/backend/shared/service/ApplicationMembershipSupportService.java`
- `backend/src/main/java/com/cpt202/backend/shared/service/ApplicationPhaseResolver.java`
- `backend/src/main/java/com/cpt202/backend/shared/service/FlowNotificationService.java`
- `backend/src/main/java/com/cpt202/backend/shared/service/OperationLogService.java`
- `backend/src/main/java/com/cpt202/backend/shared/service/QaService.java`
- `backend/src/main/java/com/cpt202/backend/shared/service/SpecialProjectRequestService.java`
- `frontend/cpt202-frontend/src/views/StudentSupportView.vue`
- `frontend/cpt202-frontend/src/views/TeacherSupportView.vue`
- `frontend/cpt202-frontend/src/views/StudentSettingsView.vue`
- `frontend/cpt202-frontend/src/views/TeacherSettingsView.vue`

当前分类：

- Flow notifications 是 TRUE_SHARED，因为多个 Module 都会写 OperationLog，最后映射成通知。
- OperationLog、rate limit、application phase display、membership side effect 属于 shared support logic。
- Public support Q&A 和 student special requests 还在 root/shared surface，admin 审核和决策入口在 Module 9。
- Student/teacher settings 页面还在 root-level route target，没有正式纳入某个 Module。

## 数据库归属状态

数据库尚未按 Module 拆分。

不要因为某个 Module 的 service 使用了某张表，就把这张表标记为该 Module 所有。以下区域目前仍然是共享基础设施：

- `backend/src/main/java/com/cpt202/backend/entity/`
- `backend/src/main/java/com/cpt202/backend/repository/`
- `backend/src/main/java/com/cpt202/backend/enums/`
- `backend/src/main/java/com/cpt202/backend/dto/`
- `backend/src/main/resources/application.yml`
- `backend/src/main/resources/init-data.json`
- H2 runtime files under `backend/data/`
- uploaded runtime files under `backend/uploads/`

当前运行数据库：

- H2 file database
- JDBC URL: `jdbc:h2:file:./data/appdb;AUTO_SERVER=TRUE;MODE=MYSQL`
- H2 console: `http://localhost:8080/h2-console`
- username: `sa`
- password: empty

除非团队明确批准某次 runtime-data 操作，否则不要 stage、删除、清理：

- `backend/data/appdb.*`
- `backend/uploads/**`

当前数据库结构请看 `ai_memory/database_structure_current.md`。根目录的 `database.md` 和 `database_schema.md` 是历史参考，可能已经落后于当前实体和 Workspace/outcome 设计。

## 新人文件结构速查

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
|       |-- module1/                  # cj, auth/account entry
|       |-- module2/                  # 胡, profile/dashboard
|       |-- module3/                  # lby, BrowseProjects
|       |-- module4/                  # hao, student applications
|       |-- module5/                  # 徐, teacher decisions
|       |-- module6/                  # lly, teacher secondary tools
|       |-- module7/                  # 黄金龙, second round
|       |-- module8/                  # 邹嘉豪, Workspace/detail/showcase
|       |-- module9/                  # bce, admin
|       |-- shared/
|       |   |-- controller/            # shared consumer/support controllers
|       |   `-- service/               # TRUE_SHARED/support services
|       |-- entity/                   # shared database entities
|       |-- repository/               # shared repositories
|       |-- dto/                      # shared DTOs
|       |-- enums/                    # shared enums
|       |-- config/
|       |-- exception/
|       `-- util/
|-- frontend/
|   `-- cpt202-frontend/
|       |-- package.json
|       |-- vite.config.js
|       |-- public/posters/
|       `-- src/
|           |-- router/index.js       # public frontend routes
|           |-- lib/api.js            # Axios API client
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
|-- project_introduction_for_teammates/
`-- frontend/cpt202-frontend/website_template/student_web/
```

## 如何追踪一个功能

优先从真实可见页面开始，而不是从数据库或全局搜索开始：

```text
frontend route -> Vue view -> API call -> backend controller -> backend service -> shared entity/repository
```

常用入口：

- 前端路由：`frontend/cpt202-frontend/src/router/index.js`
- 前端 API client：`frontend/cpt202-frontend/src/lib/api.js`
- 后端模块包：`backend/src/main/java/com/cpt202/backend/moduleX/`
- 后端 shared support：`backend/src/main/java/com/cpt202/backend/shared/service/`
- 数据库结构地图：`ai_memory/database_structure_current.md`
- 当前交接板：`ai_memory/short_term.md`

## Module 开发规则

- 不要随意改 public frontend route path。
- 不要随意改 public API path。
- Module 拆分不等于数据库拆分。
- 不要为了某个 Module 方便，就把 shared entity/repository/DTO 移到该 Module。
- 优先使用 `backend/src/main/java/com/cpt202/backend/moduleX/controller/` 和 `moduleX/service/` 表达模块归属。
- TRUE_SHARED service 要少而明确。
- 改哪个业务流，就验证哪个业务流。

## 参考文档

- `AGENTS.md`：AI 进入项目时先读的入口说明。
- `ai_memory/long_term.md`：稳定项目地图和约束。
- `ai_memory/short_term.md`：当前交接板。
- `ai_memory/development_workflow.md`：模块拆分和清理流程。
- `ai_memory/database_structure_current.md`：当前数据库地图。
- `ai_memory/legacy_docs.md`：旧根目录文档状态说明。
