# 开发AI任务单

## 0. 任务信息

- 任务名：征集志愿完整流程补齐
- 所属模块：Application / Selection Flow / Second Round
- 所属流程：普通志愿 -> 已录取退出 -> 管理员开放征集 -> 征集志愿提交与录取
- 类型：逻辑补全 / 流程修正 / 小需求变更
- 优先级：P1
- 相关角色：学生、老师、管理员、委托审核人
- 测试账号 / 样例身份：TODO_CONFIRM，使用现有 seed/demo 账号或本地测试账号
- 相关页面 / 路由：
  - `/student/hall`
  - `/student/tracker`
  - `/student/offer`
  - `/student/workspace`
  - `/teacher/applications`
  - `/teacher/workspace`
  - `/admin/second-round`
- 相关接口：
  - `POST /api/flow/student/applications`
  - `POST /api/flow/student/applications/{applicationId}/withdraw`
  - `POST /api/flow/student/applications/{applicationId}/offer-response`
  - `GET /api/flow/teacher/dashboard`
  - `POST /api/flow/teacher/projects/{projectCode}/second-round-request`
  - `POST /api/flow/teacher/offers`
  - `POST /api/admin/second-round/initialize`
  - TODO_NEW_API：`GET /api/flow/student/workspace`
  - TODO_NEW_API：`GET /api/flow/teacher/workspace`
  - TODO_NEW_API：`POST /api/flow/student/members/{memberId}/termination-request`
  - TODO_NEW_API：`POST /api/flow/teacher/members/{memberId}/termination-decision`

## 1. 一句话任务目标

- 补齐征集志愿完整流程：已录取学生可在征集开放前申请退出并由老师审批，管理员开放征集时关闭普通未完成申请，学生端/老师端/管理员端显示和操作都与该状态流一致。

## 2. 当前问题

- 触发场景：普通志愿基本结束后，部分项目未招满，需要开放征集志愿。
- 触发角色 / 账号：学生、老师、管理员。
- 当前操作步骤：
  1. 老师对未满项目申请参加征集。
  2. 管理员开放 second round。
  3. 学生项目大厅进入 second round mode。
- 当前实际表现：
  - 后端已有老师申请项目参加征集、管理员开启 second round、学生提交 second round application 的部分能力。
  - 管理员开放征集时不会统一关闭普通未完成申请。
  - Workspace 页面已有退出项目交互外壳，但目前是前端 Mock Data / TODO api，不能真实申请或审批退出。
  - 后端已有 `ProjectMember.status`、`terminationReason`、`teacherFeedback` 和 `ProjectMemberStatus.PENDING_TERMINATION`，但没有真实 termination/exit API。
  - 已录取学生无法通过真实后端流程申请退出项目后参加征集。
  - `WITHDRAWN` 只有一个状态码，前端暂时无法区分“学生主动撤回 / 系统关闭普通申请 / 已录取后退出项目”。
- 明确不符合预期的点：
  - 用户确认：管理员开放征集后，普通未完成申请应全部撤回或关闭，老师端不再查看这些普通申请。
  - 用户确认：已录取学生只有在征集开放前申请退出并被老师批准，才能参加征集。
  - 用户确认：退出成功后不保留项目成员历史，直接同步减少当前成员数。
- 当前影响：
  - 征集阶段学生池不稳定或不完整。
  - 教师端可能继续看到普通阶段遗留申请。
  - 已录取学生无法通过合规流程退出后参加征集。
