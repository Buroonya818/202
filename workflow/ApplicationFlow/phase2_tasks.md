# Phase 2 任务表 - Application（申请/导师申请）模块

> 状态：**等待你的批准**  
> 相关视图：
> - 学生端：`frontend/cpt202-frontend/src/views/StudentTrackerView.vue`, `StudentOfferView.vue`, `StudentFavoritesView.vue`
> - 教师端：`frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`, `TeacherProjectsView.vue`
> - 后端：`backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`, `Module4StudentService.java`

---

## 1. 你需要确认的决策 (Blueprint Decisions)

### 🔧 技术向决策

#### ❓ Q1：申请提交入口统一策略
> 背景：目前存在两套申请提交入口同时写入 `application` 表：
> - SelectionFlow: `POST /api/flow/student/applications`（支持二轮、盲招、推荐策略、5上限）
> - Module4: `POST /api/module4/student/requests`（不支持上述策略，字段映射也不同，只算 PENDING+PROVISIONAL+ACCEPTED）
> 这会导致同一学生的申请限制计算不一致、策略被绕过。

- [ X] ✅ **方案 A（推荐）**：废弃 Module4 的 `createRequest`/`withdrawRequest`/`getMyRequests`，统一走 SelectionFlow 入口。Module4 前端路由重定向到 SelectionFlow API。
- [ ] ❌ **方案 B**：保留双入口，但抽取公共校验层（申请限制、策略感知）到共享 Service，确保两写入路径行为一致。修改意见：___________

#### ❓ Q2：面试排期信息持久化
> 背景：教师批量安排面试时，前端传了 `mode` (online/offline) 和 `locationOrLink`，但后端 `Application` 实体没有对应字段，刷新后丢失。

- [ ]X ✅ **方案 A（推荐）**：在 `application` 表新增 `interview_mode` (VARCHAR(20)) 和 `interview_location_or_link` (VARCHAR(500)) 两个字段。
- [ ] ❌ **方案 B**：将 mode 和 locationOrLink 编码进 `interview_slots` JSON 数组的第一个元素（如前缀标记），不新增表字段。修改意见：___________

#### ❓ Q3：前端缺失入口补充
> 背景：后端已实现以下接口，但前端新版页面缺少对应按钮：
> - `POST /flow/student/favorites/apply-all`（StudentFavoritesView 无"一键投递全部"按钮）
> - `POST /flow/teacher/applications/{id}/role`（新版 TeacherApplicationsView 无"分配角色"入口，旧版有）

- [x] ✅ **方案 A（推荐）**：前端补充缺失入口。StudentFavoritesView 顶部增加"一键投递全部收藏"按钮（二轮模式下禁用或限制）；新版 TeacherApplicationsView 的学生档案弹窗中增加"分配角色"下拉框（仅对 ACCEPTED/PROVISIONAL_ACCEPTED 显示）。
- [ X] ❌ **方案 B**：废弃这些后端接口，认为当前前端交互已足够。修改意见：___________这里只保留和实现：顶部增加"一键投递"按钮（二轮模式下禁用或限制）

---

### 📋 流程性决策

#### ❓ Q4：正常志愿 vs 征集志愿的完整流程定义
> 背景：目前代码中正常志愿和征集志愿的逻辑交织在一起，但缺少明确的流程边界定义。需要确认两者的完整生命周期、切换条件和数据隔离策略。

**以下流程定义请审阅并勾选确认：**

**【正常志愿流程】**

| 阶段 | 触发条件 | 学生端状态 | 教师端动作 | 状态流转 |
|------|---------|-----------|-----------|---------|
| 1.投递 | 学生提交申请 | PENDING | 收到申请通知 | — |
| 2.面试邀请 | 老师发送2+个时段 | PENDING (interviewSlots 已填充) | 安排面试 | — |
| 3.面试回应 | 学生接受/拒绝时段 | PENDING (interviewAccepted=true/false) | 收到回应通知 | — |
| 4.录取决定 | 老师发Offer或Reject | PROVISIONAL_ACCEPTED / REJECTED | 批量决策 | PENDING → PROVISIONAL_ACCEPTED / REJECTED |
| 5.学生确认 | 学生接受/拒绝Offer | ACCEPTED / REJECTED | 收到确认通知 | PROVISIONAL_ACCEPTED → ACCEPTED / REJECTED |
| 6.归档 | 学生接受后自动加入项目 | ACCEPTED | 成员列表更新 | 其他PENDING申请自动变为REJECTED |

**【征集志愿（二轮/补录）流程】**

