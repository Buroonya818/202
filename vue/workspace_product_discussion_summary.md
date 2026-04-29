# Workspace 产品设计讨论总结

更新时间：2026-04-29

本文只记录当前关于 Workspace 的产品设计讨论，不是开发任务单，也不是代码实现说明。当前根目录 `vue/` 文件夹下的 `StudentWorkspaceView.vue` 和 `TeacherWorkspaceView.vue` 被视为“之前 Workspace UI 版本”的参考来源，因为用户说明当前 active Vue 文件曾被其他 AI 覆盖，旧版 Workspace 现在在 `vue/` 文件夹下。

## 1. 讨论前提

用户明确说明：

- 现在不是要写实现代码。
- 现在是在产品角度讨论 Workspace 应该如何设计。
- 不参考 `workflow/SecondRoundCollectionFlow/phase1_analysis.md` 和 `workflow/SecondRoundCollectionFlow/phase2_tasks.md`。
- 用户个人喜欢旧版 Workspace 的卡片设计和 UI 交互，不希望完全推翻。
- 当前问题不是“旧 UI 不好”，而是 Workspace 功能需要扩展，原来的一层结构装不下这么多功能，所以必须重组信息架构。

当前 `vue/` 文件夹中的旧版 Workspace 特征：

- 学生端有 `Active Projects` / `Archived Projects` 胶囊切换。
- 学生项目卡片有状态 badge、pending termination 遮罩、老师 feedback、退出申请弹窗、评价弹窗。
- 教师端有 `Active Members (Roster)` / `Archived & Evaluations` 胶囊切换。
- 教师成员卡片有 active / pending termination 状态、退出理由查看、approve / reject、reject feedback、评价弹窗。
- 教师端卡片视觉更偏成熟的柔和米白风格，用户喜欢这种卡片质感和交互。
- 当前旧版代码中的项目和成员是 mock data，但 UI 结构可以作为参考。

## 2. Workspace 总定位

Workspace 应该被理解为项目申请流程的后半段。

前半段是：

- 浏览项目
- 申请项目
- 面试 / offer
- 接受 offer

后半段进入 Workspace，包括：

- 学生和老师在项目中的后续协作状态
- 项目成员管理
- 学生退出申请与老师审核
- 最终作品或项目成果上传
- 海报上传与发布控制
- 项目问卷 / 评价
- 项目最终 completed 归档

Workspace 不应该只是：

- 一个 dashboard
- 一个退出申请页面
- 一个互评页面
- 一个纯 archived evaluation 页面

它应该是“已进入项目之后的项目工作台”。

## 3. 保留的旧 UI 方向

用户喜欢并希望保留：

- 卡片式布局。
- 胶囊式切换控件。
- pending termination 的视觉强调。
- completed 水印 / 花纹。
- 卡片 hover、轻阴影、柔和状态色。
- 老师端 active members 的学生卡片交互。
- 退出理由通过弹窗或二级交互查看。
- 老师 feedback 在对应学生卡片相关位置填写和展示。

因此，新的设计不是把 Workspace 改成传统表格或重型后台，而是：

- 保留卡片体验。
- 把原来一层的“学生/项目/评价”混合结构拆成更清楚的层级。
- 把项目级功能和成员级功能分开。
- 让 completed 花纹只在真正项目结束后出现，而不是某个评价提交后就出现。

## 4. 教师端总体结构

教师端采用两级结构。

### 4.1 第一级：Teacher Workspace 首页

Teacher Workspace 首页不再直接显示所有学生成员卡片。

它应该显示项目卡片。

例如：

- 项目 A 卡片
- 项目 B 卡片
- 项目 C 卡片

注意：项目数量来自真实数据，不是固定三个。老师有几个项目，就显示几个项目卡片。

每个项目卡片保留旧版卡片风格，但卡片对象从“学生成员”变成“项目”。

项目卡片建议展示：

- 项目名称。
- 项目简短描述。
- 当前成员数量 / 容量。
- 是否存在 pending exit request。
- 是否存在 project closure 待办。
- 是否已 completed。
- 最近更新时间或提交状态。
- 主按钮：`Manage Project`。

主按钮文案采用：

