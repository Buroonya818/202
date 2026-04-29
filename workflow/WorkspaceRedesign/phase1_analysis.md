# Phase 1 分析报告 - Workspace 重组与项目收尾

Last updated: 2026-04-29

## 0. 范围说明

本报告用于把当前 Workspace 产品讨论整理成开发前置分析。它不是代码实现，也不授权进入开发。

本轮分析参考：

- `vue/workspace_product_discussion_summary.md`
- `vue/StudentWorkspaceView.vue`
- `vue/TeacherWorkspaceView.vue`
- `frontend/cpt202-frontend/src/views/StudentWorkspaceView.vue`
- `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue`
- `frontend/cpt202-frontend/src/router/index.js`
- `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/StudentWorkspaceResponse.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/TeacherWorkspaceResponse.java`
- `backend/src/main/java/com/cpt202/backend/entity/Project.java`
- `backend/src/main/java/com/cpt202/backend/entity/ProjectMember.java`
- `backend/src/main/java/com/cpt202/backend/entity/Evaluation.java`

明确不作为本轮设计依据：

- `workflow/SecondRoundCollectionFlow/phase1_analysis.md`
- `workflow/SecondRoundCollectionFlow/phase2_tasks.md`
- `workflow/SecondRoundCollectionFlow/development_task_card.md`

用户已明确：这次 Workspace 需求不是 Second Round Collection Flow 的延续，而是基于旧版 Workspace 卡片 UI 的产品重组。

## 1. 当前页面与路由事实

| 角色 | 当前路由 | 当前 active 文件 | 旧版参考文件 | 当前形态 |
|------|----------|------------------|--------------|----------|
| 学生 | `/student/workspace` | `frontend/cpt202-frontend/src/views/StudentWorkspaceView.vue` | `vue/StudentWorkspaceView.vue` | 单页，Active/Archived 胶囊，active project 卡片，已接入 real API |
| 教师 | `/teacher/workspace` | `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue` | `vue/TeacherWorkspaceView.vue` | 单页，Active Members/Archived 胶囊，成员卡片，已接入 real API |

关键事实：

- 根目录 `vue/` 文件夹下的两个 Workspace Vue 文件是用户确认的“之前 Workspace UI 版本”，应作为视觉和交互参考。
- 当前 active Vue 文件已被后续 AI 修改过，不再是原始旧版。
- 当前 active 学生 Workspace 已从 mock data 切到 `/api/flow/student/workspace`。
- 当前 active 教师 Workspace 已从 mock data 切到 `/api/flow/teacher/workspace`。
- 当前 active 页面仍保留旧版 UI 骨架，但缺少本轮产品讨论中的扩展能力：作品上传、海报候选、老师项目卡片首页、项目二级页、Project Closure、completed 归档判定。

## 2. 交互元素清单 (Interaction Mapping)

### 2.1 学生端当前交互

