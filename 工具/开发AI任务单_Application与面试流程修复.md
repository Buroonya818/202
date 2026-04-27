# 开发AI任务单

## 0. 任务信息
- 任务名：Application 与面试流程修复
- 所属模块：学生申请流 / 教师申请列表 / 面试排期
- 所属流程：学生申请 -> 教师约面试 -> 教师发 Offer -> 学生确认 Offer
- 类型：Bug修复 / 逻辑补全 / 流程修正
- 优先级：P1
- 相关角色：Student / Teacher
- 测试账号 / 样例身份：若现有种子账号仍可用，优先使用 `mia.wang24`（学生）与 `prof.sun`（教师）；否则 `TODO_CONFIRM`
- 相关页面 / 路由：
  - `/student/hall`
  - `/student/favorites`
  - `/student/offer`
  - `/teacher/applications`
- 相关接口：
  - `GET /api/flow/student/projects`
  - `GET /api/flow/student/favorites`
  - `GET /api/flow/student/applications`
  - `POST /api/flow/student/applications`
  - `POST /api/flow/student/applications/{applicationId}/offer-response`
  - `GET /api/flow/teacher/dashboard`
  - `POST /api/flow/teacher/schedule`
  - `POST /api/flow/teacher/offers`

## 1. 一句话任务目标
- 在不改变现有主业务规则的前提下，修复学生申请提醒、教师面试排期、学生面试信息展示、以及教师申请列表对终态申请处理不正确的多个问题。

## 2. 当前问题
- 触发场景：
  - 学生已经接受某个项目的 Offer 后，进入项目大厅 / 收藏页。
  - 教师在申请列表中安排面试、发送排期邀请、处理 Offer / Reject。
  - 学生在学生端查看面试邀请与面试详情。
- 触发角色 / 账号：
  - 学生账号
  - 教师账号
- 当前操作步骤：
  1. 学生正常申请项目，教师安排面试或发 Offer。
  2. 教师在 `/teacher/applications` 页面继续处理申请列表中的学生。
  3. 学生在 `/student/offer`、`/student/hall`、`/student/favorites` 中查看状态或尝试继续申请。
- 当前实际表现：
  - 学生接受某个 Offer 后，系统逻辑虽然已禁止继续申请，但页面缺少明确的弹窗提醒，用户无法直观看到“为什么不能申请”。
  - 教师端面试排期候选时段可重复添加，同一快捷时段重复点击会出现多个重复值。
  - 教师端候选时段没有 5 个上限。
  - 教师端在线模式下不填会议链接、线下模式下不填地点，也能直接发送排期邀请。
  - 学生端面试卡片没有正确展示面试模式、地点 / 会议链接，现有“Mode”展示与真实业务信息不一致。
  - 教师给学生发出 Offer 后，学生确认接受该 Offer，教师端申请列表里该学生仍然存在，并且仍可继续执行 Reject 等操作。
  - 教师如果直接 Reject 某个学生，该学生状态虽然变成 `REJECTED`，但依旧继续显示在教师申请列表中。
- 明确不符合预期的点：
  - 已接受 Offer 的学生不应在“可继续申请”上只表现为静默禁用，应该给出明确说明。
  - 教师面试排期不应允许重复候选时段和缺失关键信息的邀请。
  - 学生端应看到真实的面试信息，而不是只看到抽象状态。
  - 教师申请列表不应继续保留已经终止处理的申请，尤其是不应允许把 `ACCEPTED` 再改成 `REJECTED`。
- 当前影响：
  - 用户会误判系统逻辑，认为申请入口失效或状态不清楚。
  - 面试排期数据可能不完整或脏数据进入后端。
  - 学生看不到有效的面试安排信息。
  - 教师端可对终态申请继续操作，存在严重流程错误和数据一致性风险。
