# Workspace Page Design Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:executing-plans` or `superpowers:subagent-driven-development` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 Workspace 从“多功能工具集合”调整为 accepted project 之后的结题任务工作台，让学生端回答“我现在该做什么”，教师端回答“我有哪些项目需要处理”。

**Architecture:** 本轮沿用现有简单数据库模型：`ProjectClosure` 承载共享 final poster、300 字 project summary、发布/结题相关状态；`ProjectArtifact` 仅作为 final work / generic uploads 的兼容记录。实现以现有 Workspace API 和现有 Vue 页面为基础，优先调整页面结构、可见入口、评价可见性、poster 决策语义；只在现有后端契约无法支撑产品语义时做最小后端修改。

**Tech Stack:** Spring Boot 3.5 + Java 21 + H2 + JPA；Vue 3 + Vite + Vue Router + Element Plus + Axios。

---

## 0. 文档性质

本文是后续实现窗口使用的执行任务卡，不是报告素材，也不是表示功能已经完成。

主要产品依据：

- `workflow/WorkspaceRedesign/workspace_page_design_discussion_record.md`
- `workflow/WorkspaceRedesign/workspace_outcome_database_discussion.md`
- `ai_memory/database_structure_current.md`

历史 Phase 文档只能作为代码位置参考：

- `workflow/WorkspaceRedesign/phase1_analysis.md`
- `workflow/WorkspaceRedesign/phase2_tasks.md`
- `workflow/WorkspaceRedesign/phase3_handoff_for_next_agent.md`

这些旧文档中关于 `Final Work`、`Artifacts`、`Closure Survey`、独立 `Open Evaluation`、自动 completed 条件的部分，和本轮新页面定位存在冲突时，以本文和设计讨论记录为准。

---

## 1. 明确范围

### 1.1 本轮要做

- 学生 Workspace 改为纵向结题流程页。
- 教师 Workspace 保留两级结构：项目卡片首页 + 单项目详情页。
- `Project Outcome` 成为结题核心板块，poster 在上，summary 在下。
- Poster 是结题硬条件；summary 为空时提醒但不阻止。
- 学生和教师在老师做出结题决定前都可编辑同一份 poster / summary。
- 只有教师可以执行 `Publish` / `Keep Private`。
- `Publish` / `Keep Private` 表示教师下达结题决定：Outcome 锁定，评价入口解锁，页面不自动跳转。
- Pending exit 时学生整个 Workspace 锁住，不展示 Outcome、评价、退出原因或项目内容。
- 教师拒绝退出时必须填写反馈；学生解锁后只看到最后一次老师反馈。
- 学生匿名评价老师：教师不能看到内容、状态、人数或是否提交。
- 老师评价学生：学生可见，提交后锁定。
- 曾被老师拒绝退出的学生保留在项目里，但学生评价老师和老师评价该学生都免除。
- 隐藏主流程入口：`Final Work / Upload Work`、`Artifacts / Final Work`、`Closure Survey`、独立 `Open Evaluation`。
- 保留底层兼容接口，不在本轮清理数据库或删除旧 endpoint。

### 1.2 本轮不做

- 不新增 `ProjectOutcome`、`PastShowcase`、`ShowcaseEntry` 或其他 completed showcase 新表。
- 不把 `workflow/SecondRoundCollectionFlow/` 作为 Workspace UI 设计主参考。
- 不新增管理员 completed 归档入口。
- 不设计管理员 completed 触发机制。
- 不把 Workspace 做成文件管理中心。
- 不把教师首页改成表格列表。
- 不在学生端回显匿名评价内容，也不允许学生修改已提交的匿名评价。
- 不让教师端看到学生匿名评价内容、状态或完成数量。

---

## 2. 当前活跃文件地图

### 2.1 前端主要修改点

- `frontend/cpt202-frontend/src/views/StudentWorkspaceView.vue`
  - 学生 Workspace 主页面。
  - 当前仍有 `Final Work` 工具卡、退出卡、评价卡等并列工具入口。
  - 需要改成纵向流程，并在 pending exit 时整页锁住。

