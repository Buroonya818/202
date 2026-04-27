# Phase 1 分析报告 - ApplicationInterviewFlowFix

> 需求契约主文档：`工具/开发AI任务单_Application与面试流程修复.md`
>
> 执行规则：如果本分析与需求契约冲突，以需求契约为准。

## 1. 交互元素清单 (Interaction Mapping)

### 学生端

| 元素 | 触发事件 | 技术路径 | 用户视角 (User Perspective) | 当前状态 |
|------|---------|---------|---------------------------|---------|
| 项目大厅卡片“申请”按钮 | click | `StudentHallView.vue` -> `POST /api/flow/student/applications` | 学生希望继续申请项目 | ⚠️ 已接受 Offer 后主逻辑正确锁定，但缺少明确提醒 |
| 收藏页卡片“申请”按钮 | click | `StudentFavoritesView.vue` -> `POST /api/flow/student/applications` | 学生希望从收藏项目继续申请 | ⚠️ 已接受 Offer 后主逻辑正确锁定，但缺少明确提醒 |
| 面试邀请卡片查看/接受时段 | click | `StudentOfferView.vue` -> `GET /api/flow/student/applications` + `POST /api/flow/student/applications/{id}/interview-response` | 学生希望看到并确认面试安排 | ⚠️ 页面没有完整展示面试模式、地点/会议链接 |
| 接受 Offer | click | `StudentOfferView.vue` -> `POST /api/flow/student/applications/{id}/offer-response` | 学生确认加入某个老师项目 | ✅ 主流程正确；接受后会自动关闭其他申请 |

### 教师端

| 元素 | 触发事件 | 技术路径 | 用户视角 (User Perspective) | 当前状态 |
|------|---------|---------|---------------------------|---------|
| 申请列表 | mount | `TeacherApplicationsView.vue` -> `GET /api/flow/teacher/dashboard` | 老师查看当前仍需处理的申请 | ⚠️ 当前会继续显示 `REJECTED` / `ACCEPTED` 等终态申请 |
| 批量安排面试 | click | `TeacherApplicationsView.vue` -> `POST /api/flow/teacher/schedule` | 老师给学生发送候选时段与会议信息 | ⚠️ 候选时段可重复；无 5 个上限；链接/地点缺失时仍可发送 |
| 快捷候选时段按钮 | click | `TeacherApplicationsView.vue` 本地表单逻辑 | 老师快速添加常用面试时间 | ⚠️ 同一时段重复点击会产生重复值 |
| Reject 操作 | click | `TeacherApplicationsView.vue` -> `POST /api/flow/teacher/offers` | 老师拒绝某个学生申请 | ⚠️ 当前对已 `ACCEPTED` 申请仍可能继续 Reject |

> **用户视角关键点**：
> - 学生最在意的是“为什么现在不能申请”和“面试具体怎么参加”。
> - 老师最在意的是“列表里只看到还需要处理的人”和“操作后状态不要反常回退”。

---

## 2. API 接口清单

| # | 路径 | 方法 | 参数 | 期望返回 | 后端状态 |
|---|------|------|------|---------|---------|
| 1 | `/api/flow/student/projects` | GET | keyword/department/tag... | StudentProjectsResponse | ✅ 已存在 |
| 2 | `/api/flow/student/favorites` | GET | keyword/department/tag... | StudentProjectsResponse | ✅ 已存在 |
| 3 | `/api/flow/student/applications` | GET | - | StudentApplicationsResponse | ✅ 已存在 |
| 4 | `/api/flow/student/applications` | POST | SubmitApplicationRequest | Result<Void> | ✅ 已存在 |
| 5 | `/api/flow/student/applications/{id}/offer-response` | POST | OfferDecisionRequest | Result<Void> | ✅ 已存在 |
| 6 | `/api/flow/teacher/dashboard` | GET | projectCode/department/major/grade | TeacherDashboardResponse | ✅ 已存在 |
| 7 | `/api/flow/teacher/schedule` | POST | BatchScheduleRequest | Result<Void> | ✅ 已存在 |
| 8 | `/api/flow/teacher/offers` | POST | OfferBatchRequest | Result<Void> | ✅ 已存在 |

### 路径冲突检查

- 本任务范围内未发现新的“同名不同功能”路径冲突。
- 但老师端“申请列表展示什么”和后端 `GET /api/flow/teacher/dashboard` 的过滤定义当前不一致，需统一。

---

## 3. 前后端接口对齐检查

### ⚠️ 前端有入口，但后端保护不足

| # | 前端入口 | 后端接口 | 问题描述 |
|---|---------|---------|---------|
| A1 | 老师端 Reject 操作 | `POST /api/flow/teacher/offers` | 后端未充分阻止对 `ACCEPTED` 申请继续执行 Reject |
| A2 | 老师端发送排期邀请 | `POST /api/flow/teacher/schedule` | 后端未强制校验线上链接/线下地点是否必填 |

### ⚠️ 后端有数据，但前端没正确展示