| 元素 | 触发事件 | 技术路径 | 用户视角 (User Perspective) | 当前状态 |
|------|----------|----------|-----------------------------|----------|
| Workspace 页面加载 | mounted | `GET /api/flow/student/workspace` | 学生进入自己的项目工作台，查看已加入项目和退出状态 | ✅ 已接入真实 API |
| `Active Projects` 胶囊 | click | 本地 `viewMode='active'` | 学生查看当前仍参与的项目 | ✅ 已实现，但本轮讨论希望学生端更简单，保留单页+轻量状态栏 |
| `Archived Projects` 胶囊 | click | 本地 `viewMode='archived'` | 学生查看已归档项目和评价记录 | ⚠️ 当前后端 `archivedProjects` 恒为空，归档能力缺失 |
| 项目卡片 | render | `activeProjects` | 学生知道自己当前加入了哪个项目 | ✅ 已实现基础展示 |
| pending termination 遮罩 | status render | `memberStatus === PENDING_TERMINATION` | 学生知道退出申请正在等老师审核 | ✅ 已实现视觉状态 |
| `Project Details` | click | `router.push('/student/projects/{projectCode}')` | 学生查看原项目详情 | ✅ 已实现入口 |
| `Request Termination` | click | 打开本地 Element Plus dialog | 学生发起退出项目申请 | ✅ 已实现入口 |
| 提交退出理由 | click submit | `POST /api/flow/student/members/{memberId}/termination-request` | 学生提交退出理由，等待老师审核 | ✅ 已接入真实 API |
| 老师 feedback 提示 | render | `teacherFeedback` | 学生看到老师拒绝退出后的说明 | ✅ 有展示字段；再次申请交互未明确 |
| 评价弹窗 | click archived card | 本地 dialog + TODO 注释 | 学生提交项目结束评价 | ⚠️ UI 存在，后端评价 API 未接入 |
| 作品上传 | 暂无 | 暂无 | 学生上传项目最终作品或作品候选 | ❌ 缺失 |
| 海报上传 | 暂无 | 暂无 | 学生上传海报候选稿 | ❌ 缺失 |
| 学生轻量状态栏 | 暂无 | 暂无 | 学生快速理解项目、作品、海报、退出状态 | ❌ 缺失 |
| 无项目状态的行动入口 | render empty state | 当前仅文字 | 学生没有 active project 时去浏览项目或看申请 | ⚠️ 当前只有空文案，没有 `Browse Projects` / `View My Applications` 行动入口 |

### 2.2 教师端当前交互

| 元素 | 触发事件 | 技术路径 | 用户视角 (User Perspective) | 当前状态 |
|------|----------|----------|-----------------------------|----------|
| Workspace 页面加载 | mounted | `GET /api/flow/teacher/workspace` | 老师进入团队工作台，查看自己项目下的成员 | ✅ 已接入真实 API |
| `Active Members (Roster)` 胶囊 | click | 本地 `viewMode='active'` | 老师查看所有 active / pending 成员 | ✅ 已实现，但当前按成员平铺，不按项目分组 |
| `Archived & Evaluations` 胶囊 | click | 本地 `viewMode='archived'` | 老师查看归档成员与评价 | ⚠️ 当前后端 `archivedMembers` 恒为空，归档能力缺失 |
| 成员卡片 | render | `activeMembers` | 老师查看学生、学号、项目和成员状态 | ✅ 已实现基础卡片 |
| pending termination 成员卡片 | render | `status === PENDING_TERMINATION` | 老师知道该学生退出申请需要处理 | ✅ 已实现视觉强调 |
| `Review Request` | click | 打开本地 dialog | 老师查看学生退出理由 | ✅ 已实现入口 |
| `Approve (Release Slot)` | click | `POST /api/flow/teacher/members/{memberId}/termination-decision` with `approved=true` | 老师同意学生退出并释放名额 | ✅ 已接入真实 API |
| `Reject (Retain Member)` | click | 打开 reject dialog | 老师准备驳回学生退出申请 | ✅ 已实现入口 |
| 提交拒绝 feedback | click | `POST /api/flow/teacher/members/{memberId}/termination-decision` with `approved=false` | 老师用 feedback 驳回退出申请，学生继续留在项目 | ✅ 已接入真实 API |
| `View Profile` | click | 无实际跳转 | 老师查看学生档案 | ⚠️ 悬空按钮 |
| `Project Workspace` | click | 无实际跳转 | 老师进入某项目工作台 | ⚠️ 悬空按钮；本轮应改为项目卡片首页的 `Manage Project` |
| 评价弹窗 | click archived member card | 本地 dialog + TODO 注释 | 老师提交学生/项目结束评价 | ⚠️ UI 存在，后端评价 API 未接入 |
| 教师项目卡片首页 | 暂无 | 暂无 | 老师按项目进入工作台，而不是在首页看所有学生 | ❌ 缺失 |
| 项目二级页 | 暂无 | 暂无 | 老师进入单个项目后在 `Team Members` / `Project Closure` 间切换 | ❌ 缺失 |
| `Project Closure` | 暂无 | 暂无 | 老师处理项目成果、海报、问卷、最终完成 | ❌ 缺失 |
| `Completed` 项目水印 | 当前 archived member card | `isEvaluated` | 老师看到评价完成 | ⚠️ 当前水印绑定成员评价，不符合“项目彻底 completed 后才显示”的新规则 |