- `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue`
  - 教师 Workspace 首页。
  - 当前已有项目卡片，但顶部 metrics 和底部 pending panel 信息偏多。
  - 需要保留卡片结构，弱化统计面板，项目卡片只保留必要判断信息。

- `frontend/cpt202-frontend/src/views/TeacherWorkspaceProjectView.vue`
  - 教师单项目详情页。
  - 当前已有 `Team Members` / `Project Closure` 切换。
  - 当前仍有 `Artifacts / Final Work`、`Closure Survey`、独立 `Open Evaluation Stage`。
  - 需要隐藏这些主入口，并把 `Publish` / `Keep Private` 改成结题决定入口。

- `frontend/cpt202-frontend/src/components/ProjectOutcomePanel.vue`
  - 共享 Outcome 展示/编辑组件。
  - 当前已支持 poster、summary、upload/save、published/private/ready 状态。
  - 需要确保 poster 在上、summary 在下，在小屏也不变成混乱的并排工具面板。

- `frontend/cpt202-frontend/src/views/StudentProjectDetailView.vue`
  - 项目详情页。
  - 需要验证 published outcome 在 Project Detail 可见，private outcome 不对外可见。

- `frontend/cpt202-frontend/src/views/SharedShowcaseView.vue`
  - Showcase 页面。
  - 需要验证 published outcome 进入 Showcase，private outcome 不进入 Showcase。

- `frontend/cpt202-frontend/src/router/index.js`
  - 已有路由：
    - `/student/workspace`
    - `/teacher/workspace`
    - `/teacher/workspace/projects/:projectCode`
  - 本轮不新增 Workspace 路由，优先复用这些 route target。

### 2.2 后端主要核对点

- `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`
  - 已有 Workspace API 入口。

- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
  - Workspace 数据聚合、poster/summary 保存、发布决定、评价、退出申请处理。
  - 当前 `decideWorkspacePosterPublication` 只保存 poster publication decision。
  - 当前 `openWorkspaceEvaluationStage` 是独立评价开启动作。
  - 当前 `resolveEvaluationStageBlocker` 仍要求 final work artifact。
  - 当前 `toWorkspaceEvaluationResponse` 会返回学生评价内容和状态，需按角色收敛。

- `backend/src/main/java/com/cpt202/backend/dto/flow/WorkspaceClosureResponse.java`
  - 当前包含 artifacts、survey、evaluation count、canOpenEvaluation 等字段。
  - 可保留字段兼容，但教师 UI 不应展示学生匿名评价 count。

- `backend/src/main/java/com/cpt202/backend/dto/flow/WorkspaceEvaluationResponse.java`
  - 当前包含 `studentEvaluated`、`studentRating`、`studentReview`、`studentSurvey`。
  - 教师侧响应不能暴露这些真实值。

- `backend/src/test/java/com/cpt202/backend/integration/flow/WorkspaceOutcomeIntegrationTest.java`
  - 当前已有 Workspace outcome 集成测试。
  - 本轮后端行为变化优先扩展此测试类。

---

## 3. 核心实现策略

### 3.1 状态语义采用最小改法

本轮不引入管理员 completed 状态机。建议实现时采用以下最小状态语义：

- `ProjectClosureStatus.OPEN`
  - Outcome 可编辑。
  - 学生和教师都可更新 poster / summary。
  - 教师可在 poster 已存在时做 `Publish` / `Keep Private` 决定。

- `ProjectClosureStatus.EVALUATION_OPEN`
  - 表示教师已经做出结题决定。
  - Outcome 锁定。
  - 学生和教师评价入口按规则解锁。
  - 页面不自动跳转，不自动弹评价表单。

- `ProjectClosureStatus.COMPLETED`
  - 继续作为已有只读归档状态展示。
  - 本轮不新增管理员触发。
  - 如果现有后端已有自动 complete 行为，修改评价免除规则时必须保证它不会等待免评学生。

这意味着 `Publish` / `Keep Private` 点击后，后端应把 closure 从 `OPEN` 推进到 `EVALUATION_OPEN`，而不是要求教师再点击独立 `Open Evaluation`。

### 3.2 Public 展示采用 outcome 发布语义