- 已知相关文件：
  - `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
  - `backend/src/main/java/com/cpt202/backend/service/AdminPolicyService.java`
  - `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`
  - `backend/src/main/java/com/cpt202/backend/controller/AdminController.java`
  - `backend/src/main/java/com/cpt202/backend/entity/Application.java`
  - `backend/src/main/java/com/cpt202/backend/entity/ProjectMember.java`
  - `backend/src/main/java/com/cpt202/backend/enums/ApplicationStatus.java`
  - `backend/src/main/java/com/cpt202/backend/enums/ProjectMemberStatus.java`
  - `frontend/cpt202-frontend/src/views/StudentHallView.vue`
  - `frontend/cpt202-frontend/src/views/StudentTrackerView.vue`
  - `frontend/cpt202-frontend/src/views/StudentOfferView.vue`
  - `frontend/cpt202-frontend/src/views/StudentWorkspaceView.vue`
  - `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`
  - `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue`
  - `frontend/cpt202-frontend/src/views/AdminSecondRoundView.vue`
  - `frontend/cpt202-frontend/src/composables/studentFlowShared.js`

## 3. 最终要实现的结果

- 用户侧结果：
  - 普通阶段仍可正常提交最多 5 个普通志愿。
  - 已 accepted 学生在征集开放前可以申请退出。
  - 退出申请 pending 时不能参加征集。
  - 退出被老师批准后，学生不再属于原项目，并可在征集开放后参加征集。
  - 征集开放后项目大厅只展示征集项目，学生只能提交 1 个征集志愿。
- 教师侧结果：
  - 老师端 Applications 页面保留当前新布局。
  - 未满项目可申请参加征集，等待管理员开放。
  - 老师在 Workspace 中能看到并审批自己项目中已录取学生的退出申请。
  - 管理员开放征集后，普通未完成申请不再作为待处理申请展示。
- 管理员侧结果：
  - 管理员 Second Round 页面能看到征集开放会关闭普通未完成申请的提示。
  - 管理员开放征集时，系统自动关闭普通未完成申请。
  - 未审批退出请求不再让学生进入征集池。
- 系统侧结果：
  - application 状态码不新增；撤回/关闭/退出后统一使用 `WITHDRAWN`。
  - 前端展示层区分 `WITHDRAWN` 原因。
  - special request 保持独立流程。
- 改完后什么情况算完成：
  - Phase 2 勾选项全部获批。
  - 后端接口、数据库状态、前端显示三端一致。
  - PowerShell 冒烟测试给出 PASS 日志。
  - 前端 build 通过。

## 4. 确认过的业务规则

- 规则 1：special request 保留，但它不是征集志愿。
- 规则 2：征集志愿当前固定只能提交 1 个。
- 规则 3：征集申请跳过面试，老师或委托审核人通过后直接 `ACCEPTED`。
- 规则 4：已录取学生退出申请必须“申请和审批都在征集开放前完成”。
- 规则 5：退出成功后，不保留项目成员历史，直接同步减少当前成员数。
- 规则 6：管理员开放征集志愿时，普通未完成申请全部撤回或关闭，老师端不再查看这些普通申请。
- 规则 7：管理员开放征集志愿后，项目大厅只展示征集志愿项目卡片。
- 规则 8：不新增 application 状态码；撤回、关闭、录取后退出都使用已有 `WITHDRAWN`。
- 规则 9：前端展示需要区分不同 `WITHDRAWN` 类型。

## 5. 倾向实现方式

- 可能的后端处理方式：
  - 复用 `ProjectMember.status = PENDING_TERMINATION` 表示 accepted 学生的退出申请 pending。
  - 复用 `ProjectMember.terminationReason` 存学生退出原因。
  - 老师批准后把原 accepted `Application.status` 改为 `WITHDRAWN`，设置 `withdrawnAt`，删除 `ProjectMember`，同步项目成员数。
  - 管理员开放征集时，把普通 `PENDING` 和 `PROVISIONAL_ACCEPTED` 申请改为 `WITHDRAWN`。
  - 使用 `Application.note` 或 DTO 计算字段表达 `withdrawnDisplayType`。
- 可能的前端处理方式：
  - `studentFlowShared.js` 增加展示类型文本 helper。
  - `StudentWorkspaceView.vue` 接入真实 workspace 数据与退出申请 API，替换本地 `Mock Data`。
  - `TeacherWorkspaceView.vue` 接入真实 workspace 数据与退出审批 API，替换本地 `Mock Data`。
  - `StudentOfferView.vue` 保留 offer/申请状态展示，可显示“退出项目请到 Workspace 处理”或读取 DTO 展示退出结果；不作为退出主入口。
  - `TeacherApplicationsView.vue` 保留 application/征集项目申请处理，不作为退出审批主入口。
  - `AdminSecondRoundView.vue` 增加开放影响提示。
- 可能涉及的状态变化：
  - `ProjectMember.ACTIVE -> PENDING_TERMINATION -> delete member`
  - `Application.ACCEPTED -> WITHDRAWN`（老师批准退出）
  - `Application.PENDING/PROVISIONAL_ACCEPTED -> WITHDRAWN`（管理员开放征集）
- 如果和现有代码冲突，优先保证第 4 节的业务规则。

## 6. 流程 / 状态要求

- 状态字段：
  - `Application.status`
  - `Application.secondRoundApplication`
  - `Application.withdrawnAt`
  - `Application.note` 或 DTO `withdrawnDisplayType`
  - `ProjectMember.status`
  - `SystemPolicySettings.secondRoundEnabled`
- 允许状态值：
  - `ApplicationStatus`: `PENDING`, `PROVISIONAL_ACCEPTED`, `ACCEPTED`, `REJECTED`, `WITHDRAWN`
  - `ProjectMemberStatus`: `ACTIVE`, `PENDING_TERMINATION`, `TERMINATED`
- 初始状态：
  - 普通/征集申请创建时 `Application.status = PENDING`
  - accepted 成员创建时 `ProjectMember.status = ACTIVE`

### 6.1 允许流转

- 普通申请：`PENDING -> PROVISIONAL_ACCEPTED -> ACCEPTED`
- 普通申请：`PENDING -> REJECTED`
- 普通申请：`PENDING -> WITHDRAWN`（学生主动撤回）
- 普通 offer：`PROVISIONAL_ACCEPTED -> REJECTED`（学生拒绝或超时）
- 征集申请：`PENDING -> ACCEPTED`
- 征集申请：`PENDING -> REJECTED`
- 已录取退出：`ProjectMember.ACTIVE -> PENDING_TERMINATION`
- 已录取退出批准：`Application.ACCEPTED -> WITHDRAWN`，并删除 member
- 管理员开放征集：普通 `PENDING/PROVISIONAL_ACCEPTED -> WITHDRAWN`

### 6.2 禁止流转

- 征集开放后禁止新发起 accepted 学生退出申请。
- 征集开放后禁止老师批准 pending 退出申请使学生加入本次征集。
- 管理员开放征集时禁止自动把仍 accepted 的学生改为 `WITHDRAWN`。
- 不允许新增 `ApplicationStatus.EXITED` 或 `WITHDRAWN_AFTER_ACCEPTANCE`。
- special request 不允许自动变为征集申请。

### 6.3 前端显示限制

- `WITHDRAWN + STUDENT_WITHDRAWN`：显示“已撤回申请”。
- `WITHDRAWN + WITHDRAWN_BY_SECOND_ROUND_OPEN`：显示“征集志愿开放，普通申请已关闭”。
- `WITHDRAWN + WITHDRAWN_AFTER_APPROVED_EXIT`：显示“已退出项目”。
- accepted 且 `secondRoundEnabled=false`：学生可看到“申请退出项目”入口。
- accepted 且 `secondRoundEnabled=true`：学生不能申请退出参加征集。
- `ProjectMember.status=PENDING_TERMINATION`：学生看到“退出申请待老师审批”；老师看到审批入口。
- 征集模式：学生大厅文案、按钮和用量提示应显示为征集志愿。

## 7. 范围和边界

### 7.1 这次应该改

- 前端页面 / 组件：
  - `StudentHallView.vue`
  - `StudentTrackerView.vue`
  - `StudentOfferView.vue`
  - `StudentWorkspaceView.vue`
  - `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`
  - `TeacherWorkspaceView.vue`
  - `AdminSecondRoundView.vue`
  - `studentFlowShared.js`
- 后端接口 / service：
  - `SelectionFlowController.java`
  - `SelectionFlowService.java`
  - `AdminController.java`
  - `AdminPolicyService.java`
  - 相关 DTO：`StudentDashboardResponse`, `TeacherDashboardResponse`, `StudentApplicationsResponse`, admin response DTO if needed
- 数据表 / 字段 / 状态：
  - 不新增 `ApplicationStatus`
  - 推荐不新增表
  - 可复用 `ProjectMemberStatus.PENDING_TERMINATION`
  - 可使用现有 `Application.note`

### 7.2 这次尽量不要改

- 无关页面：profile、settings、showcase。Workspace 只允许改本次退出项目真实接口接入，不做额外视觉重构。
- 无关接口：认证、上传、QA moderation、recommendation policy。
- 无关重构：不要重构整个 dashboard DTO 或路由结构。

### 7.3 本次不做

- 不做内容 1：不删除旧/参考文件 `frontend/cpt202-frontend/src/views/TeacherApplicationsView.vue`。
- 不做内容 2：不改变普通 offer 48 小时确认规则。
- 不做内容 3：不把 special request 并入征集志愿。
- 不做内容 4：不新增 application 状态码。

### 7.4 超出范围处理

- 如果修复过程中发现必须改动 7.1 之外的内容，是否允许继续扩 scope：不允许。
- 如果不允许扩 scope，开发 AI 必须停止实现并输出：`TODO_SCOPE`。
- 是否允许为了“代码更优雅”顺手做额外重构：不允许。

### 7.5 契约变更许可

- 是否允许新增状态枚举：不允许。
- 是否允许新增数据库字段 / migration：TODO_CONFIRM。
- 是否允许修改 API 请求或返回结构：TODO_CONFIRM，需要先勾选 `phase2_tasks.md` Q2/Q3。
- 是否允许修改已有页面文案：TODO_CONFIRM，需要先勾选 `phase2_tasks.md` Q6。

## 8. 给开发 AI 的明确任务

1. 先阅读 `workflow/SecondRoundCollectionFlow/phase1_analysis.md` 和 `phase2_tasks.md`。
2. 确认 `phase2_tasks.md` Q1-Q7 已被人工勾选 `[x]`，否则停止。
3. 检查现有后端实体、枚举、DTO、service 方法，确认不新增 application status。
4. 实现学生 Workspace 数据接口和 accepted 后退出申请接口。
5. 实现教师 Workspace 数据接口和退出申请审批接口。
6. 修改管理员开放征集逻辑，关闭普通未完成申请并处理未审批退出请求。
7. 给学生/老师相关 ApplicationCard DTO 和 Workspace DTO 增加展示字段。
8. 修改学生端大厅、tracker、offer 页面显示；在 StudentWorkspaceView 接入退出申请入口。
9. 修改教师端 Workspace 页面，补充退出审批真实接口；TeacherApplicationsView 只保持 Supplementary Recruitment 真实后端状态和 application 展示一致。
10. 修改管理员 Second Round 页提示和必要数据展示。
11. 编写 PowerShell 冒烟测试并运行。
12. 运行前端 build。

## 9. 验收标准

- [ ] 当前问题不再出现。
- [ ] 改动后的流程符合第 4 节业务规则。
- [ ] 前端显示与状态流转一致。
- [ ] 后端处理结果与页面结果一致。
- [ ] 不会破坏已有主流程。
- [ ] 本次不做的内容没有被顺手实现。

## 9.1 必须回归的旧行为

- [ ] 普通学生仍可提交最多 5 个普通申请。
- [ ] 普通面试邀请、学生确认面试、老师发 offer、学生接受 offer 仍可正常工作。
- [ ] 征集申请仍跳过面试，通过后直接 `ACCEPTED`。
- [ ] special request 管理员批准后仍创建普通 `PENDING` application。
- [ ] 老师申请项目参加征集仍使用原 endpoint。

## 10. 测试场景

- 场景 1：普通申请完整主流程，确认未破坏。
- 场景 2：学生 accepted 后，征集未开放，申请退出；老师批准；成员数减少；application 变 `WITHDRAWN`。
- 场景 3：学生 accepted 后申请退出，但管理员先开放征集；退出请求失效，学生保持 accepted。
- 场景 4：管理员开放征集，普通 `PENDING/PROVISIONAL_ACCEPTED` 申请统一变 `WITHDRAWN`，老师端不再显示。
- 场景 5：征集开放后，符合条件学生只看到征集项目并只能提交 1 个征集志愿。
- 场景 6：三种 `WITHDRAWN` 在前端显示不同文案。

### 10.1 Phase 4 smoke 测试执行步骤

正式 smoke 脚本：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File workflow/SecondRoundCollectionFlow/phase4_smoke_test.ps1
```