```text
Manage Project
```

选择这个文案的原因：

- 它比 `End Project` 更宽，不会误导老师以为点击后直接结束项目。
- 它可以覆盖成员管理、退出审核、项目收尾、作品上传、问卷填写等多个动作。
- 它适合作为从项目卡片进入二级页面的主入口。

### 4.2 Teacher Workspace 首页卡片状态

项目卡片可以有以下状态：

- `Active`
- `Action Required`
- `Closure Pending`
- `Completed`

产品上不一定要把这些状态全部做成复杂标签，但卡片上应该能让老师快速判断：

- 有没有退出申请需要处理。
- 有没有项目结束相关任务未完成。
- 项目是否已经彻底 completed。

completed 花纹 / 水印只在项目真正 completed 后出现。

不能因为：

- 某个学生完成评价
- 老师填写了一个 feedback
- 上传了一个文件

就显示 completed。

项目 completed 是最终状态，必须满足项目结束条件。

## 5. 教师端二级页面结构

老师点击某个项目卡片的 `Manage Project` 后，进入该项目的二级页面。

二级页面顶部采用类似学生端 `My Applications` 的胶囊切换。

推荐两个板块：

```text
Team Members | Project Closure
```

其中：

- `Team Members` 负责成员和退出机制。
- `Project Closure` 负责项目结束、项目成果、海报、老师问卷等。

这个二级页面不是弹窗，而是独立页面或完整内容视图，因为它承载的内容较重。

### 5.1 Team Members 板块

`Team Members` 板块继承旧版教师端 active members 页面。

这里显示该项目下的真实成员列表。

成员卡片数量由真实数据决定：

- 如果项目有 2 个学生，就显示 2 张学生卡片。
- 如果项目有 6 个学生，就显示 6 张学生卡片。
- 如果项目有 0 个成员，就显示空状态。

不要写死为 6 个。

每张学生卡片展示：

- 学生姓名。
- 学号。
- 该学生在项目中的角色。
- 当前成员状态。
- 是否有 pending termination request。
- 如果有退出申请，显示明显的 action required 视觉。

### 5.2 学生退出申请在教师端的处理

学生提交退出申请后，老师在该项目的 `Team Members` 板块处理。

卡片状态与旧版保持一致：

- 正常学生卡片是 active 状态。
- 有退出申请的学生卡片变成 warning / pending termination 状态。
- 卡片中显示 action required 提示。
- 老师点击 `Review Request` 或类似按钮查看退出理由。
- 老师可以 approve 或 reject。

老师 reject 时：

- 必须填写 feedback。
- feedback 和该学生卡片绑定。
- 学生端之后能看到该 feedback。
- 学生仍然保留在项目中。
- 学生未来可以再次申请退出。

老师 approve 时：

- 学生成功退出项目。
- 该学生不再是 active member。
- 该项目容量 / 当前成员数发生变化。
- 学生端不再显示该项目的可操作 Workspace。

### 5.3 feedback 的产品位置

老师对退出申请的 feedback 应该在成员卡片相关位置填写，而不是放到项目级问卷里。

原因：

- 退出申请是学生个人级别事件。
- feedback 是针对某个学生的退出理由。
- 它不属于项目整体评价。

教师端 feedback 的交互建议：

- 点击 pending 学生卡片的 `Review Request`。
- 弹出或展开退出理由。
- Reject 时出现必填 feedback 输入框。
- Confirm Rejection 后，feedback 保存并反馈给学生端。

## 6. 教师端 Project Closure 板块

`Project Closure` 是项目级别板块，不针对某一个学生。

它处理整个项目的结束流程。

用户目前确定的内容：

- 老师需要填写对整个项目的问卷调查。
- 老师需要上传作品集 / 项目成果。
- 老师需要处理海报上传和发布。
- 暂时不做 400 字总结，因为这会增加数据库字段和设计复杂度。

### 6.1 Project Closure 应包含的任务

建议包含以下任务块：

1. 项目成果上传。
2. 海报上传与选择。
3. 老师项目问卷。
4. 学生提交状态查看。
5. 最终确认项目完成。

每个任务块应该有状态：

- `Not Started`
- `Draft`
- `Submitted`
- `Completed`
- `Need Review`