### 2.3 新产品讨论中需要新增的交互

| 元素 | 触发事件 | 技术路径 | 用户视角 (User Perspective) | 当前状态 |
|------|----------|----------|-----------------------------|----------|
| 教师项目卡片 `Manage Project` | click | 建议路由 `/teacher/workspace/projects/{projectCode}` | 老师进入某个项目的详细工作台 | ❌ 缺失 |
| 教师二级页 `Team Members` 胶囊 | click | 本地 tab | 老师处理该项目真实成员和退出申请 | ❌ 缺失 |
| 教师二级页 `Project Closure` 胶囊 | click | 本地 tab | 老师处理项目结束任务 | ❌ 缺失 |
| 学生状态栏 | render | 由 student workspace DTO 返回 | 学生快速看到项目、作品、海报、退出状态 | ❌ 缺失 |
| 学生上传作品 | file upload | TODO_NEW_API | 学生提交项目作品材料 | ❌ 缺失 |
| 学生上传海报 | file upload | TODO_NEW_API | 学生提交海报候选稿 | ❌ 缺失 |
| 老师上传作品 | file upload | TODO_NEW_API | 老师上传或补充项目最终成果材料 | ❌ 缺失 |
| 老师上传海报 | file upload | TODO_NEW_API | 老师上传海报候选稿 | ❌ 缺失 |
| 老师选择 final poster | click | TODO_NEW_API | 老师从候选稿中选择最终海报 | ❌ 缺失 |
| 老师决定是否发布海报 | toggle/click | TODO_NEW_API | 老师决定海报是否公开展示 | ❌ 缺失 |
| 老师填写项目问卷 | form submit | TODO_NEW_API | 老师完成项目级问卷 | ❌ 缺失 |
| 老师 Finalize Project | click | TODO_NEW_API | 老师确认项目彻底完成并触发 completed 水印/归档 | ❌ 缺失 |

## 3. API 接口清单

### 3.1 已存在接口

| # | 路径 | 方法 | 参数 | 期望返回 | 后端状态 |
|---|------|------|------|----------|----------|
| 1 | `/api/flow/student/workspace` | GET | 当前学生 token | `StudentWorkspaceResponse`，含 summary、policy、activeProjects、archivedProjects | ✅ 已存在，但字段不足；`archivedProjects` 当前为空 |
| 2 | `/api/flow/teacher/workspace` | GET | 当前老师 token | `TeacherWorkspaceResponse`，含 summary、policy、activeMembers、archivedMembers | ✅ 已存在，但按成员平铺，不满足“项目卡片首页”；`archivedMembers` 当前为空 |
| 3 | `/api/flow/student/members/{memberId}/termination-request` | POST | `{ reason }` | 提交退出申请 | ✅ 已存在 |
| 4 | `/api/flow/teacher/members/{memberId}/termination-decision` | POST | `{ approved, feedback }` | 老师审批退出申请 | ✅ 已存在 |
| 5 | `/api/flow/student/projects/{projectCode}` | GET | projectCode | 项目详情，含 `posterUrl` | ✅ 已存在 |
| 6 | `/api/showcase` / `/api/flow/showcase` 相关 | GET/POST | keyword/year/projectCode | 展示 completed 且有 poster 的项目 | ✅ 已存在展示逻辑，但不是 Workspace 上传/发布流程 |
| 7 | `/api/auth/profile/avatar` | POST multipart | file | 用户头像上传 | ✅ 已存在，可参考上传实现 |
| 8 | `/api/auth/profile/resume` | POST multipart | file | 学生简历上传 | ✅ 已存在，可参考上传实现 |