| 阶段 | 触发条件 | 学生端状态 | 教师端动作 | 状态流转 |
|------|---------|-----------|-----------|---------|
| 0.管理员开启 | 管理员设置 secondRoundEnabled=true | — | — | — |
| 1.老师申请 | 项目未满，老师提交二轮开放请求 | — | 点击"申请开放二轮征集" | project.secondRoundRequested=true |
| 2.学生筛选 | 系统识别"滑档"学生（slided=true：所有申请都是终端状态且无ACCEPTED） | — | — | 学生Dashboard显示二轮模式Banner |
| 3.投递 | 二轮学生只能从"已开放二轮且有缺额"的项目中选择 | PENDING (secondRoundApplication=true) | 收到申请通知 | — |
| 4.直接录取 | 二轮申请跳过面试，老师直接决定 | ACCEPTED / REJECTED | 批量决策（二轮直接发ACCEPTED） | PENDING → ACCEPTED / REJECTED |
| 5.归档 | 学生被录取后自动加入项目 | ACCEPTED | 成员列表更新 | — |

**【切换条件与互斥规则】**

- [x] ✅ **确认以下规则**：
  - **切换条件**：正常志愿 → 征集志愿的切换由**管理员**控制（secondRoundEnabled + secondRoundInitializedAt 时间窗口）。不满足 slided 条件的学生继续留在正常志愿流程。
  - **互斥规则**：一旦学生有任何一条申请变为 ACCEPTED，该学生**永久冻结**所有新申请（包括正常志愿和征集志愿）。
  - **数据隔离**：二轮学生的项目列表只显示 `secondRoundRequested=true && vacancyCount>0` 的项目；非二轮学生仍能看到所有 AVAILABLE 项目。
  - **数量限制**：正常志愿最多5个并行申请；征集志愿最多1个申请（且必须是二轮项目）。
  - **面试跳过**：二轮申请 `secondRoundApplication=true` 时，老师端不能发送面试邀请（后端已拦截），直接发 ACCEPTED。

- [ ] ❌ **有修改意见**：___________

#### ❓ Q5：各角色在各申请状态下的权限边界
> 背景：需要明确学生、老师、管理员在每个申请状态下分别能做什么、不能做什么，防止状态机被破坏。

**以下权限矩阵请审阅并勾选确认：**

**【学生权限矩阵】**

| 当前状态 | 允许操作 | 禁止操作 |
|---------|---------|---------|
| PENDING (无面试) | Withdraw 撤回 | 修改申请内容、重复投递同一项目 |
| PENDING (有面试, 未回应) | RespondInterview(接受/拒绝时段)、Withdraw | 直接修改面试时段 |
| PENDING (已拒绝面试) | Withdraw | RespondInterview（已经拒绝后不应再改？）、ExpectOffer（老师不会给拒绝面试的发offer） |
| PROVISIONAL_ACCEPTED | DecideOffer(接受/拒绝Offer) | Withdraw、RespondInterview |
| ACCEPTED | 查看状态（只读） | 任何修改操作（冻结状态） |
| REJECTED | 查看状态（只读） | 任何修改操作 |
| WITHDRAWN | 查看状态（只读） | 任何修改操作 |

**【教师权限矩阵】**

| 申请状态 | 允许操作 | 禁止操作 |
|---------|---------|---------|
| PENDING (无面试) | InviteInterview、Reject（？） | IssueOffer（未面试不能直接发offer，除非二轮/特批） |
| PENDING (有面试, 未回应) | — | IssueOffer、Reject（需等学生回应后） |
| PENDING (已接受面试) | IssueOffer、Reject | InviteInterview（已安排过） |
| PENDING (已拒绝面试) | Reject | IssueOffer、InviteInterview |
| PROVISIONAL_ACCEPTED | AssignRole | IssueOffer、Reject、InviteInterview |
| ACCEPTED | AssignRole | 任何决策操作 |
| REJECTED / WITHDRAWN | 查看（只读） | 任何决策操作 |

> **特殊规则**：
> - 二轮申请（secondRoundApplication=true）：教师只能 IssueOffer（直接发 ACCEPTED）或 Reject，**禁止 InviteInterview**。
> - 委托审批（delegatedReviewer）：被委托的学生账号可代老师审批二轮申请，调用 `/flow/student/delegated/offers`。

- [x] ✅ **确认以上权限矩阵**
- [ ] ❌ **有修改意见**：___________

#### ❓ Q6：异常分支与时间窗口策略
> 背景：当前代码对异常分支和时间的处理不完整，需要明确边界情况的处理策略。

**【异常分支处理】**

| 异常场景 | 当前代码行为 | 期望行为 |
|---------|------------|---------|
| 学生拒绝面试后 | status=PENDING, interviewAccepted=false。老师不能再发offer，但可以reject | **待确认**：学生拒绝面试后是否允许 Withdraw？是否应自动变为 REJECTED？ |
| 学生拒绝 Offer 后 | status=REJECTED | **待确认**：拒绝后是否自动进入二轮（如果二轮已开启）？还是保持 REJECTED 等待二轮开放？ |
| 老师发 Offer 后学生不操作 | offerExpireAt=48小时后，但无自动处理逻辑 | **待确认**：48小时后是否自动将 PROVISIONAL_ACCEPTED 变为 REJECTED？还是保持原状态？ |
| 学生已接受 Offer（ACCEPTED） | 其他申请自动变为 REJECTED | ✅ 已实现 |
| 二轮征集期间老师撤销二轮请求 | 无撤销接口 | **待确认**：是否需要允许管理员/老师撤销二轮开放？撤销后已投递的二轮申请如何处理？ |