具体状态可以后续简化，但产品上必须能表达“哪些还没完成”。

### 6.2 项目成果上传

项目成果上传是项目级别，不是学生个人级别。

当前讨论中，成果上传和海报上传是 Workspace 扩展的重要部分。

早期旧讨论里提到最终成果 PDF 最大 10MB。当前新的老师端讨论中，重点更偏：

- 作品集 / 项目成果上传。
- 海报上传。
- 不先做 400 字总结。

所以 MVP 可以先处理文件上传，不加 400 字总结。

项目成果可以考虑：

- PDF 文件。
- 大小限制后续确定，沿用旧讨论可先按 10MB 理解。
- 上传后显示文件名、上传人、上传时间。
- 项目 completed 后锁定，不允许修改。

### 6.3 海报上传逻辑

用户提出：海报能不能学生和老师都能上传，老师决定最后是否发布。

结论：可以，而且这个产品逻辑合理。

海报应被理解为项目级资源，但上传者可以是学生或老师。

建议规则：

- 学生可以上传海报候选稿。
- 老师也可以上传海报候选稿。
- 一个项目下可以有多个海报候选文件。
- 老师拥有最终选择权。
- 老师在 `Project Closure` 中选择一个候选海报作为最终海报。
- 老师决定是否发布。
- 学生上传的海报不会自动公开。
- 老师上传的海报也不会自动公开，仍需老师显式确认。

老师端可以有两个动作：

```text
Set as Final Poster
Publish Poster
```

也可以合并为：

```text
Select & Publish
```

但从产品安全性看，建议分开：

- 先选择 final poster。
- 再决定是否 publish。

### 6.4 海报文件状态

海报候选文件可以有以下状态：

- `Candidate`
- `Selected as Final`
- `Published`
- `Rejected`

如果后续不想做复杂状态，MVP 可以只做：

- 候选列表。
- 当前 final poster。
- 是否 published。

### 6.5 海报发布权

发布权在老师。

学生权限：

- 上传海报候选稿。
- 查看自己上传的海报。
- 查看老师最终选择和是否发布。
- 在项目 completed 前，根据权限规则可以重新上传或替换自己的候选稿。

老师权限：

- 上传海报候选稿。
- 查看所有学生上传的候选稿。
- 选择最终海报。
- 决定是否发布。
- 在项目 completed 前更换最终海报。
- 项目 completed 后，海报锁定。

### 6.6 是否发布到展示区

如果海报未来会进入 showcase 或优秀作品展示，老师端需要一个明确开关。

建议文案：

```text
Publish to Showcase
```

或：

```text
Include in Public Showcase
```

用户目前只确认“老师决定最后是否发布”，还没有确认是否一定进入 showcase，所以这里作为待确认。

### 6.7 项目 completed 条件

项目卡片上的 completed 花纹只在项目彻底结束后出现。

建议 completed 条件包括：

- 没有未处理的退出申请。
- 项目成果已上传。
- 海报已上传，并且老师已经决定最终发布状态。
- 老师项目问卷已提交。
- 学生端必要提交项已完成。
- 老师点击最终确认项目完成。

如果后续为了 MVP 降低复杂度，可以把 completed 条件简化为：

- 项目成果已上传。
- 老师问卷已提交。
- 海报发布选择已确认。
- 老师点击 `Finalize Project`。

但产品上应明确：completed 是项目最终归档状态。

## 7. 学生端总体结构

学生端保持简单，不做教师端那种两级结构。

学生端只有一个 Workspace 页面。

用户最新确认：

- 学生端简单些。
- 学生端一个页面实现。
- 学生端包含上传作品。
- 学生端包含退出机制。
- 学生端显示老师的一些基本信息。
- 后来确认还是加上状态栏。

因此学生端结构建议：

```text
[轻量状态栏]
[项目基本信息 + 老师信息]
[作品 / 海报上传]
[退出申请机制]
```

### 7.1 学生端状态栏

虽然之前讨论过“不显示当前状态”，但用户最新确认“还是加上状态栏”。

因此学生端加一个轻量状态栏。

这个状态栏不应该做成复杂 dashboard，也不应该占据太多页面空间。