### 3.2 缺失或需重构的接口

| # | 建议路径 | 方法 | 参数 | 期望返回 | 后端状态 |
|---|----------|------|------|----------|----------|
| 1 | `/api/flow/teacher/workspace/projects` 或扩展 `/teacher/workspace` | GET | 当前老师 token | 教师项目卡片列表，含成员数、pending exit 数、closure 状态、completed 状态 | ❌ 缺失 |
| 2 | `/api/flow/teacher/workspace/projects/{projectCode}` | GET | projectCode | 单个项目详情，含 Team Members 和 Project Closure 数据 | ❌ 缺失 |
| 3 | `/api/flow/student/workspace/projects/{projectCode}/artifacts` | POST multipart | file, artifactType=`WORK|POSTER` | 学生上传作品/海报候选 | ❌ 缺失 |
| 4 | `/api/flow/teacher/workspace/projects/{projectCode}/artifacts` | POST multipart | file, artifactType=`WORK|POSTER` | 老师上传作品/海报候选 | ❌ 缺失 |
| 5 | `/api/flow/teacher/workspace/projects/{projectCode}/artifacts/{artifactId}/final` | POST | artifactId | 老师选择最终作品或最终海报 | ❌ 缺失 |
| 6 | `/api/flow/teacher/workspace/projects/{projectCode}/poster-publication` | POST | publish boolean | 老师决定海报是否发布 | ❌ 缺失 |
| 7 | `/api/flow/teacher/workspace/projects/{projectCode}/closure-survey` | POST | survey payload | 老师提交项目级问卷 | ❌ 缺失 |
| 8 | `/api/flow/teacher/workspace/projects/{projectCode}/finalize` | POST | projectCode | 老师确认项目 completed | ❌ 缺失 |
| 9 | `/api/flow/student/workspace/projects/{projectCode}/student-survey` | POST | TODO_CONFIRM | 学生问卷，如果保留旧讨论中的学生问卷 | ⚠️ 本轮未确认 |
| 10 | `/api/flow/student/workspace/projects/{projectCode}/peer-review` | POST | TODO_CONFIRM | 小组互评，如果保留旧讨论中的互评 | ⚠️ 本轮未确认 |

### 路径冲突检查

- 现有 `/api/flow/student/members/{memberId}/termination-request` 和 `/api/flow/teacher/members/{memberId}/termination-decision` 属于成员级退出流程，应继续保留。
- 新增作品/海报/Project Closure 不应复用 termination 路径。
- 现有 `Project.posterUrl` 已用于项目详情和 Showcase 封面，不应直接作为“任何人上传的海报候选”字段，否则无法支持“学生和老师都能上传、老师最终选择”的产品规则。
- 现有 `Project.finalOutcomePdf` 是单个项目字段，可以作为最终归档结果字段，但无法记录多上传者、多候选、上传时间、审核状态。

## 4. Mock / 假数据清单

| 位置 | 内容 | 解决方案 |
|------|------|----------|
| `vue/StudentWorkspaceView.vue` | 旧版 student workspace 使用 `activeProjects` / `archivedProjects` mock data | 作为 UI 参考，不作为 active runtime |
| `vue/TeacherWorkspaceView.vue` | 旧版 teacher workspace 使用 `activeMembers` / `archivedMembers` mock data | 作为 UI 参考，不作为 active runtime |
| `frontend/cpt202-frontend/src/views/StudentWorkspaceView.vue` | 评价弹窗仍保留 TODO mock 行为，提交只改本地 `isEvaluated` | Phase 3 需删除或接真实评价/closure API |
| `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue` | 评价弹窗仍保留 TODO mock 行为，提交只改本地 `isEvaluated` | Phase 3 需删除或接真实评价/closure API |
| `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue` | `View Profile` / `Project Workspace` 按钮无真实行为 | Phase 3 中按新信息架构替换：首页项目卡片 `Manage Project`，二级页 Team Members |
| 当前 active `archivedProjects` / `archivedMembers` | 后端返回空列表，页面有 archived 胶囊但无真实归档数据 | 本轮产品建议重组，不再把 archived evaluation 当首页主结构 |

