# Phase 1 分析报告 - 征集志愿 / Second Round Collection Flow

Last updated: 2026-04-29

## 0. 范围说明

本报告用于把当前“征集志愿”需求整理成开发 AI 可执行的前置分析。它覆盖学生端、教师端、管理员端三端流程。

相关讨论依据：

- `ai_memory/second_round_preference_flow_understanding.md`
- `ai_memory/application_status_transition_reference.md`
- 当前已生效教师页：`frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`

重要上下文：

- `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue` 是 `/teacher/applications` 当前路由真正使用的文件。
- `frontend/cpt202-frontend/src/views/TeacherApplicationsView.vue` 是队友新增/旧位置文件，目前不在路由上，只能作为布局参考，不应当作为 active 页面直接实现。
- `/student/workspace` 当前路由使用 `frontend/cpt202-frontend/src/views/StudentWorkspaceView.vue`。
- `/teacher/workspace` 当前路由使用 `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue`，不是 `frontend/cpt202-frontend/src/views/teacher/TeacherWorkspaceView.vue`。

## 1. 交互元素清单 (Interaction Mapping)

| 元素 | 触发事件 | 技术路径 | 用户视角 (User Perspective) | 当前状态 |
|------|---------|---------|-----------------------------|---------|
| 学生项目大厅申请按钮 | 点击申请 | `POST /api/flow/student/applications` | 学生提交普通志愿；征集阶段则提交征集志愿 | ✅ 后端已有普通/征集判断；前端已有 `isSecondRoundMode()` 但文案仍偏“补录” |
| 学生项目大厅列表 | 页面加载/筛选 | `GET /api/flow/student/projects` 或 dashboard 派生 | 普通阶段看普通项目；征集开放后应只看征集项目 | ⚠️ 后端仅在 `secondRoundMode` 时过滤；管理员开放时普通申请清理未补齐 |
| 学生我的申请-撤回按钮 | 点击 Withdraw | `POST /api/flow/student/applications/{applicationId}/withdraw` | 学生撤回还在处理中的普通申请 | ✅ 只允许 `PENDING`；不支持已录取学生申请退出 |
| 学生我的申请-Withdraw All | 点击批量撤回 | `POST /api/flow/student/applications/withdraw-all` | 学生主动撤回所有 pending 申请 | ✅ 已存在；只处理 `PENDING` |
| 学生 Offer 页接受/拒绝 offer | 点击 Accept/Decline | `POST /api/flow/student/applications/{applicationId}/offer-response` | 普通志愿学生确认或放弃 offer | ✅ 已存在；接受后创建成员并拒绝其他申请 |
| 学生 Workspace 申请退出已录取项目 | 点击 Request Termination | TODO_NEW_WORKSPACE_API | 已录取学生希望在征集开放前退出项目，之后参加征集 | ⚠️ Workspace 页面已有按钮和弹窗，但目前是 Mock Data / TODO api |
| 教师 Applications 项目胶囊导航 | 点击项目 chip | 路由 query `projectCode` | 老师按项目查看申请和项目征集状态 | ✅ 已替换为队友风格布局 |
| 教师 Supplementary Recruitment 卡片 | 点击 request | `POST /api/flow/teacher/projects/{projectCode}/second-round-request` | 老师声明“该项目有空位，愿意参加征集” | ✅ 已接入真实接口；不再本地假 open |
| 教师处理普通申请 | 选中表格行后 Interview/Offer/Reject | `POST /api/flow/teacher/applications/{id}/interview`，`POST /api/flow/teacher/offers` | 老师安排面试、发 offer 或拒绝申请 | ✅ 已存在 |
| 教师 Workspace 审批已录取学生退出 | 点击 Review Request 后批准/拒绝 | TODO_NEW_WORKSPACE_API | 老师决定是否允许已录取学生退出项目 | ⚠️ Workspace 页面已有交互外壳，但目前是 Mock Data / TODO api |
| 管理员开放征集 | 点击 Initialize | `POST /api/admin/second-round/initialize` | 管理员统一宣布征集阶段开始 | ⚠️ 当前只设置开关和日志；未统一关闭普通申请，未处理 pending 退出请求 |
| 管理员征集项目列表 | 页面加载 | `GET /api/admin/dashboard` | 管理员查看空位项目、老师是否申请征集 | ✅ 已有空位项目卡；提示文案需补齐开放影响 |
| special request | 学生提交/管理员审批 | `/api/flow/student/special-requests`，`/api/admin/special-requests/{id}/decision` | 学生特殊情况提交材料，管理员批准后创建普通申请 | ✅ 保留；明确不属于征集志愿 |

