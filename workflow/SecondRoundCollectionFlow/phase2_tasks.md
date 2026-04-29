# Phase 2 任务表 - 征集志愿 / Second Round Collection Flow

> 状态：**等待你的批准**
> 相关视图：
> - `frontend/cpt202-frontend/src/views/StudentHallView.vue`
> - `frontend/cpt202-frontend/src/views/StudentTrackerView.vue`
> - `frontend/cpt202-frontend/src/views/StudentOfferView.vue`
> - `frontend/cpt202-frontend/src/views/StudentWorkspaceView.vue`
> - `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`
> - `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue`
> - `frontend/cpt202-frontend/src/views/AdminSecondRoundView.vue`

---

## 1. 你需要确认的决策 (Blueprint Decisions)

### ❓ Q1：已录取学生退出申请如何存储？

背景：学生 accepted 后，申请退出不是立即退出，必须等老师审批。审批通过前，学生仍属于原项目。

- [x] ✅ 方案 A（推荐）：不新建表，复用 `project_member.status = PENDING_TERMINATION` 表示“退出申请待审批”
- [ ] ❌ 方案 B：新建退出申请表：___________

### ❓ Q2：退出机制放在哪个页面？是否已有真实 API？

核查结果（2026-04-29）：

1. `/student/workspace` 当前路由使用 `frontend/cpt202-frontend/src/views/StudentWorkspaceView.vue`。
2. `/teacher/workspace` 当前路由使用 `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue`。
3. 这两个 Workspace 页面已经有 `Request Termination` / `Review Request` 交互外壳，但数据来自本地 `Mock Data`，提交、批准、拒绝都只是修改前端数组或打印日志。
4. 页面注释里提到的 `/api/student/projects/{projectId}/termination`、`/api/teacher/projects/members/{memberId}/approve-termination` 等接口目前不存在。
5. 后端已经有可复用的数据基础：`ProjectMember.status`、`terminationReason`、`teacherFeedback`，以及 `ProjectMemberStatus.ACTIVE / PENDING_TERMINATION / TERMINATED`。
6. 后端目前缺少真实 Workspace/termination controller/service API。

因此，本需求应改为：**退出项目机制归属 Workspace 页面；后端新增真实 member/workspace 语义 API；TeacherApplicationsView 不负责退出审批主入口。**

建议 API：

```text
GET /api/flow/student/workspace
  学生端 Workspace 获取已录取项目、成员状态、退出申请状态、征集开放状态

GET /api/flow/teacher/workspace
  教师端 Workspace 获取项目成员列表、待审批退出申请、成员状态

POST /api/flow/student/members/{memberId}/termination-request
  学生已 accepted 后，在征集开放前提交退出申请，写入 project_member.status = PENDING_TERMINATION

POST /api/flow/teacher/members/{memberId}/termination-decision
  老师在征集开放前批准或拒绝退出申请
```

- [ X] ✅ 批准上述 Workspace/member API 路径
- [ ] ❌ 修改意见：___________

### ❓ Q3：后端 DTO 契约确认

数据库 `application.status` 不新增状态码，仍只使用已有值：

```text
PENDING
PROVISIONAL_ACCEPTED
ACCEPTED
REJECTED
WITHDRAWN
```

为支持前端拆分显示，建议在 ApplicationCard DTO 增加不入库展示字段：

```json
{
  "applicationId": 1,
  "status": "WITHDRAWN",
  "phase": "WITHDRAWN",
  "withdrawnDisplayType": "WITHDRAWN_BY_SECOND_ROUND_OPEN",
  "exitRequestStatus": "NONE"
}
```

建议展示类型：

```text
STUDENT_WITHDRAWN
WITHDRAWN_BY_SECOND_ROUND_OPEN
WITHDRAWN_AFTER_APPROVED_EXIT
```

建议退出申请展示状态：

```text
NONE
PENDING
```

- [x] ✅ 批准新增 DTO 展示字段，不新增数据库 enum
- [ ] ❌ 修改意见：___________

### ❓ Q4：管理员开放征集时，未审批退出请求如何处理？