- `Publish`
  - 必须已有 poster。
  - 设置 closure poster published。
  - Project Detail 可以看到 outcome。
  - Showcase 可以看到 outcome。
  - Outcome 锁定并进入评价阶段。

- `Keep Private`
  - 也必须已有 poster，因为 poster 是结题硬条件。
  - 不对 Project Detail / Showcase 公开展示 outcome。
  - Workspace 内仍可只读回看 outcome。
  - Outcome 锁定并进入评价阶段。

如果现有 Showcase 只过滤 `Project.status = COMPLETED`，实现时优先调整 Showcase 查询/DTO 让 published closure outcome 可展示，不要为此新增管理员 completed 流程。

### 3.3 隐藏入口优先于删除底层逻辑

以下功能本轮从主页面隐藏，不删除后端接口：

- `Final Work / Upload Work`
- `Artifacts / Final Work`
- `Closure Survey`
- 独立 `Open Evaluation`

隐藏后，底层接口可继续存在以兼容历史测试、旧数据或后续清理。

---

## 4. Task 0: 启动前核对

**Files:**

- Read: `AGENTS.md`
- Read: `ai_memory/README.md`
- Read: `ai_memory/long_term.md`
- Read: `ai_memory/short_term.md`
- Read: `ai_memory/development_workflow.md`
- Read: `ai_memory/database_structure_current.md`
- Read: `workflow/WorkspaceRedesign/workspace_page_design_discussion_record.md`
- Read: `workflow/WorkspaceRedesign/workspace_page_design_execution_plan.md`

- [ ] **Step 0.1: 检查工作树**

Run:

```powershell
git status --short
```

Expected:

- 记录已有 dirty files。
- 不回滚用户已有改动。
- 只编辑本任务列出的 active source files 和必要测试文件。

- [ ] **Step 0.2: 确认实现范围**

确认本轮不新增数据库表，不新增管理员 completed 入口，不把旧 Phase 文档中冲突内容带入实现。

Acceptance:

- `[AC-N-01]` 实现说明或最终汇报明确提到本轮不新增 `ProjectOutcome` / `PastShowcase`。
- `[AC-N-02]` 实现说明或最终汇报明确提到管理员 completed 触发机制不在本轮范围。

---

## 5. Task 1: 后端契约核对与最小行为调整

**Files:**