它只是帮助学生快速理解：

- 当前有没有项目。
- 是否有退出申请处理中。
- 上传任务是否完成。
- 项目是否 completed。

状态栏可以显示 3 到 4 个小状态项：

- `Project`
- `Submission`
- `Poster`
- `Exit`

示例：

```text
Project: Active
Submission: Not submitted
Poster: Candidate uploaded
Exit: No request
```

或更紧凑：

```text
Active project | Work not submitted | Poster pending | No exit request
```

状态栏的产品原则：

- 只做信息提示。
- 不替代下面的具体操作区。
- 不放复杂说明文字。
- 不做成新的大模块。

### 7.2 学生端项目和老师信息

学生端需要显示老师基本信息。

建议展示：

- 项目名称。
- 老师姓名。
- 老师学院 / department。
- 老师邮箱。
- 老师头像或默认头像。
- 项目简短描述。

如果信息过多，可以用一个紧凑 card。

学生端不需要像教师端一样显示多个项目卡片，因为正常情况下学生只会有一个 active project。

### 7.3 学生端作品上传

学生可以上传项目作品。

这里的“作品”应作为项目成果候选或最终材料的一部分。

需要后续确认：

- 学生上传的是最终作品，还是作品候选稿。
- 老师是否需要审核学生上传的作品。
- 老师是否能替换或覆盖。

当前产品建议：

- 学生可以上传作品文件。
- 上传后显示文件名、上传时间、上传人。
- 如果老师尚未最终确认项目 completed，学生可以重新上传。
- 项目 completed 后锁定，只读。

### 7.4 学生端海报上传

学生也可以上传海报。

学生上传海报后，它成为项目海报候选稿。

学生端显示：

- 已上传海报文件。
- 上传时间。
- 当前是否被老师选为 final poster。
- 当前是否被老师发布。

学生不能直接发布海报。

老师最终决定：

- 是否选用该海报。
- 是否发布。

### 7.5 学生端退出机制

学生端保留当前旧版的退出申请机制。

核心流程：

1. 学生点击 `Request Exit`。
2. 填写退出理由。
3. 提交后进入 pending 状态。
4. 老师审核。
5. 老师 approve 或 reject。

学生端的退出申请不应该和作品上传混在同一个表单里。

建议作为独立区域：

```text
Exit Request
```

该区域根据状态变化显示不同交互。

## 8. 学生端边界情况

### 8.1 学生没有项目

如果学生还没有 active project，Workspace 不应该显示假项目，也不应该显示上传区。

应显示空状态。

建议内容：

```text
No active project yet
You do not have an active project workspace at the moment.
```

按钮：

```text
Browse Projects
View My Applications
```

如果业务进入征集志愿阶段，后续可以加对应入口，但本次 Workspace 讨论不展开。

### 8.2 学生有项目，正常状态

显示：

- 状态栏。
- 项目与老师信息。
- 作品上传。
- 海报上传。
- 退出申请区域。

按钮：

- 上传 / 替换作品。
- 上传 / 替换海报。
- Request Exit。

### 8.3 学生提交退出申请后，老师未处理

状态栏显示：

```text
Exit: Waiting for supervisor review
```

页面行为建议：

- 项目和老师信息仍可查看。
- 退出申请按钮禁用或变成 `Request Submitted`。
- 显示已提交的退出理由。
- 作品/海报上传是否允许，需要产品确认。

当前建议：

- pending exit 期间仍允许查看作品/海报。
- 不允许修改或重新上传作品/海报。

原因：

- 学生可能即将退出项目。
- 防止 pending exit 状态下修改项目材料造成归属不清。

### 8.4 老师拒绝退出申请

如果老师拒绝，学生仍留在项目中。

学生端显示：

- 老师 feedback。
- 退出状态恢复为可再次申请。
- 按钮文案可以变为 `Request Exit Again`。

允许学生再次申请。

原因：

- 学生可能补充新理由。
- 老师第一次拒绝不代表永远不能退出。
- 真实业务里可能需要二次沟通。

MVP 规则建议：

- 只保留最近一次退出申请理由。
- 只保留最近一次老师 feedback。
- 再次申请会覆盖旧的展示内容，或至少覆盖当前 active request。

