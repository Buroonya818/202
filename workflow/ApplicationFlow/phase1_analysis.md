# Phase 1 分析报告 - Application（申请/导师申请）模块

## 1. 交互元素清单 (Interaction Mapping)

### 学生端

| 元素 | 触发事件 | 技术路径 | 用户视角 (User Perspective) | 当前状态 |
|------|---------|---------|---------------------------|---------|
| 投递申请（项目详情页） | click | POST /api/flow/student/applications | 学生想加入某个导师项目，提交简历和动机信 | ⚠️ 双轨API冲突：SelectionFlow 和 Module4 两套入口同时写入同一张表 |
| 收藏页"立即申请" | click | 跳转到项目详情页 /student/hall 或 /student/tracker | 学生从收藏列表进入项目详情进行申请 | ⚠️ 没有直接申请入口，只能跳转 |
| 批量投递收藏 | — | POST /api/flow/student/favorites/apply-all | 学生一键把收藏的项目全部投递 | ❌ **后端已实现，前端无按钮**。StudentFavoritesView 中只有单个项目的"立即申请" |
| 撤回单个申请 | click | POST /api/flow/student/applications/{id}/withdraw | 学生改变主意，不想继续等待某个项目 | ✅ 已实现，有限流保护 |
| 撤回全部待审 | click | POST /api/flow/student/applications/withdraw-all | 学生想清空所有 pending 申请 | ✅ 已实现，有限流保护 |
| 接受/拒绝面试时段 | click | POST /api/flow/student/applications/{id}/interview-response | 学生收到面试邀请后，选择合适的时间 | ✅ 已实现 |
| 接受/拒绝 Offer | click | POST /api/flow/student/applications/{id}/offer-response | 学生收到录取后决定是否加入 | ✅ 已实现，接受后自动拒绝其他申请 |
| 被委托审批（二轮） | click | POST /api/flow/student/delegated/offers | 已录取学生代老师审批二轮申请 | ✅ StudentOfferView 已实现 |

### 教师端

| 元素 | 触发事件 | 技术路径 | 用户视角 (User Perspective) | 当前状态 |
|------|---------|---------|---------------------------|---------|
| 查看申请列表 | mount | GET /api/flow/teacher/dashboard | 老师查看所有投递到自己项目的学生 | ✅ 已实现 |
| 安排面试（单个） | click | POST /api/flow/teacher/applications/{id}/interview | 老师给某个学生发面试邀请，附带2+个时段 | ✅ 旧版已实现；新版 TeacherApplicationsView 通过批量排期覆盖 |
| 批量安排面试 | click | POST /api/flow/teacher/schedule | 老师给多个学生同时发面试邀请 | ⚠️ 前端传 mode/locationOrLink，后端不持久化 |
| 发 Offer / Reject | click | POST /api/flow/teacher/offers | 老师对学生做出录取或拒绝决定 | ⚠️ 前端状态映射含 ADMITTED/WAITLIST，后端枚举不存在 |
| 批量 Offer / Reject | click | POST /api/flow/teacher/offers | 老师对多个学生批量决定 | ⚠️ 新版 TeacherApplicationsView 分组调用 |
| 分配角色 (assignRole) | — | POST /api/flow/teacher/applications/{id}/role | 老师为已录取学生分配角色（组长/组员） | ❌ **后端已实现，新版 TeacherApplicationsView 无入口**。旧版 TeacherApplicationsView 有 |
| 发布新项目 | click | POST /api/flow/teacher/projects | 老师创建新的招募项目 | ✅ 已实现（新版 TeacherApplicationsView） |
| 申请二轮征集 | click | POST /api/flow/teacher/projects/{code}/second-round-request | 老师项目没招满，向管理员申请补录 | ✅ TeacherProjectsView 已实现 |
| 委托审批权 | click | POST /api/flow/teacher/projects/{code}/delegate | 老师把二轮审批权委托给已录取的学生 | ✅ TeacherProjectsView 已实现 |

### 管理员端