## 5. 数据库依赖分析

### 已有数据（无需新建表）

| 表 / Entity | 用途 | 所需字段 | 当前状态 |
|-------------|------|----------|----------|
| `project` / `Project` | 项目主表、容量、状态、老师、展示信息 | `project_code`, `title`, `description`, `capacity`, `current_members`, `poster_url`, `final_outcome_pdf`, `status`, `teacher_id` | ✅ 已存在 |
| `project_member` / `ProjectMember` | 学生加入项目后的成员关系和退出状态 | `member_id`, `project_code`, `student_id`, `role`, `status`, `termination_reason`, `teacher_feedback` | ✅ 已存在 |
| `evaluation` / `Evaluation` | 学生评价、老师建议、问卷 JSON | `student_rating`, `student_review`, `teacher_advice`, `student_survey`, `teacher_survey`, flags | ⚠️ Entity 已存在，但本轮未发现完整 repository/API 接入 |
| `account` / `student` / `teacher` | 上传人、角色、老师/学生资料 | 账号 ID、姓名、邮箱、department、头像 | ✅ 已存在 |
| `operation_log` | 关键动作审计 | actor/action/detail/success | ✅ 已存在，可记录上传、选择海报、finalize |

### 需要新建或扩展的数据结构（⚠️ 需人类确认）

**方案 A：新建 `project_artifact` + `project_closure`（推荐，支持完整产品规则）**

`project_artifact` 用来记录作品/海报候选文件。

| 字段 | 类型 | 说明 |
|------|------|------|
| artifact_id | Long | 主键 |
| project_code | String | 所属项目 |
| artifact_type | enum/string | `WORK` / `POSTER` |
| file_url | String | 上传后的访问 URL |
| original_filename | String | 原始文件名 |
| uploaded_by_account_id | Long | 上传人账号 |
| uploaded_by_role | enum/string | `STUDENT` / `TEACHER` |
| status | enum/string | `CANDIDATE` / `SELECTED` / `PUBLISHED` / `REJECTED` |
| created_at | datetime | 上传时间 |
| updated_at | datetime | 更新时间 |

`project_closure` 用来记录项目收尾状态。

| 字段 | 类型 | 说明 |
|------|------|------|
| project_code | String | 主键或唯一外键 |
| final_work_artifact_id | Long | 最终作品 |
| final_poster_artifact_id | Long | 最终海报 |
| poster_publish_decision | Boolean | 老师是否决定发布 |
| poster_published | Boolean | 是否已发布 |
| teacher_survey | JSON | 老师项目问卷 |
| closure_status | enum/string | `OPEN` / `READY_TO_FINALIZE` / `COMPLETED` |
| finalized_at | datetime | 项目最终完成时间 |
| finalized_by_account_id | Long | 最终确认老师 |

推荐理由：

- 支持学生和老师都上传海报候选。
- 支持老师从候选中选择最终海报。
- 支持最终发布权在老师。
- 不污染 `Project.posterUrl` 的展示语义。
- 以后若做版本、审计、展示区联动，更容易扩展。

**方案 B：仅复用 `project.posterUrl`、`project.finalOutcomePdf`、`project.status`（不推荐，除非做极简 MVP）**

| 字段 | 用途 | 问题 |
|------|------|------|
| `project.posterUrl` | 最终海报 URL | 无法记录多候选、上传人、学生上传但老师未发布状态 |
| `project.finalOutcomePdf` | 最终作品 PDF | 无法记录候选、重新上传历史、上传角色 |
| `project.status=COMPLETED` | 项目完成 | 无法表达 closure 待办过程 |