| # | 后端返回字段 | 前端页面 | 问题描述 |
|---|-------------|---------|---------|
| B1 | `interviewMode` | `StudentOfferView.vue` | 页面未展示真实线上/线下面试模式 |
| B2 | `interviewLocationOrLink` | `StudentOfferView.vue` | 页面未展示地点或会议链接 |

### ⚠️ 前后端对“申请处理列表”定义不清

| # | 场景 | 当前现象 | 影响 |
|---|------|---------|------|
| C1 | 人工 Reject 后 | `REJECTED` 申请仍在老师申请列表中 | 老师误以为仍需处理 |
| C2 | 学生接受 Offer 后 | `ACCEPTED` 申请仍在老师申请列表中 | 老师还能继续误操作 |
| C3 | 学生接受别的老师 Offer 后，本申请被系统自动关闭为 `REJECTED` | 该终态申请可能仍在别的老师列表中 | 列表语义混乱 |

---

## 4. Mock / 假数据清单

| 位置 | 内容 | 解决方案 |
|------|------|---------|
| `StudentOfferView.vue` | 非 Mock，但前端把真实面试数据简化成抽象文案 | 直接使用真实字段渲染 |
| `TeacherApplicationsView.vue` | 非 Mock，但本地表单逻辑允许重复和缺失值 | 修正前端表单逻辑并补后端校验 |

---

## 5. 数据库依赖分析

### 已有数据（无需新建表）

| 表 | 用途 | 所需字段 |
|----|------|---------|
| `application` | 学生申请、面试、Offer 主数据 | `status`, `interview_slots`, `selected_interview_slot`, `interview_accepted`, `interview_mode`, `interview_location_or_link`, `offer_expire_at` |
| `project_member` | 学生正式加入项目后的成员记录 | `student_id`, `project_code`, `role`, `join_time` |
| `project` | 项目信息 | `project_code`, `teacher_id`, `capacity`, `current_members` |

### 需要新建的表（⚠️ 需人类确认）

- 本任务当前**不允许**新增表。

### 需要新增的字段（⚠️ 需人类确认）

- 本任务当前**不允许**新增字段。
- `Application` 实体中已存在 `interviewMode` 和 `interviewLocationOrLink` 字段，不应再为本任务新增新的状态/原因字段。

---

## 6. 已发现的 Bug / 不一致清单

| # | 问题 | 影响 | 建议修复方向 |
|---|------|------|-----------|
| B1 | 学生已接受 Offer 后，申请入口缺少明确提醒 | 用户不知道为什么不能申请 | 在学生端入口补明确提示，不改主业务锁定逻辑 |
| B2 | 老师端候选时段可重复 | 面试候选数据脏、体验差 | 前端去重 + 后端 sanitize 后继续兜底 |
| B3 | 老师端候选时段无 5 个上限 | 候选时段可无限扩张 | 前后端同时限制 |
| B4 | 线上缺链接 / 线下缺地点也能发送排期邀请 | 面试安排信息不完整 | 前端阻止提交 + 后端强校验 |
| B5 | 学生端未展示真实面试模式和地点/链接 | 学生无法获取完整面试信息 | 使用接口返回字段真实渲染 |
| B6 | 老师可对 `ACCEPTED` 申请继续 Reject | 终态申请被错误回写，流程破坏 | 后端拒绝非法流转，前端移除终态记录 |
| B7 | `REJECTED` 申请仍出现在老师申请列表 | 列表不再代表“待处理” | 统一申请列表过滤定义，只保留处理中申请 |
| B8 | 学生接受别的老师 Offer 后，本申请自动变 `REJECTED`，但仍可能出现在别的老师列表中 | 列表语义混乱 | 终态申请统一从老师申请处理列表移除 |

---

## 7. 任务表草稿

```
[ ] T1: 补学生端“已接受 Offer 后不可继续申请”的明确提醒
[ ] T2: 修复老师端候选时段重复与上限 5 个问题
[ ] T3: 修复老师端线上链接 / 线下地点必填校验
[ ] T4: 修复学生端面试模式、地点 / 会议链接展示
[ ] T5: 修复老师端不能继续对 ACCEPTED 申请执行 Reject
[ ] T6: 修复老师申请列表过滤，移除 REJECTED / WITHDRAWN / ACCEPTED
[ ] T7: 校验后端接口和前端列表对“待处理申请”的定义一致
```

---

## Phase 2 你需要确认的问题

- [ ] **Q1**：老师“申请处理列表”是否明确定义为只保留“仍需处理”的申请，因此所有终态申请（至少 `REJECTED`、`WITHDRAWN`、`ACCEPTED`）都应从该列表移除？
- [ ] **Q2**：本任务是否明确禁止新增状态枚举与新增数据库字段，而是复用现有 `REJECTED` / `ACCEPTED` 等状态？
- [ ] **Q3**：学生端“已接受 Offer 后不可继续申请”的需求，本次只补明确提醒，不改变现有锁定时机与主业务逻辑，是否确认？