默认行为：

- 使用 `backend/target/phase4-smoke-db-*` 临时 H2 数据库，不触碰 `backend/data/appdb.mv.db`。
- 先运行后端 compile，再运行前端 build。
- 自动启动 Spring Boot 后端到 `http://127.0.0.1:18082`。
- 用 admin login 轮询等待服务和 seed data 就绪。
- 跑征集志愿核心 API 冒烟：全局开放前老师不能开项目、管理员可先全局开放、学生大厅隐藏未开启项目、老师开启未满项目、学生大厅只展示征集项目、征集申请只能提交 1 个。
- 无论成功或失败，脚本都会停止本次启动的后端进程，并删除临时 smoke 数据库。
- PASS / FAIL 日志写入 `workflow/SecondRoundCollectionFlow/phase4_smoke_latest.log`。

可选参数：

```powershell
# 只跑 API smoke，不重复 compile / frontend build
powershell -NoProfile -ExecutionPolicy Bypass -File workflow/SecondRoundCollectionFlow/phase4_smoke_test.ps1 -SkipCompile -SkipFrontendBuild

# 保留临时数据库用于失败后排查
powershell -NoProfile -ExecutionPolicy Bypass -File workflow/SecondRoundCollectionFlow/phase4_smoke_test.ps1 -KeepDatabase

# 避免端口冲突
powershell -NoProfile -ExecutionPolicy Bypass -File workflow/SecondRoundCollectionFlow/phase4_smoke_test.ps1 -Port 18083
```

注意：如果本机 Maven wrapper 不能运行，可以用 `-MavenCommand` 指定已缓存 Maven，例如：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File workflow/SecondRoundCollectionFlow/phase4_smoke_test.ps1 -MavenCommand "C:\Users\Administrator\.m2\wrapper\dists\apache-maven-3.9.12\...\bin\mvn.cmd"
```

## 11. 不确定项

- TODO_CONFIRM 1：是否批准复用 `project_member.status = PENDING_TERMINATION`，不新建退出申请表。
- TODO_CONFIRM 2：是否批准把退出机制放在 Workspace，并新增 Workspace/member 语义 API。
- TODO_CONFIRM 3：是否批准 DTO 增加 `withdrawnDisplayType` 和 `exitRequestStatus`。
- TODO_CONFIRM 4：是否批准将“补录”文案统一为“征集志愿”。

## 12. 开发 AI 交付格式

- 实际修改文件：
- 实际读取但未修改的关键文件：
- 已运行测试：
- 未运行测试及原因：
- 残余风险：
- 未解决的 `TODO_CONFIRM`：
- 未解决的 `TODO_SCOPE`：