**【时间窗口策略】**

| 时间维度 | 当前行为 | 待确认策略 |
|---------|---------|-----------|
| 二轮开启时间 | 仅检查 secondRoundEnabled=true | **待确认**：是否增加 `now >= secondRoundInitializedAt` 判断？ |
| Offer 有效期 | 设置 offerExpireAt = now + 48h，但无过期处理 | **待确认**：是否需要定时任务自动将超期 PROVISIONAL_ACCEPTED 变为 REJECTED？ |
| 面试时段有效期 | 无有效期概念 | **待确认**：面试时段是否应有过期时间？过期后如何处理？ |

- [x] ✅ **确认以下策略（推荐组合）**：
  - 学生拒绝面试后：**保持 PENDING 状态，允许 Withdraw，老师可 Reject**。不自动变更状态。
  - 学生拒绝 Offer 后：**保持 REJECTED，不自动进入二轮**。二轮资格由 slided 条件重新计算决定。
  - Offer 48小时过期后：**需要自动失效**。建议增加定时任务或查询时判断，超期 PROVISIONAL_ACCEPTED 自动变为 REJECTED。（这里要在前端显示，或者有一个倒计时，在每个offer）
  - 二轮开启时间：**增加时间窗口判断**。仅当 `secondRoundEnabled=true && secondRoundInitializedAt != null && now >= secondRoundInitializedAt` 时生效。
  - 二轮撤销：**Phase 1 暂不实现撤销功能**，但预留扩展。

- [ ] ❌ **有修改意见**：___________

---

## 2. 任务执行表 (Construction Roadmap)

| # | 任务 | 依赖 | 类型 | 状态 | 备注 |
|---|------|------|------|------|------|
| T1 | 统一申请提交入口（按 Q1 决策执行） | Q1 | 技术 | `[ ]` | 若选 A：废弃 Module4 createRequest/withdrawRequest，前端切到 SelectionFlow API |
| T2 | 修复前端状态枚举对齐（ADMITTED/WAITLIST） | — | 技术 | `[ ]` | 移除前端不存在的状态值 |
| T3 | 修复 statusClass/statusCss 语义混乱 | T2 | 技术 | `[ ]` | PROVISIONAL_ACCEPTED → 'provisional'，ACCEPTED → 'accepted' 等 |
| T4 | 持久化面试排期 mode/location（按 Q2 决策执行） | Q2 | 技术 | `[ ]` | 新增字段或 JSON 编码 |
| T5 | 前端补充缺失入口（apply-all、assignRole，按 Q3 决策执行） | Q3 | 技术 | `[ ]` | StudentFavoritesView + TeacherApplicationsView 增删按钮 |
| T6 | 添加二轮时间窗口校验（按 Q6 决策执行） | Q6 | 流程 | `[ ]` | 修改 isSecondRoundMode 及相关后端逻辑 |
| T7 | 实现 Offer 超期自动失效（按 Q6 决策执行） | Q6 | 流程 | `[ ]` | 定时任务或查询时判断 |
| T8 | 修复 applyAllFavorites 二轮限制逻辑 | Q4, Q6 | 流程 | `[ ]` | 二轮模式下禁止一键投递 favorites 或限制数量 |
| T9 | 修复权限边界（按 Q5 决策执行） | Q5 | 流程 | `[ ]` | 后端增加状态权限校验，防止非法操作 |
| T10 | 清理旧版 TeacherApplicationsView | — | 技术 | `[ ]` | 物理删除 views/TeacherApplicationsView.vue |
| T11 | 修复 TeacherProjectsView DEMO_MODE 硬编码 | — | 技术 | `[ ]` | 改为 false 或从环境配置读取 |
| T12 | 修复 StudentOfferView waitingList 语义错误 | — | 技术 | `[ ]` | 重命名或重新分组 |
| T13 | 统一前端申请相关页面文案语言 | — | 技术 | `[ ]` | 学生 Tracker 页面中英文混杂问题 |

---

## 3. MVP 范围与验收标准 (Acceptance Criteria)

- [ ] 学生端只能通过单一入口提交申请，申请限制（5个上限、二轮1个上限）在所有路径下一致
- [ ] 前端显示的状态与后端 `ApplicationStatus` 枚举完全对齐，无 `ADMITTED`/`WAITLIST` 残留
- [ ] 教师批量安排面试后，mode 和 locationOrLink 刷新后仍可正确显示
- [ ] 二轮征集仅在管理员设定的时间窗口内生效，提前开启不触发
- [ ] Offer 超期后自动变为 REJECTED（或按 Q6 确认的替代策略执行）
- [ ] 各角色只能对允许状态下的申请执行允许操作（权限边界校验）
- [ ] 旧版 TeacherApplicationsView 已物理删除
- [ ] **Phase 4 必须提供 PowerShell 冒烟测试 PASS 记录**