- Modify as needed: `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
- Modify as needed: `backend/src/main/java/com/cpt202/backend/dto/flow/WorkspaceEvaluationResponse.java`
- Modify as needed: `backend/src/main/java/com/cpt202/backend/dto/flow/WorkspaceClosureResponse.java`
- Modify as needed: `backend/src/test/java/com/cpt202/backend/integration/flow/WorkspaceOutcomeIntegrationTest.java`

### 5.1 Poster publication becomes closure decision

- [ ] **Step 1.1: 调整 `decideWorkspacePosterPublication` 语义**

Required behavior:

- `body.publish == true` 时必须已有 `ProjectClosure.posterUrl`。
- `body.publish == false` 时也必须已有 `ProjectClosure.posterUrl`。
- Summary 为空不阻止保存决定。
- 保存 `posterPublishDecision` 和 `posterPublished`。
- `Publish` 时继续把 poster URL 同步到 `Project.posterUrl`。
- `Keep Private` 时继续清空 `Project.posterUrl`。
- 两种决定都将 `closureStatus` 推进到 `EVALUATION_OPEN`。
- 如果 `evaluationOpenedAt` 为空，写入当前时间。
- 决定后 outcome 通过现有 `ensureClosureOpenForArtifactChanges` / `canUpload` 逻辑锁定。
- 不在这里设置 `ProjectClosureStatus.COMPLETED`。
- 不新增管理员状态机。

Acceptance:

- `[AC-O-01]` 没有 poster 时，`Publish` 返回业务失败。
- `[AC-O-02]` 没有 poster 时，`Keep Private` 返回业务失败。
- `[AC-O-03]` poster 存在、summary 为空时，`Publish` 可成功。
- `[AC-O-04]` poster 存在、summary 为空时，`Keep Private` 可成功。
- `[AC-O-05]` `Publish` 或 `Keep Private` 成功后，closure 为 `EVALUATION_OPEN`，Outcome 不可再编辑。
- `[AC-O-06]` `Publish` 后 Project Detail 和 Showcase 可展示 outcome。
- `[AC-O-07]` `Keep Private` 后 Project Detail 和 Showcase 不展示 outcome，但 Workspace 内仍可查看。

### 5.2 Remove final work from closure blocker

- [ ] **Step 1.2: 移除 final work 对评价开启的阻塞**

Required behavior:

- 因为 `Final Work / Upload Work` 在本轮被隐藏，评价解锁不能再依赖 final work artifact。
- `resolveEvaluationStageBlocker` 不应要求 `closure.getFinalWorkArtifact() != null`。
- Pending exit 仍然阻止教师做出结题决定或开启评价。
- Poster 缺失仍然阻止 `Publish` / `Keep Private`。

Acceptance:

- `[AC-O-08]` 没有 final work artifact 但已有 poster 时，教师可以做 `Publish` / `Keep Private`。
- `[AC-O-09]` 有 pending exit 时，教师不能完成结题决定。

### 5.3 Evaluation privacy by role

- [ ] **Step 1.3: 收敛教师侧学生匿名评价数据**

Required behavior:

- 学生评价老师是匿名反馈。
- 教师不能通过 `/api/flow/teacher/workspace` 或 `/api/flow/teacher/workspace/projects/{projectCode}` 得到以下真实信息：
  - 学生是否提交匿名评价。
  - 学生匿名评分。
  - 学生匿名文字评价。
  - 学生匿名 survey。
  - 学生匿名评价完成数量。
- 学生端可以知道自己是否已提交，用于显示 `Submitted`。
- 学生端提交后不回显匿名评价内容。
- 管理员可见匿名评价不属于本轮 Workspace 页面改造范围。

Implementation guidance:

- 推荐将当前 `toWorkspaceEvaluationResponse(member)` 拆成角色语义不同的两个 mapper：
  - student workspace mapper：保留 `studentEvaluated`，但不回传 `studentRating` / `studentReview` / `studentSurvey`；保留老师对学生的评价字段。
  - teacher workspace mapper：不回传真实学生匿名评价状态和内容；可保留老师自己对学生评价的状态。
- 如果为了兼容 record 字段暂时保留 JSON key，教师侧这些 student fields 必须对已提交和未提交学生都不可区分。

Acceptance:

- `[AC-E-01]` 学生提交匿名评价后，学生 Workspace 只显示 `Submitted`。
- `[AC-E-02]` 学生提交匿名评价后，学生 Workspace 不回显 rating、review、survey 内容。
- `[AC-E-03]` 教师 Workspace 首页不显示学生匿名评价完成数。
- `[AC-E-04]` 教师单项目页不显示学生匿名评价完成数。
- `[AC-E-05]` 教师单项目页不显示任何学生匿名评价内容。
- `[AC-E-06]` 教师无法从 teacher workspace JSON 中区分某个学生是否提交过匿名评价。

### 5.4 Rejected-exit evaluation exemption

- [ ] **Step 1.4: 处理被拒绝退出学生的免评规则**

Required behavior:

- 学生提交退出申请后被教师拒绝，仍留在项目中。
- 该学生不需要提交学生对教师的匿名评价。
- 教师不需要评价该学生。
- 如果现有 completed 自动判断仍存在，它不能等待该免评学生。
- 不新增数据库表。

Implementation guidance:

- 当前拒绝退出后，`ProjectMember.status` 回到 `ACTIVE`，`teacherFeedback` 保存最后一次拒绝反馈。
- 在不新增数据库字段的前提下，可使用“`status == ACTIVE` 且 `teacherFeedback` 非空”作为本轮 UI 和评价免除判断。
- 如果实现时发现 `teacherFeedback` 已被其他业务写入，应停止扩展免评规则并向用户确认是否允许新增显式字段；不要自行加表。

Acceptance:

- `[AC-E-07]` 被拒绝退出的学生在评价阶段看不到匿名评价提交入口，看到免评说明或只读状态。
- `[AC-E-08]` 教师在该学生卡片上看不到 `Evaluate` 操作，看到免评说明或只读状态。
- `[AC-E-09]` completed 自动判断如仍存在，不等待免评学生的双方评价。

---

## 6. Task 2: 学生 Workspace 页面结构调整

**Files:**

- Modify: `frontend/cpt202-frontend/src/views/StudentWorkspaceView.vue`
- Reuse/modify as needed: `frontend/cpt202-frontend/src/components/ProjectOutcomePanel.vue`

### 6.1 Page structure

- [ ] **Step 2.1: 改成纵向结题流程页**

Required layout:

1. Project header / current action state.
2. Project Outcome.
3. Evaluation section, only when evaluation is open and student is not exempt.
4. Exit request action, weak entry near the lower part of active page.
5. Latest rejected-exit feedback at the bottom, only when present.

Remove from main flow:

- Horizontal tool-card group.
- `Final Work` / `Upload Work` card.
- Work status item in top progress.
- Multi-step progress display that implies all tools have equal weight.

Acceptance:

- `[AC-S-01]` 学生页第一屏能看出当前项目和当前可做动作。
- `[AC-S-02]` 学生页不是横向工具卡集合。
- `[AC-S-03]` `Final Work` / `Upload Work` 不作为主入口出现。
- `[AC-S-04]` 页面主线突出 `Project Outcome`，不是文件上传中心。

### 6.2 Project Outcome block

- [ ] **Step 2.2: 调整 Project Outcome 视觉和文案**

Required behavior:

- 板块名称使用 `Project Outcome`。
- Poster 在上，summary 在下。
- Poster 空态说明它是 final poster。
- Summary 显示 300 字限制。
- 只要 closure 仍为 `OPEN` 且 `canUpload` 为 true，学生可以上传 poster 和保存 summary。
- closure 进入 `EVALUATION_OPEN` 或 `COMPLETED` 后，学生看到只读 outcome。

Acceptance:

- `[AC-S-05]` Poster 视觉优先级高于 summary。
- `[AC-S-06]` Summary 为空不会造成页面错误或阻断展示。
- `[AC-S-07]` closure 锁定后学生不能继续上传 poster 或保存 summary。

### 6.3 Pending exit lock

- [ ] **Step 2.3: Pending exit 时整页锁住**

Required behavior:

- 如果当前 active project 的 `memberStatus === 'PENDING_TERMINATION'`：
  - 显示单一 locked state。
  - 不展示 Project Outcome。
  - 不展示评价入口。
  - 不展示学生填写的退出原因。
  - 不展示老师反馈。
  - 不展示项目工具区内容。
  - 文案表达“等待老师审批，Workspace 暂不可进入”。

Acceptance:

- `[AC-X-01]` Pending exit 学生不能看到 Outcome。
- `[AC-X-02]` Pending exit 学生不能看到评价入口。
- `[AC-X-03]` Pending exit 学生不能看到自己提交的退出原因。
- `[AC-X-04]` Pending exit 学生页面只有清晰的锁定状态和等待审批语义。

### 6.4 Rejected exit feedback

- [ ] **Step 2.4: 拒绝退出后的反馈只放底部**

Required behavior:

- 如果 `teacherFeedback` 存在且 member 不在 pending：
  - Workspace 正常解锁。
  - 页面底部显示最后一次老师反馈。
  - 不显示历史反馈列表。
  - 允许再次 request exit 的入口仍按现有后端规则控制。
  - 评价阶段显示免评状态，不显示匿名评价表单入口。

Acceptance:

- `[AC-X-05]` 老师拒绝后学生可以回到正常 Workspace。
- `[AC-X-06]` 页面只显示最后一次拒绝反馈。
- `[AC-X-07]` 拒绝反馈不混入正式 Evaluation 板块。

### 6.5 Student evaluation section

- [ ] **Step 2.5: 调整学生评价入口**

Required behavior:

- 评价入口只在 closure 为 `EVALUATION_OPEN` 且学生不免评时展示。
- 未提交时显示提交入口。
- 提交后只显示 `Submitted`。
- 不回填已提交内容到表单。
- 不允许修改已提交内容。
- 如果老师已经评价该学生，学生可以看到老师评价内容。

Acceptance:

- `[AC-E-10]` 评价未开启时学生看不到可提交评价入口。
- `[AC-E-11]` 评价开启后学生能提交匿名评价。
- `[AC-E-12]` 提交后只显示 `Submitted`，不回显内容。
- `[AC-E-13]` 学生能看到老师给自己的评价。

---

## 7. Task 3: 教师 Workspace 首页调整

**Files:**

- Modify: `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue`

### 7.1 Keep project cards

- [ ] **Step 3.1: 保留项目卡片首页，精简信息**

Required card content:

- Project title.
- Member count.
- Closure status.
- Pending exit count.
- Details entry.

Remove or weaken:

- 大面积 metrics 区。
- 学生匿名评价相关统计。
- 过多 artifacts / evaluation / completion 细节。
- 底部跨项目 pending exit 大面板如导致首页重复，可弱化为卡片上的 pending count。

Acceptance:

- `[AC-T-01]` 教师首页仍是项目卡片，不是表格列表。
- `[AC-T-02]` 每张卡片能看出成员数、结题状态、pending exit 数。
- `[AC-T-03]` 教师首页不显示学生匿名评价提交状态或数量。
- `[AC-T-04]` 点击详情进入 `/teacher/workspace/projects/:projectCode`。

---

## 8. Task 4: 教师单项目详情页调整

**Files:**

- Modify: `frontend/cpt202-frontend/src/views/TeacherWorkspaceProjectView.vue`
- Reuse/modify as needed: `frontend/cpt202-frontend/src/components/ProjectOutcomePanel.vue`

### 8.1 Keep two sections

- [ ] **Step 4.1: 保留 `Team Members` / `Project Closure`**

Required behavior:

- `Team Members` 放成员状态、pending exit 审批、老师评价学生。
- `Project Closure` 放 Project Outcome、poster/summary、`Publish` / `Keep Private`。
- 不新增第三个主 tab。

Acceptance:

- `[AC-T-05]` 教师详情页清楚分成 `Team Members` 和 `Project Closure`。
- `[AC-T-06]` 人的事情在 `Team Members`，结题成果在 `Project Closure`。

### 8.2 Pending exit decision

- [ ] **Step 4.2: 保持审批入口，强化拒绝反馈必填**

Required behavior:

- Pending exit 学生在 `Team Members` 中显示。
- Approve 不要求反馈。
- Reject 必须填写反馈。
- Reject 成功后该学生回到 active 状态，反馈给学生端底部展示。

Acceptance:

- `[AC-X-08]` 教师能在项目详情页处理 pending exit。
- `[AC-X-09]` 拒绝 exit 时反馈为空不能提交。
- `[AC-X-10]` 同意 exit 后学生不再出现在该 active project workspace。

### 8.3 Hide file/survey/evaluation utility panels

- [ ] **Step 4.3: 隐藏杂项主入口**

Remove from visible main page:

- `Artifacts`
- `Final Work`
- artifact upload/select final work UI
- `Closure Survey`
- `Open Evaluation Stage`
- `Open Evaluation` button

Keep:

- Underlying methods/endpoints may remain unused.
- Existing compatibility API not deleted in this task.

Acceptance:

- `[AC-T-07]` 教师详情页不再显示 Artifacts / Final Work 主面板。
- `[AC-T-08]` 教师详情页不再显示 Closure Survey 主面板。
- `[AC-T-09]` 教师详情页不再显示独立 Open Evaluation 按钮。

### 8.4 Project Closure decision UI

- [ ] **Step 4.4: 改造 Publish / Keep Private 决策**

Required behavior:

- Button text 保持 `Publish` 和 `Keep Private`。
- 两个按钮只在 closure 为 `OPEN` 时可操作。
- 没有 poster 时两个按钮禁用或点击后明确阻止。
- Summary 为空时点击按钮弹确认提醒，但不阻止。
- 确认弹窗必须说明：
  - 该决定会结束项目结题准备。
  - Outcome 会锁定。
  - Evaluation 会解锁。
  - 页面不会自动跳转。
- 成功后刷新详情页数据。

Acceptance:

- `[AC-O-10]` 没有 poster 时教师不能完成 `Publish` / `Keep Private`。
- `[AC-O-11]` Summary 为空时教师会看到提醒，但确认后可以继续。
- `[AC-O-12]` 确认弹窗明确说明 outcome lock、project end、evaluation unlock。
- `[AC-O-13]` 决定成功后按钮不可重复操作，Outcome 只读。

### 8.5 Teacher evaluation of students

- [ ] **Step 4.5: 调整老师评价学生入口**

Required behavior:

- 只有 closure 为 `EVALUATION_OPEN` 时显示老师评价学生入口。
- 已提交老师评价后按钮锁定。
- 对被拒绝退出的免评学生，不显示 Evaluate 按钮。
- 不展示学生匿名评价状态。

Acceptance:

- `[AC-E-14]` 教师只能在评价阶段评价学生。
- `[AC-E-15]` 教师评价提交后锁定。
- `[AC-E-16]` 教师看不到学生匿名评价状态、数量或内容。
- `[AC-E-17]` 被拒绝退出学生在教师端显示免评状态。

---

## 9. Task 5: Project Detail 与 Showcase 核对

**Files:**

- Modify as needed: `frontend/cpt202-frontend/src/views/StudentProjectDetailView.vue`
- Modify as needed: `frontend/cpt202-frontend/src/views/SharedShowcaseView.vue`
- Modify as needed: `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
- Modify as needed: project detail / showcase DTOs under `backend/src/main/java/com/cpt202/backend/dto/flow/`

