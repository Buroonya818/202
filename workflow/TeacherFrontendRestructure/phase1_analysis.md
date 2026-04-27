# Phase 1 事实发现 - TeacherFrontendRestructure

> 这不是开发执行单。  
> 这份文档只记录当前已确认事实、技术现状、风险和边界。  
> 如果后续用户口述与本文冲突，以用户最新口述为准。  
> 没有确认的内容一律写 `TODO_CONFIRM`，不要脑补。

## 0. 本轮目标
- 在尽量不改既有功能和后端逻辑的前提下，重组教师端前端页面结构。
- 把 `Applications` 内部当前的嵌套功能拆成二级页。
- 把教师端旧 `Project Hall` 的项目状态/二轮控制并入 `Applications`。
- 将教师端当前的 `Settings` 拆成 `Profile` 和独立 `Settings`。
- 明确将 `Workspace` 排除在本轮范围外。

## 1. 用户已确认的业务事实
- 事实 1：教师端侧边栏里的 `Settings` 要改名为 `Profile`。
- 事实 2：当前混在教师 `Settings` 里的语言切换，要拆成独立侧边栏项 `Settings`，与学生端语义保持一致。
- 事实 3：教师端侧边栏要新增全局页 `Browse Projects` 和 `Past Showcase`。
- 事实 4：教师端 `Applications` 里的“安排面试”不能继续只是同页功能板块，要改成独立二级页。
- 事实 5：`Publish Project` 也要独立成二级页。
- 事实 6：教师查看学生档案/简历时，要跳到独立页面；右侧直接内嵌 PDF，过长时页面内滚动；没有 PDF 时显示“没有查找到学生的简历”。
- 事实 7：候选人页右上角按钮文案保持英文风格，顺序固定为 `Interview`、`Reject`、`Offer`。
- 事实 8：教师端旧 `Project Hall` 当前真正承担的“项目容量 / 当前成员 / Offer 情况 / 是否开启二轮征集”功能，不再单独占一个主导航页，要并入 `Applications`。
- 事实 9：`Project Hall` 本身不是教师项目管理页；它的语义应是浏览当前开放项目。
- 事实 10：`Workspace` 本轮先不改。
- 事实 11：教师问卷调查功能先暂停，不进入本轮。
- 事实 12：教师端所有进入项目详情页的场景，底部都要有 QV；学生端只有提问能力，教师端只有回答能力。
- 事实 13：本轮优先做前端页面调整，尽量不要改现有页面功能和后端逻辑，把影响控制到最小。

## 2. 当前真实技术现状

### 2.1 实际生效路由
- `/teacher/applications` -> `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`
- `/teacher/projects` -> `frontend/cpt202-frontend/src/views/TeacherProjectsView.vue`
- `/teacher/settings` -> `frontend/cpt202-frontend/src/views/TeacherSettingsView.vue`
- `/teacher/workspace` -> `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue`
- `/teacher/showcase` -> `frontend/cpt202-frontend/src/views/SharedShowcaseView.vue`
- `/teacher/projects/:projectCode` -> `frontend/cpt202-frontend/src/views/StudentProjectDetailView.vue`

### 2.2 当前页面实际职责
- `TeacherApplicationsView.vue`
  - 当前同时承载申请列表、发布项目、安排面试、候选人档案 overlay。
  - 当前“查看档案”不是独立路由，而是页内 overlay。
  - 当前 PDF 简历通过 `window.open(url, '_blank')` 新标签打开。
- `TeacherProjectsView.vue`
  - 当前承载项目容量、当前成员、Offer 上限 / 已发 Offer、二轮申请、委派 reviewer 等项目级管理能力。
  - 这部分正是用户要求迁移到 `Applications` 的内容。
- `TeacherSettingsView.vue`
  - 当前同时承载个人资料编辑和语言切换。
- `StudentProjectDetailView.vue`
  - 当前教师路由和学生路由共用这一个项目详情组件。
  - 当前 QV 模板里教师端通过 `!isTeacher` 被整个隐藏。

### 2.3 已有可复用接口
- `GET /api/flow/teacher/dashboard`
- `POST /api/flow/teacher/projects`
- `POST /api/flow/teacher/schedule`
- `POST /api/flow/teacher/offers`
- `POST /api/flow/teacher/projects/{projectCode}/second-round-request`
- `POST /api/flow/teacher/projects/{projectCode}/delegate`
- `GET /api/flow/showcase`
- `GET /api/flow/student/projects/{projectCode}`
- `GET /api/flow/student/projects/{projectCode}/questions`
- `POST /api/flow/student/projects/{projectCode}/questions`
- `GET /auth/me`
- `POST /auth/profile`

### 2.4 已知后端能力缺口
- `Browse Projects`
  - 现有可用的开放项目列表接口是 `GET /api/flow/student/projects`。
  - 该接口服务层要求 `Student account required`。
  - 结论：教师端不能直接复用这个接口做真实的开放项目浏览。
- QV 教师回答
  - `ProjectQuestion` 实体和 `ProjectQuestionResponse` 已有 `answer`、`answeredAt` 字段。
  - 但当前没有找到教师提交回答的 Controller / Service 接口。
  - 结论：教师端“只回答”不是纯前端即可闭环的能力。