这样避免一开始做复杂历史记录。

如果后续要更完整，可以加入退出申请历史列表，但不是当前优先级。

### 8.5 老师批准退出申请

如果老师批准，学生成功退出项目。

学生端不再显示原项目上传区。

页面进入类似“没有 active project”的状态，但可以显示一条结果提示：

```text
Your exit request was approved. You are no longer a member of this project.
```

按钮：

```text
Browse Projects
View My Applications
```

是否给征集志愿入口，取决于后续整体流程，不在本次 Workspace UI 讨论中展开。

### 8.6 项目已 completed

如果项目已 completed，学生端 Workspace 变为只读归档。

学生可以查看：

- 项目基本信息。
- 老师信息。
- 最终作品。
- 最终海报。
- 发布状态。

学生不能：

- 再次上传作品。
- 替换海报。
- 申请退出。

状态栏显示 completed。

## 9. 作品与海报的权限模型

### 9.1 作品上传权限

当前讨论更明确的是：

- 学生端可以上传作品。
- 教师端 Project Closure 也有作品集上传。

产品上需要避免冲突。

建议先定义为：

- 学生上传的是作品提交材料。
- 老师端可以查看学生提交材料。
- 老师端也可以上传或替换最终归档材料。

如果要更简单：

- 作品最终版本由老师端确认。
- 学生上传的内容是候选或提交材料。

### 9.2 海报上传权限

海报上传权限明确为：

- 学生可以上传。
- 老师可以上传。
- 老师决定最终是否发布。

### 9.3 老师最终控制权

老师在项目结束阶段具有最终控制权：

- 选择最终海报。
- 决定是否发布。
- 确认项目 completed。

这保证：

- 学生可以参与素材准备。
- 公开展示质量由老师把关。
- 项目归档由负责老师最终确认。

## 10. 状态栏设计细节

用户最终确认：学生端还是加状态栏。

教师端也可以有状态汇总，但教师端重点是项目卡片和二级页面胶囊切换。

### 10.1 学生端状态栏

学生端状态栏建议显示：

- 项目状态：No project / Active / Pending exit / Completed。
- 作品状态：Not submitted / Submitted / Locked。
- 海报状态：Not uploaded / Candidate uploaded / Selected / Published。
- 退出状态：No request / Pending / Rejected / Approved。

状态栏不需要很大。

它可以是一行横向状态 chip，也可以是四个小状态块。

### 10.2 教师端项目卡片状态

教师首页项目卡片应显示：

- 成员数。
- 退出申请数量。
- closure 是否完成。
- 海报是否已发布。
- completed 水印。

### 10.3 教师端二级页面状态

教师二级页面顶部可显示项目级状态条：

- Team members count。
- Pending exits。
- Work submitted。
- Poster status。
- Closure status。

但不要让它喧宾夺主。

主要操作仍然由 `Team Members` 和 `Project Closure` 两个胶囊板块承担。

## 11. 推荐的信息架构

### 11.1 Teacher Workspace

```text
Teacher Workspace

[Status / summary area, optional and compact]

[Project Cards]
  Project A
    members count
    pending exits
    closure status
    Manage Project

  Project B
    members count
    pending exits
    closure status
    Manage Project

  Project C
    completed watermark if completed
    Manage Project
```

点击 `Manage Project`：

```text
Project Workspace Detail

[Project header]
[Small project status bar]

[Capsule tabs]
Team Members | Project Closure

Team Members:
  dynamic student cards
  exit reasons
  approve/reject
  feedback

Project Closure:
  work upload
  poster candidates
  select final poster
  publish decision
  teacher project survey
  finalize project
```

### 11.2 Student Workspace

```text
Student Workspace

[Small status bar]

If no project:
  No active project empty state
  Browse Projects
  View My Applications

If active project:
  Project + teacher information
  Work upload
  Poster upload
  Exit request

If pending exit:
  Project + teacher information
  Work/poster read-only
  Exit request pending

If exit rejected:
  Show teacher feedback
  Allow Request Exit Again

If exit approved:
  Show approved result
  Return to no active project state

If completed:
  Read-only project archive
```