- [ ] **Step 5.1: 核对 published outcome**

Required behavior:

- Teacher `Publish` 后，Project Detail 显示 published poster 和 summary。
- Teacher `Publish` 后，Showcase 显示该 outcome。
- Summary 为空时 public 页面仍不崩溃，可只展示 poster 或空 summary copy。

Acceptance:

- `[AC-P-01]` Published outcome 出现在 Project Detail。
- `[AC-P-02]` Published outcome 出现在 Showcase。
- `[AC-P-03]` Summary 为空不会破坏 Project Detail 或 Showcase。

- [ ] **Step 5.2: 核对 private outcome**

Required behavior:

- Teacher `Keep Private` 后，Project Detail 不展示该 outcome。
- Teacher `Keep Private` 后，Showcase 不展示该 outcome。
- Workspace 内仍可回看 outcome。

Acceptance:

- `[AC-P-04]` Private outcome 不出现在 Project Detail。
- `[AC-P-05]` Private outcome 不出现在 Showcase。
- `[AC-P-06]` Private outcome 在 Workspace 内可只读回看。

---

## 10. Task 6: 视觉与交互验收

**Files:**

- Modify as needed: active Vue files listed above.

- [ ] **Step 6.1: Responsive check**

Viewports:

- Desktop: 1440 x 900
- Tablet-ish: 1024 x 768
- Mobile: 390 x 844

