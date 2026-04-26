# Application Phase Refinement Handoff

## Summary

Current `ApplicationStatus` is too coarse for the student and teacher workflow.
The database-level enum currently has only 5 English values:

- `PENDING`
- `PROVISIONAL_ACCEPTED`
- `ACCEPTED`
- `REJECTED`
- `WITHDRAWN`

The core problem is that `PENDING` is overloaded:

1. Student just submitted an application
2. Teacher has already sent interview slots and is waiting for the student response
3. Some interview-progress states are still inferred from side fields instead of the main status

So the current UI does not really render a complete workflow state machine from `status` alone.
It derives sub-states from additional fields in `Application`, mainly:

- `interviewSlots`
- `selectedInterviewSlot`
- `interviewAccepted`
- `offerExpireAt`
- `secondRoundApplication`
- `withdrawnAt`

Because of that:

- Teacher-side UI can keep showing a coarse `PENDING`/pending-like state for too long
- Student-side and teacher-side each implement their own state inference logic
- Future second-round / supplementary-choice reuse becomes harder if this remains fragmented

## Recommended Direction

Do **not** immediately explode the database enum into many new persistent status codes.
First introduce a backend-derived workflow phase, for example `applicationPhase`, while keeping the existing `ApplicationStatus` for compatibility and existing business transitions.

Recommended English phase candidates:

- `SUBMITTED`
- `INTERVIEW_INVITED`
- `INTERVIEW_CONFIRMED`
- `INTERVIEW_DECLINED`
- `OFFER_SENT`
- `ACCEPTED`
- `REJECTED`
- `WITHDRAWN`
- optional: `OFFER_EXPIRED`

## Key Principles

- All new codes must remain in English
- Keep existing `ApplicationStatus` first, do not break current backend transitions carelessly
- Add one centralized backend phase resolver
- Derive phase from `status + interview fields + offerExpireAt + secondRoundApplication`
- Make both student and teacher DTOs expose the new phase field
- Switch student and teacher UI to render the finer-grained phase instead of raw coarse status where appropriate
- Prepare for second-round / supplementary-choice reuse, so avoid a design that only works for the current round

## Important Risk

This is **not** a pure display-layer change.
Several backend branches in `SelectionFlowService` still depend on `ApplicationStatus` for business rules, including:

- submit application
- withdraw application
- respond to interview
- send interview invitation
- issue offer
- reject application
- expire overdue offer
- final cleanup / forced rejection branches

So the implementation must inspect all current `ApplicationStatus`-based transitions and carefully decide:

- which parts should remain business-state based
- which parts should move to derived phase for rendering

Do not blindly replace business logic with phase logic.

## Suggested Execution Plan

1. Read and map all current transitions in `SelectionFlowService`
2. Introduce a centralized phase resolver in backend
3. Add `phase` and, if helpful, English labels to student/teacher DTOs
4. Update teacher application UI to stop treating everything as coarse `PENDING`
5. Update student workflow views to use backend-provided phase consistently
6. Keep current `ApplicationStatus` compatibility until the new phase path is stable
7. Run backend compile and frontend build
8. Report what changed, what was verified, and remaining risks

## Files To Read First

1. `backend/src/main/java/com/cpt202/backend/enums/ApplicationStatus.java`
2. `backend/src/main/java/com/cpt202/backend/entity/Application.java`
3. `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
4. `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`
5. `frontend/cpt202-frontend/src/composables/studentFlowShared.js`
6. `frontend/cpt202-frontend/src/views/StudentTrackerView.vue`
7. `frontend/cpt202-frontend/src/views/StudentOfferView.vue`
8. `frontend/cpt202-frontend/src/views/StudentHallView.vue`
9. `frontend/cpt202-frontend/src/views/StudentFavoritesView.vue`
10. `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`

## Prompt For The Next AI

```text
请用中文工作，并且先阅读以下文件后再开始，不要先问我确认：

1. backend/src/main/java/com/cpt202/backend/enums/ApplicationStatus.java
2. backend/src/main/java/com/cpt202/backend/entity/Application.java
3. backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java
4. backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java
5. frontend/cpt202-frontend/src/composables/studentFlowShared.js
6. frontend/cpt202-frontend/src/views/StudentTrackerView.vue
7. frontend/cpt202-frontend/src/views/StudentOfferView.vue
8. frontend/cpt202-frontend/src/views/StudentHallView.vue
9. frontend/cpt202-frontend/src/views/StudentFavoritesView.vue
10. frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue

任务目标：
我要你把当前学生端 / 老师端的申请流程状态做细化，但请注意不要直接粗暴重构数据库主状态机。

当前现状是：
- 数据库主状态 ApplicationStatus 只有 5 个英文值：
  PENDING / PROVISIONAL_ACCEPTED / ACCEPTED / REJECTED / WITHDRAWN
- 其中 PENDING 被复用了：
  1. 学生刚提交申请
  2. 老师发出面试邀请，等待学生回应
  3. 某些面试确认后的阶段，主状态也没有明确细分
- 学生端和老师端现在很多“流程阶段”其实是靠这些字段推断：
  interviewSlots
  selectedInterviewSlot
  interviewAccepted
  offerExpireAt
  secondRoundApplication

我要的方向：
1. 保留现有 ApplicationStatus，先不要直接把数据库枚举大面积打碎
2. 在后端增加一层统一的“派生流程相位”字段，例如 applicationPhase
3. 所有 phase / status code 一律使用英文
4. 学生端和老师端都改为优先显示 phase，而不是直接显示粗粒度 status
5. 同时检查 SelectionFlowService 里所有基于 ApplicationStatus 的流程判断，确认哪些只是显示问题，哪些是业务判断，不能误伤现有轮转逻辑
6. 要为后续补录 / second round / 征集志愿预留复用空间，不要做成只能服务当前一轮申请的结构

推荐 phase 方向：
- SUBMITTED
- INTERVIEW_INVITED
- INTERVIEW_CONFIRMED
- INTERVIEW_DECLINED
- OFFER_SENT
- ACCEPTED
- REJECTED
- WITHDRAWN
- 如有必要可加 OFFER_EXPIRED

你需要完成的工作：
1. 先梳理当前后端状态流转点，并给我一个简短实施计划
2. 然后直接改代码，不要只停留在分析
3. 在后端实现统一 phase resolver
4. 在 student / teacher 返回 DTO 中补充 phase 字段和英文 label（如你认为需要）
5. 修改学生端和老师端页面，统一使用新的 phase 展示更细的状态
6. 检查并修复现有依赖 status 的显示逻辑，避免老师端一直只看到 PENDING
7. 不要动无关脏文件
8. 完成后跑后端编译、前端 build，并给我最小回归结果
9. 最后用中文汇报：改了什么、验证了什么、还有什么风险

额外要求：
- 所有新增状态码必须是英文
- 不要只改文案，要改成真正统一的后端 phase 方案
- 尤其注意 SelectionFlowService 里现有基于 ApplicationStatus 的业务分支，不要把提交 / 撤回 / 面试 / offer / 超时这些流程弄坏
- 优先保证兼容现有逻辑，再逐步把 UI 切到 phase
```