## 2. API 接口清单

| # | 路径 | 方法 | 参数 | 期望返回 | 后端状态 |
|---|------|------|------|----------|----------|
| 1 | `/api/flow/student/projects` | GET | keyword/department/tag 等 | 学生项目大厅数据，含 `summary.secondRoundMode`、`projects[].secondRoundProject` | ✅ 已存在 |
| 2 | `/api/flow/student/applications` | GET | 当前学生 token | 学生申请列表、summary、policy | ✅ 已存在 |
| 3 | `/api/flow/student/applications` | POST | `projectCode`, `selectedResumeUrl`, `motivation`, `groupLeaderRequest` | 创建普通/征集申请 | ✅ 已存在 |
| 4 | `/api/flow/student/applications/{applicationId}/withdraw` | POST | applicationId | 撤回 pending 申请 | ✅ 已存在 |
| 5 | `/api/flow/student/applications/withdraw-all` | POST | 当前学生 token | 批量撤回 pending 申请 | ✅ 已存在 |
| 6 | `/api/flow/student/applications/{applicationId}/offer-response` | POST | `accepted` | 学生接受/拒绝普通 offer | ✅ 已存在 |
| 7 | `/api/flow/teacher/dashboard` | GET | `projectCode`, `department`, `major`, `grade` 可选 | 教师项目、申请列表、policy | ✅ 已存在 |
| 8 | `/api/flow/teacher/projects/{projectCode}/second-round-request` | POST | projectCode | 老师申请项目参加征集 | ✅ 已存在 |
| 9 | `/api/flow/teacher/offers` | POST | `projectCode`, `offerApplicationIds`, `rejectApplicationIds` | 教师发 offer/拒绝；征集申请直接 accepted | ✅ 已存在 |
| 10 | `/api/admin/second-round/initialize` | POST | 管理员 token | 开放征集志愿 | ⚠️ 部分实现 |
| 11 | `/api/flow/student/workspace` | GET | 当前学生 token | 学生 Workspace 数据：已录取项目、memberId、member status、退出申请状态、policy | ❌ 缺失，建议新增 |
| 12 | `/api/flow/teacher/workspace` | GET | 当前教师 token | 教师 Workspace 数据：项目成员、pending termination 请求、member status | ❌ 缺失，建议新增 |
| 13 | `/api/flow/student/members/{memberId}/termination-request` | POST | `reason` | 已录取学生在征集开放前申请退出项目 | ❌ 缺失，Phase 2 需确认 |
| 14 | `/api/flow/teacher/members/{memberId}/termination-decision` | POST | `approved`, `feedback` | 老师在征集开放前批准/拒绝退出申请 | ❌ 缺失，Phase 2 需确认 |

### 路径冲突检查

- 未发现与征集志愿直接冲突的现有路径。
- 注意：`/api/flow/student/applications/{applicationId}/withdraw` 已用于普通 pending 申请撤回，不应复用为“已录取退出申请”，否则会混淆立即撤回与老师审批退出两种业务。
- 注意：Workspace 页面注释中的 `/api/student/projects/{projectId}/termination`、`/api/teacher/projects/members/{memberId}/approve-termination`、`/api/teacher/projects/members/{memberId}/reject-termination` 目前只是前端注释，不是现有后端接口；正式实现建议统一放到 `/api/flow/...` 下。

## 3. Mock / 假数据清单

| 位置 | 内容 | 解决方案 |
|------|------|----------|
| `frontend/cpt202-frontend/src/views/TeacherApplicationsView.vue` | 队友版本曾使用 `openedSupplementaryProjectCodes`、`supplementaryRecruitmentOpen` 等本地假状态 | 不作为 active 页面实现；仅保留参考 |
| `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue` | 已改为 active 页面，Supplementary Recruitment 调真实 request 接口 | 后续只需配合 application 展示类型，不再加本地 fake open；退出审批主入口改在 Workspace |
| `frontend/cpt202-frontend/src/views/StudentWorkspaceView.vue` | 已有退出项目弹窗、`PENDING_TERMINATION` 遮罩、评价弹窗，但 `activeProjects`/`archivedProjects` 是 Mock Data，`submitTermination()` 只改本地状态 | 接入真实 `/api/flow/student/workspace` 和 member termination request API |
| `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue` | 当前 `/teacher/workspace` 路由使用该文件；已有 pending termination 审批 UI，但 `activeMembers`/`archivedMembers` 是 Mock Data，批准/拒绝只改本地数组 | 接入真实 `/api/flow/teacher/workspace` 和 member termination decision API |
| `frontend/cpt202-frontend/src/views/teacher/TeacherWorkspaceView.vue` | 存在 teacher 子目录副本，但当前路由不使用 | 不作为本次 active 页面实现，除非后续路由改向 |
| `StudentOfferView.vue` | `WITHDRAWN` 文案固定为 “You withdrew this application.” | 改为读取 `withdrawnDisplayType` 后显示不同原因 |
| `StudentHallView.vue` / `StudentTrackerView.vue` | UI 文案多处使用“补录模式” | 按 Phase 2 是否批准，统一改为“征集志愿”文案 |