一句话流程：管理员开放征集时，只有已经审批通过退出的学生能参加征集；未审批通过的退出请求自动失效，学生继续留在原项目。

展开说明：

1. 学生已经 accepted，且在开放前提交了退出申请。
2. 如果老师在开放前批准，系统把原 application 改为 `WITHDRAWN`，移除 project_member，同步减少项目成员数。
3. 如果老师在开放前没有批准，管理员开放征集后，该退出申请不再继续生效。
4. 未审批学生仍然保持 `ACCEPTED` 和 project_member，不进入征集志愿学生池。

- [x] ✅ 批准“未审批退出请求自动失效，学生保持 accepted”
- [ ] ❌ 修改意见：___________

### ❓ Q5：管理员开放征集时，普通未完成申请如何处理？

一句话流程：管理员开放征集志愿是阶段切换动作，系统必须把未最终录取的普通申请统一关闭为 `WITHDRAWN`。

展开说明：

1. 管理员点击开放征集。
2. 系统设置 `secondRoundEnabled = true` 和 `secondRoundInitializedAt = now`。
3. 系统扫描普通申请中仍未最终进入项目的记录。
4. 普通 `PENDING` 和普通 `PROVISIONAL_ACCEPTED` 统一改为 `WITHDRAWN`。
5. 这些申请写入 `withdrawnAt = now`，展示类型为 `WITHDRAWN_BY_SECOND_ROUND_OPEN`。
6. 老师端不再把这些普通申请显示为可处理申请。
7. 已经 `ACCEPTED` 且仍有 project_member 的学生不被自动移出项目。

- [x] ✅ 批准上述阶段切换规则
- [ ] ❌ 修改意见：___________

### ❓ Q6：前端文案是否统一使用“征集志愿”？

当前部分页面使用“补录模式”。本需求讨论中用户使用“征集志愿”，建议统一为“征集志愿”。

- [x] ✅ 批准把相关 UI 文案从“补录”统一为“征集志愿”
- [ ] ❌ 保留“补录”文案：___________

### ❓ Q7：流程性决策 / 权限边界确认

一句话总流程：

普通志愿阶段结束前，老师可为未招满项目申请参加征集，已录取学生可申请退出且必须在开放前获得老师批准；管理员开放征集后，普通未完成申请统一关闭，符合条件学生只能提交 1 个征集志愿，老师/委托审核人处理后直接录取或拒绝。

学生权限：

1. 普通阶段最多提交 5 个普通申请。
2. 已 accepted 后不能继续普通申请。
3. 已 accepted 学生只能在 `secondRoundEnabled = false` 时发起退出申请。
4. 退出申请 pending 时，学生仍属于原项目。
5. 退出被批准后，原 application 变为 `WITHDRAWN`，学生可在征集开放后参加征集。
6. 征集开放后，符合条件学生只能提交 1 个征集志愿。

老师权限：

1. 普通阶段处理申请、面试、offer、拒绝。
2. 项目未招满且管理员未开放征集时，可申请项目参加征集。
3. 老师不能直接开放征集。
4. 老师只能在征集开放前审批 accepted 学生退出申请。
5. 征集申请跳过面试，老师/委托审核人通过后直接 `ACCEPTED`。

管理员权限：

1. 管理员决定何时开放征集。
2. 开放征集时，系统关闭普通未完成申请。
3. 开放征集后，学生项目大厅只展示征集项目。
4. 开放征集后，不再允许已录取学生通过退出申请加入本次征集。

系统自动行为：

1. 普通 offer 仍保留 48 小时确认逻辑。
2. 征集 offer 不走 48 小时确认。
3. 退出成功后不保留 project_member 历史，直接移除当前成员并同步 `currentMembers`。
4. `application.status` 不新增状态码；撤回/关闭/退出后统一使用 `WITHDRAWN`。

- [x] ✅ 批准上述流程和权限边界
- [ ] ❌ 修改意见：___________

---

## 2. 任务执行表 (Construction Roadmap)

