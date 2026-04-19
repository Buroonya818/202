# CPT202 项目 PBI - 学生端 (全新业务逻辑版)

> 本文档基于 V3.0 Master Logic 梳理，覆盖学生用户旅程的完整背书。

## 模块 1：认证与个人资料 (Authentication & Profile)

### PBI-S101: 首次登录强制信息采集
**User Story**: 作为一名首次注册登录的学生，我需要被强制引导填写基本真实资料，以便教师能够正确评估我的背景。
**Acceptance Criteria (AC)**:
1. 学生成功注册并首次跳转到 `StudentDashboard` 时，系统自动弹出“个人资料完善”弹窗/全屏遮罩，且不可通过点击外部区域关闭。
2. 必须填写的字段包括：真实姓名、学号、院系、专业、年级。
3. 点击保存后，数据持久化至 DB，页面解除遮罩。
4. **遗留问题修复**：从前端 `StudentProfileView` 中的"删除头像"按键中剥离该填写逻辑。

### PBI-S102: 简历与档案管理
**User Story**: 作为一名申请人，我希望能在 Profile 页面上传和管理我的简历 PDF 文件，以便在申请不同项目时选用。
**Acceptance Criteria (AC)**:
1. 支持 PDF 格式文件上传，单文件最大限制 5MB。
2. 限制单个学生最多上传 5 份历史简历。

---

## 模块 2：探索与搜索大厅 (Project Hall)

### PBI-S201: 项目搜索与过滤
**User Story**: 作为一名学生，我希望能在项目大厅中浏览当前处于 `AVAILABLE` 状态的项目，并通过关键词检索我感兴趣的实验室。
**Acceptance Criteria (AC)**:
1. 大厅列表应默认根据后台的“推荐策略 (Recommendation Policy)” 对项目进行排序。
2. 支持高级搜索维度：按老师所属院系、项目Tag 筛选。

### PBI-S202: 项目详情与提问 (Q&A)
**User Story**: 作为一名候选人，我希望在进入详情页仔细阅读要求时，能对模糊的细节向老师发起提问。
**Acceptance Criteria (AC)**:
1. 点击大厅项目卡片，进行全页跳转（并非侧划窗），进入独立的 `StudentProjectDetailView`。
2. 详情页下方展示 Q&A 模块：学生仅可见“提问框”。
3. 提交问题后，问题状态即时刷新在下方的历史问答列表中，标注“等待教师回答”。

---

## 模块 3：核心申请流 (Tracker & Offers)

### PBI-S301: 投递申请与额度限制
**User Story**: 作为一名学生，我希望点击“立即申请”后，能选择一份简历和填写申请动机并发送给老师。
**Acceptance Criteria (AC)**:
1. 点击申请弹出二次确认框，选择指定的简历并输入不超过 150 词的动机描述。
2. 提交前进行校验：如果该学生已经申请了 5 个处于存续状态的项目，则拒绝提交并提示额度已满。

### PBI-S302: 面试邀请响应 (Tracker)
**User Story**: 当我收到面试邀请后，我需要在追踪面板中选择一个面试时段并确认。
**Acceptance Criteria (AC)**:
1. Tracker 中对应卡片变成“待面试”交互态。
2. 用户选择其中一个候选时段点击“确认”后，进入 `INTERVIEW_ACCEPTED` 并在等候 Offer 序列中。

### PBI-S303: 多项互斥与“同切”机制 (The Mutual Exclusion)
**User Story**: 为了公平，当我接受了 A 项目的录取通知后，系统应该自动终止我在其他项目中的申请进程。
**Acceptance Criteria (AC)**:
1. 处于 `PROVISIONAL_ACCEPTED` 的 Offer 会有 48 小时倒计时。
2. 一旦学生点击接受 (变为 `ACCEPTED`)，该学生在后台被标记为“已就职”。
3. **互斥触发**：系统将其剩余在其他项目下的 `PENDING` 或 `PROVISIONAL_ACCEPTED` 状态自动强切为 `REJECTED/WITHDRAWN`，并退赛处理。

### PBI-S304: 1.2倍差额的“被动踢出”逻辑
**User Story**: 教师实行 1.2倍 Offer 发放，如果我手慢导致项目名额被前几个人抢先占满，我的 Offer 需自动失效。
**Acceptance Criteria (AC)**:
1. 如果该项目（如招5人）已经被5人确认接受。
2. 我原本还有 10 小时考虑期的 Offer，在第5个人点击的瞬间，前端操作按键自动置灰并标明 `REJECTED_BY_CAPACITY`（因名额满失效）。

---

## 模块 4：工作空间与退出流 (Workspace)

### PBI-S401: 工作空间的视觉锁定与辞职
**User Story**: 如果我觉得当前项目不合适，我应该能发起正式的退出申请。
**Acceptance Criteria (AC)**:
1. **视觉锁**：提交辞职申请及理由后，前端界面对该项目卡片附加特效罩（呈现被锁定的 UI 状态），表示“退出申请审核中”。
2. **反馈解锁**：如果教师在后台**拒绝**辞职申请，UI 解除锁定，浮现 Teacher Feedback 的拒绝理由内容。
3. **名额释放**：如果教师在后台**同意**该辞职申请，该项目卡片直接从 Student Workspace 删除，学生丧失原本的访问权限，且获得参与“征集志愿”的资格。