不推荐原因：用户明确希望“学生和老师都能上传海报，老师决定最后是否发布”。单字段无法表达候选稿与发布决策。

## 6. 三端视角检查

### 学生端

学生端应保持单页，不做教师端两级结构。

学生需要：

- 没有项目时看到空状态和行动入口。
- 有项目时看到轻量状态栏。
- 看到项目和老师基础信息。
- 上传作品。
- 上传海报候选。
- 发起退出申请。
- pending exit 时看到等待审核状态。
- 退出被拒后看到老师 feedback，并可以再次申请。
- 退出被批准后不再看到原项目可操作 Workspace。
- 项目 completed 后只读查看最终作品/海报。

### 教师端

教师端需要两级结构。

一级：

- 项目卡片列表。
- 每个项目卡片通过 `Manage Project` 进入项目二级页面。
- 项目数量来自真实数据，不固定。
- completed 水印只出现在项目真正完成后。

二级：

- `Team Members`：真实成员卡片、退出理由、approve/reject、feedback。
- `Project Closure`：作品上传、海报上传与选择、老师问卷、最终发布、finalize。

### 管理员端

本轮讨论没有要求管理员新增页面。

但管理员端可能受影响：

- 如果海报发布进入 Showcase，管理员是否需要审核或能撤销，需要 TODO_CONFIRM。
- 如果项目 completed 后需要管理员解锁修改，需要 TODO_CONFIRM。
- 如果 Project Closure 状态纳入全局统计，管理员 dashboard 是否展示，需要 TODO_CONFIRM。

## 7. 任务表草稿

```text
[ ] T1: 确认 Workspace 数据模型：是否新建 project_artifact/project_closure
[ ] T2: 后端补 Workspace 项目卡片与项目详情 DTO/API
[ ] T3: 后端补学生/老师作品与海报上传 API
[ ] T4: 后端补老师选择 final poster、发布决策、项目问卷、finalize API
[ ] T5: 前端重组教师 Workspace：项目卡片首页 + Manage Project 二级页
[ ] T6: 前端实现教师二级页 Team Members 胶囊，保留旧成员卡片/退出审核交互
[ ] T7: 前端实现教师二级页 Project Closure 胶囊
[ ] T8: 前端重组学生 Workspace：单页、轻量状态栏、老师信息、作品/海报上传、退出申请
[ ] T9: 处理学生 no project / pending exit / rejected reapply / approved exit / completed 只读边界状态
[ ] T10: Phase 4 编写并运行 PowerShell 冒烟测试
```

## Phase 2 你需要确认的问题

- [ ] **Q1**: 是否批准为 Workspace 收尾新增 `project_artifact` 与 `project_closure` 数据结构？
- [ ] **Q2**: 是否批准教师端改为两级结构：项目卡片首页 -> `Manage Project` -> `Team Members / Project Closure`？
- [ ] **Q3**: 是否批准学生端保持单页，并加入轻量状态栏？
- [ ] **Q4**: 是否批准学生和老师都能上传作品/海报候选，但老师拥有最终海报选择和发布权？
- [ ] **Q5**: 是否批准退出被拒后学生可以再次申请，并且 MVP 只保留最近一次退出理由和老师 feedback？
- [ ] **Q6**: 是否批准 pending exit 期间学生只能查看作品/海报，不能修改或重新上传？
- [ ] **Q7**: 是否保留旧版卡片、胶囊、pending overlay、completed 水印作为 UI 风格约束？
- [ ] **Q8**: 是否将 completed 水印绑定到“项目 completed”，而不是成员 evaluation completed？
- [ ] **Q9**: 是否把学生问卷/小组互评纳入本次 MVP？当前讨论重点是作品/海报/退出/老师项目问卷，学生问卷和互评仍需确认。