| # | 任务 | 依赖 | 状态 | 备注 |
|---|------|------|------|------|
| T1 | 后端：补齐学生 Workspace 数据与退出申请接口 | Q1, Q2, Q7 | `[ ]` | 学生提交后 `project_member.status = PENDING_TERMINATION` |
| T2 | 后端：补齐教师 Workspace 数据与退出审批接口 | T1 | `[ ]` | 批准后 application -> `WITHDRAWN`，删除 member，同步人数 |
| T3 | 后端：管理员开放征集时关闭普通未完成申请 | Q4, Q5 | `[ ]` | `PENDING`、`PROVISIONAL_ACCEPTED` 普通申请 -> `WITHDRAWN` |
| T4 | 后端：Application/Workspace DTO 返回展示类型和退出申请状态 | Q3 | `[ ]` | `withdrawnDisplayType`, `exitRequestStatus`, member status/reason/feedback |
| T5 | 学生端：项目大厅文案和征集模式对齐 | Q6 | `[ ]` | `StudentHallView.vue` |
| T6 | 学生端：我的申请/Offer 页显示不同 `WITHDRAWN` 类型 | T4 | `[ ]` | `StudentTrackerView.vue`, `StudentOfferView.vue` |
| T7 | 学生端：Workspace 退出入口接真实接口 | T1, T4 | `[ ]` | `StudentWorkspaceView.vue`，只在征集开放前可见/可用 |
| T8 | 教师端：Workspace 退出审批入口接真实接口 | T2, T4 | `[ ]` | `TeacherWorkspaceView.vue` 是当前路由使用页面 |
| T9 | 管理员端：Second Round 页补充确认提示和 pending exit 信息 | T3, T4 | `[ ]` | `AdminSecondRoundView.vue` |
| T10 | 冒烟测试：编写并运行 PowerShell API 测试 | T1-T9 | `[ ]` | 必须有 PASS 日志 |
| T11 | 前端 build 与基本路由检查 | T5-T9 | `[ ]` | `npm.cmd run build` |

---

## 3. MVP 范围与验收标准 (Acceptance Criteria)

- [ ] 学生 accepted 后，征集开放前可以申请退出项目。
- [ ] 学生退出申请 pending 时，学生仍保持 accepted，不进入征集池。
- [ ] 老师可以在征集开放前批准或拒绝退出申请。
- [ ] 老师批准退出后，原 application 使用 `WITHDRAWN`，project_member 被移除，项目当前成员数减少。
- [ ] 管理员开放征集后，普通未完成申请统一变为 `WITHDRAWN`，老师端不再处理这些普通申请。
- [ ] 管理员开放征集后，未审批退出申请不再生效，学生仍保留原 accepted 项目。
- [ ] 学生项目大厅在征集阶段只展示征集项目。
- [ ] 征集阶段学生只能提交 1 个征集志愿。
- [ ] 征集申请仍跳过面试，通过后直接 `ACCEPTED`。
- [ ] 前端能区分展示三种 `WITHDRAWN`：学生主动撤回、征集开放关闭、录取后退出。
- [ ] special request 保留原流程，不被当作征集志愿处理。
- [ ] **Phase 4 必须提供 PowerShell 冒烟测试 PASS 记录。**

## 4. 不在本次范围

- [ ] 不新增 application 状态枚举，例如 `EXITED`、`WITHDRAWN_AFTER_ACCEPTANCE`。
- [ ] 不删除 `frontend/cpt202-frontend/src/views/TeacherApplicationsView.vue` 旧/参考文件。
- [ ] 不重构 unrelated dashboard、profile、showcase；Workspace 只接入本次退出项目真实接口，不做额外视觉重构。
- [ ] 不改变普通志愿 5 个申请位规则。
- [ ] 不改变普通 offer 48 小时确认规则。
- [ ] 不把 special request 合并进征集志愿。

## 5. Phase 3 启动门槛

开发 AI 进入代码实现前，必须确认本文件中 Q1-Q7 的选项已经由人类手动勾选为 `[x]`。

如果未勾选，即使用户口头说“开始开发”，开发 AI 也应停止并提示：

```text
phase2_tasks.md 中的决策项尚未勾选，请先审阅并勾选后再进入 Phase 3。
```
