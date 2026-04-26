# Agent 接力记录 - ApplicationFlow 修复

> 创建时间: 2026-04-26
> 当前阶段: Phase 4 前的代码实现已完成，正在补验证记录

## 当前进度

- ✅ 批次 1 已完成
- ✅ 批次 2 已完成
- ✅ 批次 3 已完成
- ✅ 批次 4 已完成
- ⏳ Phase 4 API smoke test 仍未补齐脚本与 PASS 记录

## 本轮完成项

### 批次 2：后端流程与权限校验

- `SelectionFlowService.java`
  - 补上 `isSecondRoundActive(settings, slided)`，二轮必须同时满足：
    - `secondRoundEnabled = true`
    - `secondRoundInitializedAt <= now`
    - 学生处于 `slided = true`
  - 增加 `expireOverdueOffers(...)`，将超期的 `PROVISIONAL_ACCEPTED` 自动转成 `REJECTED`
  - 在学生/教师 dashboard 查询和教师批量决策前执行超期处理
  - 修正 reject 权限边界：只有“已安排面试且学生尚未回复”时才禁止 reject；未安排面试的申请可直接 reject
  - `applyAllFavorites` 在二轮模式下直接拒绝

### 批次 3：数据持久化与前端入口

- `Application.java`
  - 新增 `interviewMode`
  - 新增 `interviewLocationOrLink`
- `StudentDashboardResponse.java`
  - 学生申请卡片增加 `interviewMode` / `interviewLocationOrLink`
- `TeacherDashboardResponse.java`
  - 教师申请卡片增加 `interviewMode` / `interviewLocationOrLink`
- `LegacySchemaPatch.java`
  - 为旧 H2 库补 `application.interview_mode`
  - 为旧 H2 库补 `application.interview_location_or_link`
- `SelectionFlowService.java`
  - `batchScheduleInterviews` 持久化面试形式与地点/链接
- `StudentFavoritesView.vue`
  - 重写页面为可维护版本
  - 增加“一键投递全部收藏”
  - 二轮阶段自动禁用并给出提示
- `teacher/TeacherApplicationsView.vue`
  - 学生档案弹层增加角色分配下拉
  - 展示已持久化的面试形式、地点/链接和候选时段
  - 单人排期时回填已保存的面试信息

### 批次 4：统一申请入口

- `Module4ApiException.java`
  - 新增 `gone(...)`
- `Module4StudentService.java`
  - 退役以下写接口，统一收口到 SelectionFlow：
    - `createRequest`
    - `getMyRequests`
    - `withdrawRequest`
  - 现在会返回结构化 `410 Gone`，提示改用 `/api/flow/*`

## 额外修正

- `teacher/TeacherApplicationsView.vue`
  - 清理 `ADMITTED` / `WAITLIST` 残留，统一到当前真实状态枚举：
    - `PENDING`
    - `PROVISIONAL_ACCEPTED`
    - `ACCEPTED`
    - `REJECTED`
    - `WITHDRAWN`
- 学生收藏页与教师申请页补了一部分中文文案统一

## 校验结果

- Backend compile: PASS
  - `C:\Users\Administrator\.m2\wrapper\dists\apache-maven-3.9.12\59fe215c0ad6947fea90184bf7add084544567b927287592651fda3782e0e798\bin\mvn.cmd -q -DskipTests compile`
- Frontend build: PASS
  - `npm.cmd run build`

## 重要备注

- 路由实际挂载的教师项目页是：
  - `frontend/cpt202-frontend/src/views/TeacherProjectsView.vue`
- 不是：
  - `frontend/cpt202-frontend/src/views/teacher/TeacherProjectsView.vue`
- 因此上一轮对 `teacher/TeacherProjectsView.vue` 的修改不是路由实际入口，后续如要继续修老师项目页，先看 router。

## 后续建议

1. 如果要严格按 workflow 收口，下一步应补 `phase4_smoke_test.ps1` 并跑一次实际 API 冒烟。
2. 如果当前目标是交付实现代码，本轮代码改动已经完成，可直接进入 review / commit。