| 元素 | 触发事件 | 技术路径 | 用户视角 (User Perspective) | 当前状态 |
|------|---------|---------|---------------------------|---------|
| 开启/关闭二轮征集 | click | （通过 AdminPolicyService / AdminController） | 管理员决定何时开放补录 | ✅ 后端有 secondRoundEnabled 开关，但缺少时间窗口校验 |
| 盲招开关 | click | （通过 AdminPolicyService） | 管理员决定是否隐藏学生身份信息 | ✅ 后端有 blindRecruiting 开关 |
| 查看特殊申请 | mount | GET /api/admin/special-requests | 管理员审批特殊情况（跨项目、超员等） | ✅ 已实现 |

> **⚠️ 三端视角关键提醒**：在梳理申请流程时，必须意识到"二轮征集"是由**管理员端**控制开关和时间的，不是老师端或学生端自发触发的。老师只能"申请"二轮，管理员"批准"后，学生端才能看到二轮项目。

---

## 2. API 接口清单

### SelectionFlow 相关（`/api/flow`）

| # | 路径 | 方法 | 参数 | 期望返回 | 后端状态 |
|---|------|------|------|---------|---------|
| 1 | /flow/student/dashboard | GET | keyword, department, tag, teacherName, quota | StudentDashboardResponse | ✅ 已存在 |
| 2 | /flow/student/applications | POST | SubmitApplicationRequest | Void | ✅ 已存在 |
| 3 | /flow/student/applications/{id}/withdraw | POST | - | Void | ✅ 已存在 |
| 4 | /flow/student/applications/withdraw-all | POST | - | Void | ✅ 已存在 |
| 5 | /flow/student/applications/{id}/interview-response | POST | InterviewResponseRequest | Void | ✅ 已存在 |
| 6 | /flow/student/applications/{id}/offer-response | POST | OfferDecisionRequest | Void | ✅ 已存在 |
| 7 | /flow/student/favorites/apply-all | POST | - | Void | ✅ 已存在 |
| 8 | /flow/teacher/dashboard | GET | projectCode, department, major, grade | TeacherDashboardResponse | ✅ 已存在 |
| 9 | /flow/teacher/applications/{id}/interview | POST | InterviewInviteRequest | Void | ✅ 已存在 |
| 10 | /flow/teacher/schedule | POST | BatchScheduleRequest | Void | ✅ 已存在 |
| 11 | /flow/teacher/offers | POST | OfferBatchRequest | Void | ✅ 已存在 |
| 12 | /flow/teacher/projects | POST | PublishProjectRequest | Void | ✅ 已存在 |
| 13 | /flow/teacher/projects/{code}/second-round-request | POST | - | Void | ✅ 已存在 |
| 14 | /flow/teacher/projects/{code}/delegate | POST | DelegateReviewerRequest | Void | ✅ 已存在 |
| 15 | /flow/teacher/applications/{id}/role | POST | AssignRoleRequest | Void | ✅ 已存在 |
| 16 | /flow/student/delegated/offers | POST | OfferBatchRequest | Void | ✅ 已存在 |

### Module4 相关（`/api/module4/student`）— ⚠️ 路径冲突/双轨

| # | 路径 | 方法 | 参数 | 期望返回 | 后端状态 |
|---|------|------|------|---------|---------|
| 17 | /module4/student/requests | POST | CreateProjectRequestRequest | ProjectRequestResponse | ⚠️ 与 SelectionFlow #2 写入同一张表，逻辑不同 |
| 18 | /module4/student/requests/me | GET | - | List<ProjectRequestResponse> | ⚠️ 查询范围与 SelectionFlow 不同 |
| 19 | /module4/student/requests/{id}/withdraw | PATCH | - | ProjectRequestResponse | ⚠️ 与 SelectionFlow #3 逻辑不同 |

### 路径冲突检查
- **同名表冲突**：SelectionFlowService 和 Module4StudentService 都操作 `application` 表，但：
  - `submitApplication` 设置 `coverLetter = motivation.trim()`，**不设置 `motivation` 字段**
  - `createRequest` 设置 `motivation = payload.motivation()`，`coverLetter = truncate(motivation, 1000)`
  - `submitApplication` 的 MAX_ACTIVE_APPLICATIONS=5（所有申请计入）
  - `createRequest` 的 maxActiveRequests=5（仅 PENDING+PROVISIONAL_ACCEPTED+ACCEPTED 计入）
  - `submitApplication` 感知 secondRound/blindRecruiting/recommendationPolicy
  - `createRequest` **完全不感知**上述策略

