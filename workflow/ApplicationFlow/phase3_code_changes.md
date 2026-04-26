# Phase 3 代码变更记录 - ApplicationFlow

> 决策基线：`phase2_tasks.md` 中 Q1~Q6 均按已确认方案执行。

## 批次 1：清理与前端状态对齐

### T10 删除旧版 TeacherApplicationsView

- 文件：`frontend/cpt202-frontend/src/views/TeacherApplicationsView.vue`
- 结果：旧页面已物理删除，router 继续指向 `views/teacher/TeacherApplicationsView.vue`

### T11 处理 TeacherProjectsView 的 DEMO_MODE

- 说明：上一轮修改了 `frontend/cpt202-frontend/src/views/teacher/TeacherProjectsView.vue`
- 补充核实：router 实际挂载的是 `frontend/cpt202-frontend/src/views/TeacherProjectsView.vue`
- 结论：后续处理老师项目页时应以 router 指向文件为准

### T2/T3/T12 状态语义对齐

- `frontend/cpt202-frontend/src/composables/useStudentDashboard.js`
  - `statusClass` 改为 `pending / provisional / accepted / rejected / withdrawn`
  - 增加 `isSecondRoundMode()` 和 `isSlided()`
- `frontend/cpt202-frontend/src/views/StudentTrackerView.vue`
  - `statusCss` 改为与后端状态一致
  - 增加二轮 banner 与 clearing-mode 样式
- `frontend/cpt202-frontend/src/views/StudentOfferView.vue`
  - `waitingList` 重命名为 `terminalResults`
- `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`
  - 补清 `ADMITTED / WAITLIST` 残留

## 批次 2：后端流程与权限校验

### T6 二轮时间窗口

- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
- 新增 `isSecondRoundActive(SystemPolicySettings settings, boolean slided)`
- 规则：
  - `secondRoundEnabled = true`
  - `secondRoundInitializedAt != null`
  - `secondRoundInitializedAt <= now`
  - `slided = true`

### T7 Offer 48h 超期自动失效

- `SelectionFlowService.java`
- 新增 `expireOverdueOffers(List<Application>)`
- 应用位置：
  - `getStudentDashboard`
  - `submitApplication`
  - `applyAllFavorites`
  - `getTeacherDashboard`
  - `issueOffers`

### T9 权限边界

- `SelectionFlowService.java`
- reject 逻辑调整为：
  - 若申请已有面试时段且学生尚未回复，则不能 reject
  - 若申请尚未安排面试，则允许直接 reject

## 批次 3：数据持久化与前端入口

### T4 面试形式 / 地点持久化

- `backend/src/main/java/com/cpt202/backend/entity/Application.java`
  - 新增 `interviewMode`
  - 新增 `interviewLocationOrLink`
- `backend/src/main/java/com/cpt202/backend/dto/flow/StudentDashboardResponse.java`
  - 学生申请卡片增加两个字段
- `backend/src/main/java/com/cpt202/backend/dto/flow/TeacherDashboardResponse.java`
  - 教师申请卡片增加两个字段
- `backend/src/main/java/com/cpt202/backend/LegacySchemaPatch.java`
  - 兼容旧数据库列补丁
- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
  - `batchScheduleInterviews` 持久化并回传这两个字段

### T5 缺失前端入口

- `frontend/cpt202-frontend/src/views/StudentFavoritesView.vue`
  - 重写页面
  - 增加“一键投递全部收藏”
  - 二轮阶段禁用并提示
- `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`
  - 学生档案弹层增加角色分配入口
  - 展示并回填面试形式 / 地点 / 候选时段

## 批次 4：统一申请提交入口

### T1 退役 Module4 写接口

- `backend/src/main/java/com/cpt202/backend/exception/Module4ApiException.java`
  - 新增 `gone(...)`
- `backend/src/main/java/com/cpt202/backend/service/Module4StudentService.java`
  - 以下接口统一返回结构化 `410 Gone`
    - `createRequest`
    - `getMyRequests`
    - `withdrawRequest`

### T8 二轮下禁止 apply-all favorites

- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
  - `applyAllFavorites` 在二轮模式下返回失败
- `frontend/cpt202-frontend/src/views/StudentFavoritesView.vue`
  - 按钮禁用并展示引导说明

## 本轮验证

- Backend compile: PASS
- Frontend production build: PASS

## 尚未完成

- `workflow/ApplicationFlow/phase4_smoke_test.ps1` 尚未补齐
- 仍缺一次真实 API 级别的冒烟 PASS 记录