Acceptance:

- `[AC-UI-01]` 学生 Workspace 文本不溢出按钮、卡片或状态区域。
- `[AC-UI-02]` 教师项目卡片在桌面和窄屏都不因状态文字挤压变形。
- `[AC-UI-03]` Project Outcome poster/summary 在小屏上下排列清晰。
- `[AC-UI-04]` 没有卡片套卡片造成的厚重后台面板感。
- `[AC-UI-05]` 页面不使用大面积单一色系装饰压过内容。

---

## 11. Backend Test Markers

### 11.1 Required integration tests

Add or extend tests in:

- `backend/src/test/java/com/cpt202/backend/integration/flow/WorkspaceOutcomeIntegrationTest.java`

Test markers:

- `[TEST-BE-01]` `Publish` requires poster and allows empty summary.
- `[TEST-BE-02]` `Keep Private` requires poster and allows empty summary.
- `[TEST-BE-03]` `Publish` moves closure to `EVALUATION_OPEN`, locks outcome editing, and exposes outcome to Project Detail.
- `[TEST-BE-04]` `Keep Private` moves closure to `EVALUATION_OPEN`, locks outcome editing, and does not expose outcome publicly.
- `[TEST-BE-05]` Final work artifact is not required for `Publish` / `Keep Private`.
- `[TEST-BE-06]` Teacher workspace JSON does not expose real student anonymous evaluation content or submission status.
- `[TEST-BE-07]` Student workspace after submitting anonymous evaluation only exposes submitted state, not submitted content.
- `[TEST-BE-08]` Rejected-exit student is exempt from both student and teacher evaluation.