---

## 3. 前后端接口对齐检查

### ❌ 后端已实现，但前端无入口

| # | 后端接口 | 功能描述 | 前端应有入口的位置 | 当前状态 |
|---|---------|---------|-----------------|---------|
| A1 | POST /flow/student/favorites/apply-all | 一键投递所有收藏项目 | StudentFavoritesView.vue 收藏列表顶部 | ❌ 无按钮，只能逐个点击"立即申请"跳转到详情页 |
| A2 | POST /flow/teacher/applications/{id}/role | 为已录取学生分配角色（组长/组员） | teacher/TeacherApplicationsView.vue 申请详情/档案页 | ❌ 新版无入口；旧版 TeacherApplicationsView.vue 有 |

### ⚠️ 前端有按钮，但后端逻辑不完整/不持久化

| # | 前端按钮 | 后端接口 | 问题描述 |
|---|---------|---------|---------|
| B1 | 批量排期中的 mode (online/offline) + locationOrLink | POST /flow/teacher/schedule | 后端接收参数但不持久化到数据库，刷新后丢失 |

### ⚠️ 前端状态值在后端不存在

| # | 前端位置 | 前端使用的状态值 | 后端实际枚举 | 风险 |
|---|---------|-----------------|------------|------|
| C1 | teacher/TeacherApplicationsView.vue `displayStatus` / `statusType` | `ADMITTED`, `WAITLIST` | `PENDING, PROVISIONAL_ACCEPTED, ACCEPTED, REJECTED, WITHDRAWN` | 状态判断永远不会命中，UI 显示异常 |
| C2 | StudentOfferView.vue `waitingList` 计算属性 | 将 `REJECTED` 和 `WITHDRAWN` 归入 waitingList | — | 命名语义错误，用户会困惑 |

---

## 4. Mock / 假数据清单

| 位置 | 内容 | 解决方案 |
|------|------|---------|
| TeacherProjectsView.vue | `DEMO_MODE = true`，使用 `teacherDemoDashboard` Mock 数据 | ⚠️ 需要切换为 `DEMO_MODE = false` 或从配置读取 |
| TeacherApplicationsView.vue (新版, teacher/) | `DEMO_MODE = false` 常量存在，但无实际 Mock 数据注入 | 无需替换，但需确认数据流 |
| StudentTrackerView.vue | 无 Mock 数据，全部走 API | ✅ 正常 |
| TeacherApplicationsView.vue (旧版, views/) | 无 Mock 数据 | 该文件疑似废弃 |

---

## 5. 数据库依赖分析

### 已有数据（无需新建表）

| 表 | 用途 | 所需字段 |
|----|------|---------|
| application | 申请记录 | application_id, student_id, teacher_id, project_code, status, cover_letter, motivation, selected_resume_url, selected_resume_ref, selected_resume_label, interview_slots, selected_interview_slot, interview_accepted, offer_expire_at, waiting_rank, assigned_role, second_round_application, special_approval, special_request_id, is_group_leader_request |
| project | 项目信息 | project_code, title, capacity, current_members, ra_positions, status, second_round_requested, second_round_requested_at, delegated_reviewer_account_id |
| student | 学生信息 | student_id, name, department, major, grade, skills, resume_links, profile_summary |
| teacher | 教师信息 | teacher_id, name, department, email, phone |
| system_policy_settings | 全局策略 | blind_recruiting, second_round_enabled, second_round_initialized_at, recommendation_policy |
| project_member | 项目成员 | member_id, project_code, student_id, role, join_time |
| operation_log | 操作日志 | log_id, action_type, metadata(含 applicationId, projectCode 等) |

### 需要字段补充（⚠️ 需确认）
- `application` 表缺少 `interview_mode` (online/offline) 和 `interview_location_or_link` 字段，导致 BatchScheduleRequest 中的会议信息无法持久化。

---

## 6. 已发现的 Bug / 不一致清单

