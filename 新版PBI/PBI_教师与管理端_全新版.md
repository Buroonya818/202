# CPT202 项目 PBI - 教师与管理员端 (全新业务逻辑版)

> 本文档基于 V3.0 Master Logic 梳理，主要覆盖教师的项目与人才管理，以及全局系统管理员的控制策略。

## 模块 5：项目发布与筛选 (Teacher Initiation)

### PBI-T501: 项目发布管理
**User Story**: 作为一名教师，我需要能在教师控制台发布新的学生项目，并管理草稿和上下线状态。
**Acceptance Criteria (AC)**:
1. 在提交发布时，指明需要招募的人数上限（Capacity）。
2. 项目一经发布，即可被大厅索引；当 Capacity 已满时，大厅应停止接受该项目的新申请入口。

### PBI-T502: 盲审模式适配 (Blind Recruiting UI)
**User Story**: 如果学校管理员开启了盲审模式，我在审批中心看到的信息必须自动去敏感化。
**Acceptance Criteria (AC)**:
1. 前端监听到 `dashboard.policy.blindRecruiting == true`。
2. 隐藏列表和浮窗中的：学生照片、真名、班级级别，仅用类似 "Candidate A" 以及技能和文书展示。

---

## 模块 6：人才面试与差额 Offer 控制 (Selection Flow)

### PBI-T601: 侧边栏“胶囊”筛选与批量排期
**User Story**: 面对大量的申请记录，我需要能根据项目分类进行快速筛选，并对选中初筛通过的人发起批量面试。
**Acceptance Criteria (AC)**:
1. 点击侧边的 Project Capsule 时，中间的候选人列表动态刷新。
2. 勾选多名学生后，点击“批量面试安排”，弹窗要求教师输入至少 2 个可选时间段供候选人挑选项。

### PBI-T602: 1.2倍差额录取控制
**User Story**: 在线下面试后，我希望给表现最好的学生发 Offer。考虑到可能会有人拒绝，我希望能多发 20% 的录取。
**Acceptance Criteria (AC)**:
1. 教师后台不支持独立的候补操作区（废弃 Waitlist），所有想要录取的统一选中发 Offer。
2. **额度阻断**：发送请求时，后端校验当前已发出的有效 Offer (包含 `PROVISIONAL` 状态) 不能超过项目容量的 1.25 (向上取整等算法) 限额。超过则提示发配失败。
3. 这些录取代号为 `PROVISIONAL_ACCEPTED`，开启跑秒倒计时，以先到先得的模式竞争真实名额。

---

## 模块 7：团队管理与退出审核 (Workspace & Termination)

### PBI-T701: 学生辞职审核
**User Story**: 当学生在工作区发起“退出申请”后，我需要接到通知，并审核其退出理由。
**Acceptance Criteria (AC)**:
1. 学生提交的离职理由显示在 Teacher Workspace 的“退出审批队列”。
2. **拒绝方案**：教师必须填写一句简短回退建议，拒绝后，学生账号在该项目中解套，继续被绑定。
3. **同意方案**：教师选择同意，系统立即将该学生的对应 `ProjectMember` 记录移除，项目的 `CurrentMembers` 自动名额 -1，留出空位。

### PBI-T702: Q&A 回答机制
**User Story**: 我需要在后台集中看到所有关于我项目的学生提问，以减少重复私信。
**Acceptance Criteria (AC)**:
1. 在项目操作菜单下进入特定项目的 Q&A 管理页。
2. 仅拥有解答权限（输入回执），一旦提交立即公开展示至公共大厅项目详情底部。

---

## 模块 8：行政策略与救亡机制 (Admin Global Rules)

### PBI-A801: 征集志愿总开关 (Second Round Express)
**User Story**: 项目招募阶段尾声，为了拯救既没有发满名额的导师，也没有捞到位置的“滑档”学生，管理员需能开启第二轮绿色信道。
**Acceptance Criteria (AC)**:
1. Admin 勾选激活“开启征集志愿”。此操作不可逆。
2. Frontend 通知广播：“系统已进入征集志愿阶段”。

### PBI-A802: 极速抢位逻辑实现 (Express Onboarding)
**User Story**: 作为进入“征集志愿”流程的未就业学生和缺员老师，我希望整个匹配过程尽可能无摩擦，一键到底。
**Acceptance Criteria (AC)**:
1. 参与权限判定：拥有已入职 (`ACCEPTED`) 状态或正在正常工作区的学生将被阻断参与。仅“全拒得”滑档生与“成功退出解绑”的学生可以看到特定“Second Round”入口。
2. **跳过面试**：学生投递后不存在安排面试操作。
3. **跳过倒计时**：讲师点击“录取”的一瞬间，不是发 `PROVISIONAL_OFFER`，而是直接跨越写入为 `ACCEPTED`。
4. **同生互斥**：一名学生在这个阶段仅能填报 1 项征集志愿志愿。 