Run:

```powershell
cd backend
.\mvnw.cmd -Dtest=WorkspaceOutcomeIntegrationTest test
```

Expected:

- Build succeeds.
- `WorkspaceOutcomeIntegrationTest` passes.

If Maven wrapper fails in PowerShell, use the project memory fallback in `ai_memory/long_term.md`.

### 11.2 Backend compile

Run:

```powershell
cd backend
.\mvnw.cmd -DskipTests compile
```

Expected:

- Compilation succeeds.

---

## 12. Frontend Test Markers

### 12.1 Build

Run:

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

Expected:

- Vite build succeeds.
- Existing chunk-size warning is acceptable if unchanged.
- No new TypeScript/template/build errors.

Marker:

- `[TEST-FE-01]` Frontend production build passes.

### 12.2 Browser smoke

Start backend and frontend according to the repo workflow, then test through the in-app browser or local browser.

Minimum routes:

- `/student/workspace`
- `/teacher/workspace`
- `/teacher/workspace/projects/:projectCode`
- `/student/projects/:projectCode`
- `/student/showcase`
- `/teacher/showcase`

Smoke markers:

- `[TEST-SMOKE-01]` Student normal active project shows vertical closure flow and Project Outcome.
- `[TEST-SMOKE-02]` Student pending exit state locks the whole Workspace.
- `[TEST-SMOKE-03]` Student rejected exit state unlocks Workspace and shows latest teacher feedback at bottom.
- `[TEST-SMOKE-04]` Teacher homepage shows project cards with minimal card information.
- `[TEST-SMOKE-05]` Teacher detail page has `Team Members` / `Project Closure` only as primary sections.
- `[TEST-SMOKE-06]` Teacher can reject exit only with feedback.
- `[TEST-SMOKE-07]` Teacher can publish/private only after poster exists.
- `[TEST-SMOKE-08]` `Publish` makes outcome visible in public surfaces.
- `[TEST-SMOKE-09]` `Keep Private` keeps outcome out of public surfaces.
- `[TEST-SMOKE-10]` Teacher never sees student anonymous evaluation status or content.