## 12. 文案建议

### 12.1 教师端

项目卡片主按钮：

```text
Manage Project
```

二级页面胶囊：

```text
Team Members
Project Closure
```

退出审核：

```text
Review Request
Approve Exit
Reject Exit
Feedback
```

项目结束：

```text
Upload Work
Upload Poster
Set as Final Poster
Publish Poster
Finalize Project
```

completed 水印：

```text
Completed
```

### 12.2 学生端

退出按钮：

```text
Request Exit
Request Exit Again
```

上传：

```text
Upload Work
Upload Poster
Replace File
```

空状态：

```text
No active project yet
Browse Projects
View My Applications
```

pending：

```text
Waiting for supervisor review
```

approved：

```text
Your exit request was approved.
```

rejected：

```text
Your exit request was rejected.
Supervisor feedback
```

## 13. 和当前旧 Vue 文件的对应关系

### 13.1 `vue/StudentWorkspaceView.vue`

可以保留作为参考的部分：

- 卡片视觉。
- `Active Projects` / `Archived Projects` 胶囊风格。
- pending overlay。
- teacher feedback alert。
- termination request dialog。
- evaluation dialog 的表单风格。

需要产品上重组的部分：

- 学生端不再需要复杂 archived evaluation 作为核心入口。
- 学生端应变成一个单页工作台。
- 加轻量状态栏。
- 加作品上传。
- 加海报上传。
- 处理 no project / pending exit / rejected / approved / completed 边界状态。

### 13.2 `vue/TeacherWorkspaceView.vue`

可以保留作为参考的部分：

- 教师端卡片视觉。
- 成员卡片样式。
- pending termination warning-card。
- Review Request 弹窗。
- Reject feedback 弹窗。
- completed watermark。
- 胶囊 tab 样式。

需要产品上重组的部分：

- Teacher Workspace 首页从成员卡片改为项目卡片。
- 成员卡片移动到项目二级页面的 `Team Members`。
- archived evaluation 不再作为首页主结构。
- 项目结束功能放入二级页面的 `Project Closure`。
- completed 水印绑定项目 completed，而不是单个成员 evaluation completed。

## 14. 后续还需要确认的问题

1. 学生上传作品后，老师是否必须审核才算有效？
2. 老师上传作品和学生上传作品是否都进入同一个候选列表？
3. 海报文件支持哪些格式？PDF、PNG、JPG 是否都允许？
4. 海报文件是否限制大小？是否沿用 10MB？
5. 学生上传海报后，是否允许自己删除或替换？
6. 老师选择 final poster 后，学生是否还能继续上传候选稿？
7. 项目 completed 后，是否允许管理员解锁修改？
8. 学生再次申请退出是否需要记录历史？
9. 老师 reject 退出申请时，feedback 是否必须填写？
10. pending exit 状态下，学生是否完全禁止修改作品和海报？
11. Project Closure 中老师问卷具体问题是什么？
12. 学生端是否还需要小组互评？本轮讨论暂时没有展开，但旧讨论中曾出现。
13. 作品上传和海报上传是否要和 showcase 联动？
14. 项目 completed 的最终判定条件是否由老师点击确认，还是系统自动判断？

## 15. 当前产品结论

当前可以暂定的产品结构：

- 保留旧 Workspace 卡片风格和交互质感。
- 教师端改为两级结构：
  - 一级是项目卡片。
  - 二级是项目详情工作台。
- 教师端二级页面用胶囊切换：
  - `Team Members`
  - `Project Closure`
- `Team Members` 中按真实成员数量显示学生卡片，处理退出申请、退出理由、approve/reject、feedback。
- `Project Closure` 中处理作品上传、海报上传、老师问卷、最终发布、最终 completed。
- 学生端保持单页：
  - 轻量状态栏。
  - 项目信息和老师基本信息。
  - 作品上传。
  - 海报上传。
  - 退出申请。
- 学生和老师都能上传海报。
- 老师决定最终海报是否发布。
- 项目只有彻底完成后，教师端项目卡片才显示 completed 花纹。
- 学生没有项目、退出 pending、退出被拒后再次申请、退出成功、项目 completed 这些边界状态都需要在产品上明确处理。