## 3. 当前不符合需求的点
- 问题 1：教师端侧边栏 `Project Hall` 的语义与用户要求的 `Browse Projects` 不一致。
- 问题 2：教师端当前只有一个 `Settings` 页，实际混合了 `Profile` 和语言设置。
- 问题 3：`Applications` 把发布项目、安排面试、候选人档案都做成了同页嵌套态，不是独立二级页。
- 问题 4：候选人简历通过新标签页打开，和“在当前页面右侧内嵌展示”的需求冲突。
- 问题 5：候选人页右上角按钮缺少 `Reject`，顺序也不对。
- 问题 6：教师端旧 `Project Hall` 独立存在，但用户要求把其核心功能并入 `Applications`。
- 问题 7：教师进入项目详情页后看不到 QV，更谈不上“只回答”。

## 4. 可直接复用的东西
- 可复用 1：`GET /api/flow/teacher/dashboard`
  - 适合继续作为 `Applications` 的主数据源。
  - 可承接申请列表和项目级状态块。
- 可复用 2：`POST /api/flow/teacher/projects`
  - 适合直接复用到新的 `Publish Project` 二级页。
- 可复用 3：`POST /api/flow/teacher/schedule`
  - 适合直接复用到新的 `Interview` 二级页。
- 可复用 4：`POST /api/flow/teacher/offers`
  - 适合继续复用在候选人页的 `Reject` / `Offer` 动作上。
- 可复用 5：`GET /auth/me` + `POST /auth/profile`
  - 适合拆分成 `Profile` 和 `Settings` 两页后继续共用。
- 可复用 6：`GET /api/flow/showcase`
  - 教师端可以直接复用现有 `Past Showcase` 能力。
- 可复用 7：`GET /api/flow/student/projects/{projectCode}`
  - 教师端进入项目详情页时，当前已经复用该详情数据接口。

## 5. 明确不要误判的点
- 误判 1：仓库里存在 `src/views/*` 和 `src/views/teacher/*` 的同名文件。
  - 不能按文件名猜测生效页。
  - 实施时必须以 `frontend/cpt202-frontend/src/router/index.js` 当前引用为准。
- 误判 2：`/api/flow/student/projects` 既然名字里有 `projects`，就能给教师端复用。
  - 这是错误判断。
  - 当前服务层明确限制学生身份。
- 误判 3：`project_question` 已经有 `answer` 字段，所以教师回答功能已经存在。
  - 这是错误判断。
  - 字段存在不等于接口已打通。
- 误判 4：`Workspace` 里的 mock、反馈、完成度逻辑可以顺手一起修。
  - 这是错误范围。
  - 用户已明确本轮不动 `Workspace`。

## 6. 给开发 AI 的边界限制

### 6.1 这类改动可以做
- 修改教师端前端路由、侧边栏结构和页面层级。
- 把当前 `Applications` 页里的已存在功能拆成独立二级页。
- 把旧 `Project Hall` 的项目状态块和二轮控制移动到 `Applications`。
- 拆分 `Profile` 和 `Settings` 页面，但尽量复用已有资料接口。
- 调整本任务相关页面文案、空状态和按钮顺序。

### 6.2 这类改动默认不能做
- 默认不能新增数据库字段、migration、状态枚举。
- 默认不能重写现有申请主流程。
- 默认不能修改 `Workspace`、问卷调查、管理员页面。
- 默认不能因为“代码更优雅”而顺手重构无关模块。
- 默认不能编辑未被 Router 使用的同名视图文件。
- 默认不能用前端 mock 假装后端能力已经存在。

### 6.3 遇到这些点必须停下来
- `TODO_CONFIRM 1`：教师端 `Browse Projects` 本轮是否允许通过新增或放宽一个只读接口来获取真实开放项目列表。
- `TODO_CONFIRM 2`：教师端 QV 本轮是否允许新增教师回答接口，还是只做角色展示差异。

## 7. 给 Phase 2 的输入结论
- 结论 1：本轮主诉求是前端信息架构重组，不是后端业务重做。
- 结论 2：`Applications` 是本轮改动中心。
- 结论 3：`Publish Project`、`Interview`、`Candidate Profile` 都应视为二级页任务，不再视为页内折叠态。
- 结论 4：`Profile / Settings` 拆分是明确需求，不是实现建议。
- 结论 5：`Browse Projects` 真数据和 QV 教师可提交回答，是当前仅有的两个潜在非纯前端项。
- 结论 6：旧 `/teacher/projects` 路由不再保留原页，而是跳转到 `Applications`。
- 结论 7：如果旧入口本身带有具体项目语义，应尽量直接落到对应项目的 `Applications` 视图，而不是全局 `All Applications`。
- 结论 8：为了最小化改动，旧入口到 `Applications` 的项目级跳转，优先使用 `projectCode` 路由参数或 query 参数承接。
- 结论 9：若用户继续坚持“本轮只做前端、完全不动后端”，则 `Browse Projects` 真数据和 QV 教师可提交回答这两项必须在 Phase 2 中显式保留为 `TODO_CONFIRM`，不能假装已经可完整落地。