---

## 13. Final Verification Checklist

- [ ] `[AC-N-01]` No new outcome/showcase tables.
- [ ] `[AC-N-02]` No admin completed trigger.
- [ ] `[AC-S-01]` to `[AC-S-07]` Student Workspace structure accepted.
- [ ] `[AC-T-01]` to `[AC-T-09]` Teacher Workspace structure accepted.
- [ ] `[AC-O-01]` to `[AC-O-13]` Outcome decision semantics accepted.
- [ ] `[AC-E-01]` to `[AC-E-17]` Evaluation privacy and exemption accepted.
- [ ] `[AC-X-01]` to `[AC-X-10]` Exit request behavior accepted.
- [ ] `[AC-P-01]` to `[AC-P-06]` Public/private display behavior accepted.
- [ ] `[AC-UI-01]` to `[AC-UI-05]` Responsive UI accepted.
- [ ] `[TEST-BE-01]` to `[TEST-BE-08]` Backend tests pass or are explicitly reported if blocked by existing test infrastructure.
- [ ] `[TEST-FE-01]` Frontend build passes.
- [ ] `[TEST-SMOKE-01]` to `[TEST-SMOKE-10]` Browser smoke completed or explicitly reported if authentication/demo data blocks it.

---

## 14. Reporting Requirements For The Implementation Window

Final implementation report should include:

- Files changed.
- Which acceptance markers passed.
- Which test markers were run.
- Any marker not run and the concrete reason.
- Any backend contract behavior changed.
- Confirmation that no `ProjectOutcome` / `PastShowcase` table was added.
- Confirmation that no admin completed trigger was added.
- Remaining risk, especially around authenticated browser smoke or local H2 runtime data changes.

After meaningful implementation work, update:

- `ai_memory/short_term.md`

Only update `ai_memory/long_term.md` or `ai_memory/database_structure_current.md` if stable project structure, database behavior, or development contract actually changes.