| # | 问题 | 影响 | 建议修复方向 |
|---|------|------|-----------|
| B1 | **双轨 API 冲突**：SelectionFlow 和 Module4 同时写入 application 表 | 数据不一致，策略绕过 | 统一入口，废弃 Module4 的 createRequest/withdrawRequest，或彻底拆分两张表 |
| B2 | **前端状态类名语义混乱**：PROVISIONAL_ACCEPTED → 'interview'，ACCEPTED → 'waiting' | CSS 样式和状态含义不匹配 | 重命名 statusClass/statusCss，使类名与状态语义一致 |
| B3 | **前端存在不存在的状态值**：ADMITTED、WAITLIST | 前后端枚举不一致，可能导致 UI 显示异常 | 前端移除 ADMITTED/WAITLIST，与后端 ApplicationStatus 枚举对齐 |
| B4 | **TeacherApplicationsView 双版本并存** | 维护负担，旧版可能仍被某些链接引用 | 确认旧版是否废弃，若废弃在 Phase 5 删除 |
| B5 | **BatchSchedule 会议信息不持久化**：mode/locationOrLink 不传 Entity | 刷新后丢失面试方式信息 | 在 application 表新增 mode 和 location_or_link 字段，或存入 interviewSlots JSON |
| B6 | **二轮时间窗口未校验**：isSecondRoundMode 只检查 secondRoundEnabled && slided，不校验当前时间是否在 secondRoundInitializedAt 之后 | 管理员提前开启后，学生可能过早进入二轮 | 添加时间窗口校验逻辑 |
| B7 | **applyAllFavorites 不感知 secondRoundMode** | 学生在二轮模式下一键投递收藏，可能突破"仅允许1个二轮申请"限制 | 在 applyAllFavorites 中添加 secondRound 校验 |
| B8 | **前端混合语言**：StudentTrackerView 表格头为英文，其他为中文 | 用户体验不一致 | 统一文案语言（按 PBI 规范） |
| B9 | **后端已实现但前端无入口**：apply-all favorites、assignRole | 功能做了但用户用不到 | 前端补充对应按钮/交互 |
| B10 | **DEMO_MODE 硬编码**：TeacherProjectsView.vue 中 `DEMO_MODE = true` | 永远无法调用真实后端 | 改为 `false` 或从环境配置读取 |
| B11 | **waitingList 语义错误**：StudentOfferView 将 REJECTED/WITHDRAWN 放入 waitingList | 用户看到"候补"里是被拒/撤回的申请 | 重命名或重新分组 |

---

## 7. 任务表草稿

```
[ ] T1: 统一申请提交入口 — ★ 需要人类先批准（SelectionFlow vs Module4 二选一或彻底拆分）
[ ] T2: 修复前端状态枚举，移除 ADMITTED/WAITLIST，对齐后端 ApplicationStatus
[ ] T3: 修复 statusClass/statusCss 语义混乱
[ ] T4: 持久化 BatchSchedule 的 mode 和 locationOrLink
[ ] T5: 添加二轮时间窗口校验（secondRoundInitializedAt）
[ ] T6: 修复 applyAllFavorites 在二轮模式下的限制逻辑
[ ] T7: 确认并清理旧版 TeacherApplicationsView.vue
[ ] T8: 统一前端申请相关页面的文案语言
[ ] T9: 前端补充缺失的入口（apply-all favorites、assignRole）
[ ] T10: 修复 TeacherProjectsView DEMO_MODE 硬编码
[ ] T11: 修复 StudentOfferView waitingList 语义错误
```

---

## Phase 2 你需要确认的问题

- [ ] **Q1**: Module4 的 `/module4/student/requests` 和 SelectionFlow 的 `/flow/student/applications` 是否应合并为单一入口？如果保留双入口，如何确保策略一致性？
- [ ] **Q2**: `application` 表是否需要新增 `interview_mode` (VARCHAR(20)) 和 `interview_location_or_link` (VARCHAR(500)) 字段来持久化面试排期信息？
- [ ] **Q3**: 二轮征集的时间窗口校验策略是什么？是"管理员开启后立即生效"还是"到指定时间后才生效"？
- [ ] **Q4**: 正常志愿与征集志愿的完整流程如何定义？两者的切换条件、互斥规则、数据隔离策略是什么？
- [ ] **Q5**: 各角色在各申请状态下的权限边界如何定义？（如学生在 PENDING/PROVISIONAL_ACCEPTED/ACCEPTED 分别能做什么）