## 4. 数据库依赖分析

### 已有数据（无需新建表）

| 表 / Entity | 用途 | 所需字段 |
|-------------|------|----------|
| `application` / `Application` | 记录普通志愿、征集志愿、special request 创建的申请 | `status`, `second_round_application`, `special_approval`, `special_request_id`, `withdrawn_at`, `note` |
| `project` / `Project` | 项目、名额、征集申请状态 | `capacity`, `current_members`, `status`, `second_round_requested`, `second_round_requested_at` |
| `project_member` / `ProjectMember` | 学生已进入项目后的当前成员关系 | `status`, `termination_reason`, `teacher_feedback`, `project_code`, `student_id` |
| `system_policy_settings` | 管理员全局开关 | `second_round_enabled`, `second_round_initialized_at` |
| `operation_log` | 记录关键动作 | 用于退出申请、审批、征集开放、系统关闭申请的审计日志 |
| `special_project_request` | special request 材料审批 | 保留原流程，不参与征集志愿状态机 |

### 需要新建的表（⚠️ 需人类确认）

**方案 A：不新建表，复用 `project_member.status`（推荐）**

| 字段 | 类型 | 说明 |
|------|------|------|
| `project_member.status` | enum | `ACTIVE -> PENDING_TERMINATION` 表示学生已提交退出申请但老师未审批 |
| `project_member.termination_reason` | string | 存学生退出原因 |
| `project_member.teacher_feedback` | string | 存老师拒绝/批准说明，可选 |

推荐原因：

- 已有 `ProjectMemberStatus.PENDING_TERMINATION`，语义接近“退出申请待审批”。
- 用户确认退出成功后不保留项目成员历史，因此不需要额外历史表。
- 审计可以依赖 `operation_log`，不需要新建业务表。

**方案 B：新建 `accepted_exit_request` 表（不推荐，除非要保留完整退出申请历史）**

| 字段 | 类型 | 说明 |
|------|------|------|
| `request_id` | Long | 主键 |
| `application_id` | Long | 对应 accepted application |
| `student_id` | Long | 申请学生 |
| `teacher_id` | Long | 审批老师 |
| `status` | String | PENDING / APPROVED / REJECTED / EXPIRED |
| `reason` | String | 学生原因 |
| `teacher_feedback` | String | 老师反馈 |

不推荐原因：用户已确认不保留退出后的项目成员历史；新表会扩大实现范围和测试范围。

## 5. 任务表草稿

```text
[ ] T1: 后端补齐 Workspace 数据接口、accepted 学生退出申请与教师审批流程
[ ] T2: 管理员开放征集时统一关闭普通未完成申请，并让未审批退出请求失效
[ ] T3: 后端 Application/Workspace DTO 返回 withdrawnDisplayType / exitRequestStatus / member status 等前端展示字段
[ ] T4: 学生端项目大厅、我的申请、Offer 页对齐征集志愿展示；StudentWorkspace 接入退出申请入口
[ ] T5: 教师端 Workspace 接入退出审批入口；Applications 页校准 Supplementary Recruitment 与 application 展示状态
[ ] T6: 管理员 Second Round 页补充开放影响提示、待处理退出请求提示
[ ] T7: 编写并运行后端 PowerShell 冒烟测试
```

## Phase 2 你需要确认的问题

- [ ] **Q1**: 是否批准“不新建退出申请表，复用 `project_member.status = PENDING_TERMINATION`”？
- [ ] **Q2**: 是否批准把退出机制放在 Workspace 页面，并新增 Workspace/member 语义 API？
- [ ] **Q3**: 是否批准修改 API 返回 DTO，新增不入库展示字段 `withdrawnDisplayType` 和 `exitRequestStatus`？
- [ ] **Q4**: 管理员开放征集时，未审批退出请求是否自动失效，学生保持 accepted？
- [ ] **Q5**: 是否批准前端统一把“补录”文案改成“征集志愿”？