- 已知相关文件：
  - 前端：
    - `frontend/cpt202-frontend/src/views/StudentHallView.vue`
    - `frontend/cpt202-frontend/src/views/StudentFavoritesView.vue`
    - `frontend/cpt202-frontend/src/views/StudentOfferView.vue`
    - `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`
    - `frontend/cpt202-frontend/src/composables/studentFlowShared.js`
    - `frontend/cpt202-frontend/src/composables/useStudentProjects.js`
    - `frontend/cpt202-frontend/src/composables/useStudentApplications.js`
  - 后端：
    - `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
    - `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`
    - `backend/src/main/java/com/cpt202/backend/dto/flow/BatchScheduleRequest.java`
    - `backend/src/main/java/com/cpt202/backend/dto/flow/StudentDashboardResponse.java`
    - `backend/src/main/java/com/cpt202/backend/dto/flow/TeacherDashboardResponse.java`
    - `backend/src/main/java/com/cpt202/backend/entity/Application.java`
    - `backend/src/main/java/com/cpt202/backend/enums/ApplicationStatus.java`

## 3. 最终要实现的结果
- 用户侧结果：
  - 学生接受某个 Offer 后，进入相关页面时能明确知道自己为什么不能继续申请。
  - 学生在面试相关页面能看到真实的面试时间、候选时间、线上 / 线下模式、地点或会议链接。
- 教师侧结果：
  - 教师端安排面试时，候选时段不会重复，且最多只能保留 5 个。
  - 教师端发送排期邀请前，线上必须有会议链接，线下必须有地点，缺失时不能发送。
  - 教师端申请列表只保留“仍需处理”的申请，不再继续显示任何已经终态关闭的学生申请。
  - 学生一旦确认接受 Offer，该学生不应继续作为“待处理申请”留在教师申请列表中，也不能再被执行 Reject 或其他后续申请流转操作。
- 管理员侧结果：
  - 本次不要求新增管理员页面或管理员流程。
- 系统侧结果：
  - 前端展示、接口返回、数据库状态三者一致。
  - 终态申请不再允许被错误回写成别的状态。
- 改完后什么情况算完成：
  - 上述问题全部消失，且不破坏当前“学生接受一个 Offer 后，其余申请自动关闭”的主流程。

## 4. 确认过的业务规则
这里只写用户已经明确说过、开发 AI 必须遵守的规则。

- 规则 1：只有当学生“接受”某个老师的 Offer 后，学生才不能再申请别的项目；这个现有业务逻辑是正确的，不能改坏。
- 规则 2：学生接受某个 Offer 后，项目卡片当前不能继续点击申请，这个主逻辑是正确的；本次要补的是明确提醒，而不是改变主规则。
- 规则 3：教师端候选时段同一个值不能重复出现，且候选时段上限为 5 个。
- 规则 4：在线模式下必须填写会议链接，线下模式下必须填写地点，时间与地点 / 链接都完整后才能发送排期邀请。
- 规则 5：学生端必须能够看到面试时间、面试模式、地点或会议链接。
- 规则 6：学生一旦确认接受 Offer，教师端不能再对该申请做后续处理操作。
- 规则 7：教师直接 Reject 某个学生后，该 `REJECTED` 申请不应继续显示在教师申请列表中。
- 规则 8：学生因接受其他老师的 Offer 而被系统自动关闭的申请，如果最终状态是 `REJECTED`，也不应继续显示在教师申请列表中。

## 5. 倾向实现方式
这里只写用户口述中提到的“大概率后端怎么处理”或“可能怎么改”。
这一部分是实现提示，不等于强制业务规则。

- 可能的后端处理方式：
  - 保持现有“学生接受 Offer 后自动关闭其他申请”的主逻辑。
  - 对教师端申请处理增加硬校验：`ACCEPTED` 状态禁止再 Reject、禁止再进入新的申请处理分支。
  - 教师查询申请列表时，只返回仍应出现在“申请处理列表”中的申请；终态申请至少要剔除 `REJECTED`、`WITHDRAWN`、`ACCEPTED`。
  - 面试排期接口在后端做去重、数量上限、线上 / 线下必填项校验，不能只依赖前端。
- 可能的前端处理方式：
  - 学生端在“已接受 Offer”场景下，增加明确提醒；如果现有按钮是静默禁用，可改为受控提示，或增加弹窗 / 对话框 / 明确提示入口。
  - 教师端快捷候选时段点击后不允许重复插入同一值；达到 5 个后应阻止继续添加并提示。
  - 学生端面试卡片按真实数据展示模式和地点 / 链接，不再用抽象文案替代真实信息。
- 可能涉及的状态变化：
  - 现有主状态默认仍使用 `PENDING / PROVISIONAL_ACCEPTED / ACCEPTED / REJECTED / WITHDRAWN`。
  - 本次不新增状态枚举，不新增数据字段；“因接受其他 Offer 而被系统关闭”的申请本次仍使用现有 `REJECTED` 状态承载。
- 如果和现有代码冲突，优先保证第 4 节的业务规则：
  - 不允许为了实现 UI 提示而改掉当前“接受 Offer 后禁止继续申请”的主规则。

## 6. 流程 / 状态要求
如果涉及申请、面试、Offer、确认、撤回、审核等，必须填写。

- 状态字段：
  - `application.status`
  - 面试阶段相关：`interviewSlots` / `selectedInterviewSlot` / `interviewAccepted`
- 允许状态值：
  - `PENDING`
  - `PROVISIONAL_ACCEPTED`
  - `ACCEPTED`
  - `REJECTED`
  - `WITHDRAWN`
- 初始状态：
  - 学生提交申请后初始为 `PENDING`

### 6.1 允许流转
- `PENDING -> PROVISIONAL_ACCEPTED`：教师发出普通轮次 Offer
- `PROVISIONAL_ACCEPTED -> ACCEPTED`：学生确认接受 Offer
- `PROVISIONAL_ACCEPTED -> REJECTED`：学生拒绝 Offer
- `PENDING -> REJECTED`：教师主动拒绝申请，或系统关闭其他未完成申请
- `PENDING -> WITHDRAWN`：学生主动撤回

### 6.2 禁止流转
- `ACCEPTED -/-> REJECTED`：学生已经确认接受后，教师不能再把它改回 Reject
- `ACCEPTED -/-> PENDING`：不能把已确认接受的申请恢复成处理中
- `ACCEPTED -/-> PROVISIONAL_ACCEPTED`：不能把已确认接受的申请退回 Offer 待确认
- `REJECTED -/-> PENDING`：本次不要求支持从拒绝状态恢复回处理中

### 6.3 前端显示限制
- 哪些状态下应该显示什么：
  - 学生端已接受 Offer 时，应显示明确的不可继续申请提示。
  - 学生端面试邀请 / 已确认面试时，应显示候选时段或已选时段、面试模式、地点或会议链接。
  - 教师端申请处理列表只显示仍应处理的申请。
- 哪些状态下不应该再显示什么：
  - `REJECTED` 的申请不应继续显示在教师申请处理列表中。
  - `ACCEPTED` 的申请不应继续显示在教师申请处理列表中。
  - `WITHDRAWN` 的申请不应继续显示在教师申请处理列表中。
- 哪些状态下只能看结果，不能继续操作：
  - `ACCEPTED` 只能看结果，不能继续 Reject、重新发 Offer、重新安排申请处理流程。

## 7. 范围和边界

### 7.1 这次应该改
- 前端页面 / 组件：
  - `StudentHallView.vue`
  - `StudentFavoritesView.vue`
  - `StudentOfferView.vue`
  - `teacher/TeacherApplicationsView.vue`
  - `studentFlowShared.js`（如状态映射或展示逻辑确有需要）
- 后端接口 / service：
  - `SelectionFlowService.java`
  - 如请求 / 响应校验需要，允许最小范围修改对应 DTO / Controller
- 数据表 / 字段 / 状态：
  - 现有 `application` 表中的状态与面试字段
  - 是否新增“拒绝原因 / 终止原因”字段，本次先不默认允许，见 7.5

### 7.2 这次尽量不要改
- 无关页面：
  - Admin 相关页面
  - Showcase 相关页面
  - 登录 / 注册 / 个人资料页面
- 无关接口：
  - 非 selection flow 的接口
  - 项目发布以外的老师工作台无关接口
- 无关重构：
  - 不要借机统一整个前端状态管理
  - 不要借机重构整个 `SelectionFlowService`
  - 不要顺手改现有整体 UI 风格

### 7.3 本次不做
- 不做完整的教师端“历史申请档案页”或单独“已拒绝列表”，除非用户后续明确要求。
- 不做单独的“已录取 / 已确认成员列表”或“申请历史列表”来承接被移除的终态申请。
- 不做管理员侧新功能。
- 不做与本任务无关的推荐策略、第二轮、展示页重构。

### 7.4 超出范围处理
- 如果修复过程中发现必须改动 7.1 之外的内容，是否允许继续扩 scope：不允许
- 如果不允许扩 scope，开发 AI 必须停止实现并输出：`TODO_SCOPE`
- 是否允许为了“代码更优雅”顺手做额外重构：不允许

### 7.5 契约变更许可
- 是否允许新增状态枚举：不允许
- 是否允许新增数据库字段 / migration：不允许
- 是否允许修改 API 请求或返回结构：允许，但仅限最小必要修改
- 是否允许修改已有页面文案：允许，但仅限本任务相关提示文案

## 8. 给开发 AI 的明确任务
把任务拆成开发 AI 可以直接执行的动作。

1. 检查学生端“已接受 Offer 后不可继续申请”的现有实现，确认主逻辑不变，只补充明确提醒。
2. 修正教师端面试排期逻辑：同值去重、最多 5 个候选时段、线上链接必填、线下地点必填。
3. 修正学生端面试信息展示，确保学生可以看到真实的模式、地点 / 链接、候选时段或确认时段。
4. 修正教师端申请处理逻辑，禁止对 `ACCEPTED` 的申请继续执行 Reject 或其他后续申请处理动作。
5. 修正教师端申请列表过滤逻辑，使人工 Reject 后的申请不再继续显示在当前申请处理列表中。
6. 修正教师端申请列表过滤逻辑，使学生确认接受 Offer 后，该 `ACCEPTED` 申请不再继续显示在当前申请处理列表中。
7. 修正教师端申请列表过滤逻辑，使学生因接受其他老师 Offer 而被系统自动关闭、最终变成 `REJECTED` 的申请，也不再继续显示在当前申请处理列表中。
8. 检查 `GET /api/flow/teacher/dashboard` 返回的申请数据与前端列表筛选规则是否一致，避免后端和前端各自维护不同定义。
9. 检查 `POST /api/flow/teacher/offers`、`POST /api/flow/teacher/schedule` 的后端硬校验，保证前端绕过时也不会写入错误状态。
10. 严格控制改动范围，只修改第 7.1 节允许改动的最小文件集合；不要顺手重构无关模块。

## 9. 验收标准
- [ ] 学生接受某个 Offer 后，相关页面存在明确提醒，不再只是静默无法申请
- [ ] 教师端候选时段不会出现重复值，且超过 5 个时会被阻止
- [ ] 教师端在线缺链接、线下缺地点时，不能发送排期邀请
- [ ] 学生端能正确看到面试时间、模式、地点或会议链接
- [ ] 教师端不能再把 `ACCEPTED` 的申请改成 `REJECTED`
- [ ] 教师人工 Reject 后，该 `REJECTED` 申请不再继续显示在申请处理列表中
- [ ] 学生确认接受 Offer 后，该 `ACCEPTED` 申请不再继续显示在申请处理列表中
- [ ] 学生因接受其他老师 Offer 而被系统自动关闭、最终变成 `REJECTED` 的申请，也不再继续显示在申请处理列表中
- [ ] 改动后的流程符合第 4 节业务规则
- [ ] 前端显示与状态流转一致
- [ ] 后端处理结果与页面结果一致
- [ ] 不会破坏已有主流程
- [ ] 本次不做的内容没有被顺手实现

## 9.1 必须回归的旧行为
- [ ] 学生只有在“接受”某个 Offer 后，才不能继续申请别的项目；不能提前把“收到 Offer”误当成锁死时机
- [ ] 学生接受一个 Offer 后，其他仍未终态的申请仍会被自动关闭，现有主流程不能被改坏
- [ ] 教师仍可对符合条件的处理中申请正常发起面试与发 Offer，不能因为修复列表逻辑而误伤主流程

## 10. 测试场景
- 场景 1：学生已接受 Offer，进入 `/student/hall` 或 `/student/favorites`，应看到明确提醒且不能继续申请
- 场景 2：教师在 `/teacher/applications` 连续多次点击同一个候选时段快捷项，列表中只能保留 1 个该时段
- 场景 3：教师尝试添加第 6 个候选时段，应被阻止并提示
- 场景 4（主流程回归）：教师线上模式不填链接、线下模式不填地点时，发送排期邀请失败；补全后成功
- 场景 5（边界 / 反向操作）：学生端收到面试邀请后，可看到候选时段、面试模式、地点 / 会议链接
- 场景 6：教师发出 Offer，学生确认接受后，教师刷新申请列表，该学生不再出现在当前申请处理列表中
- 场景 7：教师直接 Reject 某个学生，刷新申请列表后，该学生不再出现在当前申请处理列表中
- 场景 8：教师试图对已 `ACCEPTED` 的学生继续执行 Reject，后端应拒绝该操作
- 场景 9：学生接受 A 老师的 Offer 后，在 B 老师视角下，该学生原申请被系统自动关闭并变成 `REJECTED`，刷新申请列表后不再显示

## 11. 不确定项
这里不允许假装确定，拿不准就写 `TODO_CONFIRM`。

- 当前无新的 `TODO_CONFIRM`；如果实现过程中发现必须新增状态枚举、数据字段或列表页，必须先停止并输出 `TODO_SCOPE`。

## 12. 开发 AI 交付格式
- 实际修改文件：
- 实际读取但未修改的关键文件：
- 已运行测试：
- 未运行测试及原因：
- 残余风险：
- 未解决的 `TODO_CONFIRM`：
- 未解决的 `TODO_SCOPE`：
