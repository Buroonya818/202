# Phase 2 任务表 - Workspace 重组与项目收尾

> 状态：**已按用户确认整理，Phase 3 可按本文执行**
> 相关视图：
> - `frontend/cpt202-frontend/src/views/StudentWorkspaceView.vue`
> - `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue`
> - `vue/StudentWorkspaceView.vue`（旧版 UI 参考）
> - `vue/TeacherWorkspaceView.vue`（旧版 UI 参考）

---

## 1. 你需要确认的决策 (Blueprint Decisions)

### ❓ Q1：Workspace 项目收尾数据模型如何处理？

背景：当前 `Project` 已有 `posterUrl` 和 `finalOutcomePdf`，但用户要求“学生和老师都能上传海报，老师决定最后是否发布”。这意味着系统要区分候选文件、最终文件、上传人、发布状态。单字段无法完整表达这些信息。

- [x] ✅ 方案 A（推荐）：新增 `project_artifact` 和 `project_closure` 数据结构
- [ ] ❌ 方案 B：只复用 `project.posterUrl`、`project.finalOutcomePdf`、`project.status` 做极简版本：___________

推荐方案 A 的初步契约：

```text
project_artifact:
  artifactId
  projectCode
  artifactType: WORK | POSTER
  fileUrl
  originalFilename
  uploadedByAccountId
  uploadedByRole: STUDENT | TEACHER
  status: CANDIDATE | SELECTED | PUBLISHED | REJECTED
  createdAt
  updatedAt

project_closure:
  projectCode
  finalWorkArtifactId
  finalPosterArtifactId
  posterPublishDecision
  posterPublished
  teacherSurvey
  closureStatus: OPEN | EVALUATION_OPEN | COMPLETED
  finalizedAt
  finalizedByAccountId
```

### ❓ Q2：API 契约是否按 Workspace 项目语义新增？

背景：当前已有退出申请 API，但作品上传、海报候选、发布决策、项目 completed 还没有 API。建议新增 Workspace 语义 API，而不是把它们塞进 application 或 dashboard API。

建议 API：

```text
GET  /api/flow/student/workspace
  继续使用，但扩展学生状态栏、老师信息、作品/海报状态、completed 信息

GET  /api/flow/teacher/workspace
  改为或扩展为教师项目卡片列表，而不是只返回 activeMembers 平铺列表

GET  /api/flow/teacher/workspace/projects/{projectCode}
  获取单个项目二级页数据：project header、status bar、teamMembers、closure

POST /api/flow/student/workspace/projects/{projectCode}/artifacts
  multipart 上传学生作品或海报候选

POST /api/flow/teacher/workspace/projects/{projectCode}/artifacts
  multipart 上传老师作品或海报候选

POST /api/flow/teacher/workspace/projects/{projectCode}/artifacts/{artifactId}/final
  老师选择最终作品或最终海报

POST /api/flow/teacher/workspace/projects/{projectCode}/poster-publication
  老师决定海报是否发布

POST /api/flow/teacher/workspace/projects/{projectCode}/closure-survey
  老师提交项目收尾阶段的可选系统反馈问卷

POST /api/flow/teacher/workspace/projects/{projectCode}/finalize
  老师锁定作品/海报/发布决策，并打开“已关闭待评估”阶段；不是直接 completed

POST /api/flow/student/workspace/projects/{projectCode}/evaluation
  学生提交项目结束评价：教师评分 + 文字评估必填，学生问卷选填

POST /api/flow/teacher/workspace/projects/{projectCode}/members/{memberId}/evaluation
  老师提交项目结束评价：学习建议必填，老师系统反馈问卷选填
```

- [x] ✅ 批准上述 API 方向(这里你自己最好多做一些准备，仔细确认可以这么修改，避免对已有功能产生影响)
- [ ] ❌ 修改意见：___________

现有退出 API 保留：

```text
POST /api/flow/student/members/{memberId}/termination-request
POST /api/flow/teacher/members/{memberId}/termination-decision
```

### ❓ Q3：教师端信息架构是否改为两级结构？

一句话流程：

教师先在 Workspace 首页看到项目卡片，再点击 `Manage Project` 进入单个项目的二级工作台，在 `Team Members` 和 `Project Closure` 两个胶囊板块之间切换。

展开说明：

1. 老师进入 `/teacher/workspace`。
2. 页面不再默认平铺所有学生成员卡片。
3. 页面显示老师名下真实项目卡片，数量由真实数据决定。
4. 每个项目卡片主体只展示项目名和当前成员数，保持简洁；pending exit、evaluation pending、completed 只作为轻量状态标记或水印出现，避免卡片信息过载。
5. 项目卡片主按钮固定文案为 `Manage Project`。
6. 老师点击 `Manage Project` 后进入项目二级页，建议路由 `/teacher/workspace/projects/{projectCode}`。
7. 二级页顶部显示项目 header 和轻量状态条。
8. 二级页胶囊切换为：
   - `Team Members`
   - `Project Closure`
9. `Team Members` 展示该项目真实成员卡片，数量不固定。
10. `Project Closure` 展示项目作品、海报、可选系统反馈问卷、最终发布和打开评价阶段。

- [x] ✅ 批准教师端两级结构
- [ ] ❌ 修改意见：___________

### ❓ Q4：学生端是否保持单页，并加入轻量状态栏？

一句话流程：

学生端不做二级页面，只在 `/student/workspace` 一个页面中完成项目查看、老师信息、作品/海报上传、退出申请；顶部加轻量状态栏。

展开说明：

1. 学生进入 `/student/workspace`。
2. 如果没有 active project，显示空状态和行动入口。
3. 如果有 active project，显示轻量状态栏。
4. 状态栏只显示关键信息，不做复杂 dashboard：
   - Project
   - Submission
   - Poster
   - Exit
5. 页面主体显示项目基本信息和老师基本信息。
6. 页面主体提供作品上传和海报上传。
7. 页面主体提供退出申请区域。
8. 如果项目 completed，页面变为只读归档。

- [x] ✅ 批准学生端单页 + 轻量状态栏
- [ ] ❌ 修改意见：___________

### ❓ Q5：作品和海报上传权限如何定义？

一句话流程：

学生和老师都可以上传作品/海报候选，但老师拥有最终选择权和发布权。

展开说明：

1. 学生可以上传作品文件。
2. 学生可以上传海报候选稿。
3. 老师可以上传作品文件。
4. 老师可以上传海报候选稿。
5. 所有上传都先成为项目候选材料。
6. 老师在 `Project Closure` 中选择最终作品和最终海报。
7. 老师决定最终海报是否发布。
8. 学生上传的海报不会自动公开。
9. 老师上传的海报也不会自动公开，仍需老师显式决定。
10. 项目 completed 后，作品和海报锁定为只读。

- [x] ✅ 批准上述上传与发布权限
- [ ] ❌ 修改意见：___________

### ❓ Q6：退出申请边界规则如何处理？

一句话流程：

学生可以申请退出；pending 时等待老师；被拒后可以再次申请；被批准后离开项目；没有项目时 Workspace 显示空状态。

展开说明：

1. 学生没有 active project：
   - 不显示假项目。
   - 不显示上传区。
   - 显示 `No active project yet`。
   - 提供 `Browse Projects` 和 `View My Applications`。
2. 学生有 active project：
   - 可以看到老师信息、作品上传、海报上传、退出申请。
3. 学生提交退出申请后：
   - 状态栏显示等待老师审核。
   - 退出按钮不可重复提交。
   - 显示已提交退出理由。
   - pending 期间建议禁止修改作品/海报，只允许查看。
4. 老师拒绝退出：
   - 学生继续留在项目。
   - 学生看到老师 feedback。
   - 学生可以再次点击 `Request Exit Again`。
   - MVP 只保留最近一次退出理由和最近一次老师 feedback。
5. 老师批准退出：
   - 学生不再显示原项目上传区。
   - 页面进入无 active project 状态，但可显示“退出已批准”的结果提示。
6. 项目 completed：
   - 学生只能查看最终作品和最终海报。
   - 不能再上传或申请退出。

- [x] ✅ 批准上述退出边界规则
- [ ] ❌ 修改意见：___________

### ❓ Q7：Project Completed 的判定条件是什么？

一句话流程：

项目 completed 不只是老师完成 Project Closure 材料收尾；学生和老师的必填评价也必须完成，评价环节本身就是 completed 边界的一部分。

建议 MVP completed 条件：

1. 没有未处理的退出申请。
2. 至少存在最终作品。
3. 老师已选择最终海报，或明确选择不发布海报。
4. 老师锁定 Project Closure 材料并打开评价阶段。
5. 系统将项目进入 `EVALUATION_OPEN` / 已关闭待评估状态；此时作品、海报、发布决策锁定，只允许评价。
6. 每名仍在项目中的学生提交必填评价：教师评分 + 文字评估；学生问卷保持选填。
7. 老师提交必填评价：学习建议；老师系统反馈问卷保持选填。
8. 所有必填评价完成后，系统才将项目标记为 completed。
9. 教师端项目卡片显示 completed 水印。
10. 学生端 Workspace 进入只读归档状态，评价表只读并显示成功完成水印。

- [x] ✅ 批准上述 completed 判定
- [ ] ❌ 修改意见：___________

### ❓ Q8：旧版 UI 风格是否作为硬性约束保留？

背景：用户明确喜欢旧版 Workspace 卡片设计和 UI 交互。本轮不是重做视觉风格，而是在保留风格的基础上重组结构。

必须保留的 UI 方向：

- 卡片式项目/成员展示。
- 胶囊切换。
- pending termination 视觉强调。
- completed 水印 / 花纹。
- 老师端成员卡片的 pending review 交互。
- 退出理由查看和 reject feedback 交互。

- [x] ✅ 批准旧版 UI 风格作为实现约束 （有些组件，甚至能直接复用）
- [ ] ❌ 修改意见：___________

### ❓ Q9：项目结束评价是否纳入本次 MVP？

背景：用户确认评价环节也应作为项目完成边界，用来督促学生和老师完成项目结束后的必要反馈。本次 MVP 纳入学生/老师项目结束评价；真正的成员间小组互评矩阵不纳入本次范围，除非后续另开任务。

- [x] ✅ 纳入本次 MVP：学生/老师项目结束评价必须实现，并作为 completed 前置条件
- [ ] ❌ 暂不纳入本次 MVP：先实现作品/海报/退出/老师问卷/项目 completed，项目结束评价留到后续：___________

**用户故事：** 作为一名用户，我希望在项目结束后评估我的体验并选择性完成反馈问卷，以便教学质量和系统能不断提升。
- **验收标准：**
  - 场景 1：学生必填和选填字段。假如（GIVEN）项目的状态为“已关闭待评估”，当（WHEN）学生提交评估表格，那么（THEN）系统必须验证“教师评分”和“文字评估”字段均被强制填写，而问卷（涵盖特定的主管评估和系统综合反馈）保持选填。
  - 场景 2：教师定性反馈和选填调查。假如（GIVEN）项目状态为“已关闭待评估”，当（WHEN）教师访问评估表，那么（THEN）他们被严格要求提供“学习建议”（无数值评分），而问卷（纯粹聚焦于系统综合反馈）保持选填。
  - 场景 3：提交后UI锁定。假如（GIVEN）用户成功提交了评估，当（WHEN）他们导航回评估页，那么（THEN）表单呈现为只读状态，并带有“成功完成”的水印。


---

## 2. 流程性决策 / 权限边界确认

### 2.1 教师端主流程

1. 老师进入 `/teacher/workspace`。
2. 系统加载老师名下项目，展示为项目卡片。
3. 如果项目有 pending exit，项目卡片展示 action required。
4. 老师点击 `Manage Project`。
5. 进入项目二级页。
6. 默认进入 `Team Members`。
7. 老师可以切换到 `Project Closure`。
8. 在 `Team Members` 中处理学生退出申请。
9. 在 `Project Closure` 中上传作品/海报、选择最终作品/海报、决定发布、填写可选系统反馈问卷。
10. 老师点击 `Finalize / Open Evaluation` 后，项目进入已关闭待评估状态，作品和海报锁定。
11. 老师在评价阶段为项目成员提交必填学习建议；学生也需要提交必填评价。
12. 所有必填评价完成后，项目回到首页显示 completed 水印。

### 2.2 学生端主流程

1. 学生进入 `/student/workspace`。
2. 系统判断是否有 active project。
3. 没有项目：显示空状态与行动入口。
4. 有项目：显示状态栏、项目信息、老师信息、作品上传、海报上传、退出申请。
5. 学生可上传作品或海报候选。
6. 学生可提交退出申请。
7. pending exit 时，学生等待老师审核，不能重复提交退出申请。
8. 退出被拒后，学生可以再次申请。
9. 退出被批准后，学生不再操作原项目。
10. 项目进入已关闭待评估后，学生只读查看最终作品/海报，并提交必填评价。
11. 项目 completed 后，学生只读查看最终作品/海报和自己的评价结果。

### 2.3 权限边界

学生：

- 可以查看自己的 active/completed project workspace。
- 可以上传作品候选。
- 可以上传海报候选。
- 可以申请退出项目。
- pending exit 时不能重复申请退出。
- pending exit 时是否允许修改作品/海报：按 Q6，推荐不允许。
- 项目进入已关闭待评估后，必须提交教师评分和文字评估。
- 不能选择最终海报。
- 不能决定海报发布。
- 不能 finalize project。

老师：

- 可以查看自己名下项目卡片。
- 可以进入自己项目的 `Manage Project`。
- 可以查看项目成员。
- 可以 approve/reject 自己项目成员的退出申请。
- reject 时必须填写 feedback。
- 可以上传作品/海报候选。
- 可以选择最终作品/最终海报。
- 可以决定海报是否发布。
- 可以填写可选系统反馈问卷。
- 可以锁定 Project Closure 并打开评价阶段。
- 项目进入已关闭待评估后，必须为每个 active 成员提交学习建议。

管理员：

- 本次 MVP 默认不新增管理员页面。
- 如果后续要求管理员审核 showcase 发布或解锁 completed 项目，需要新任务补充。

系统：

- 负责返回学生/教师 Workspace DTO。
- 负责保存上传文件并生成访问 URL。
- 负责记录上传人、上传角色、上传时间。
- 负责校验学生/老师是否属于该项目。
- 负责校验 completed 条件。
- 负责在 project completed 后锁定上传和退出操作。
- 负责在所有必填评价完成后把项目从已关闭待评估推进到 completed。

---

## 3. 任务执行表 (Construction Roadmap)

| # | 任务 | 依赖 | 状态 | 备注 |
|---|------|------|------|------|
| T1 | 后端：建立 Workspace 收尾数据模型 | Q1 | `[ ]` | 推荐 `project_artifact` + `project_closure` |
| T2 | 后端：扩展学生 Workspace DTO | Q2, Q4, Q6 | `[ ]` | 状态栏、老师信息、作品/海报、退出边界 |
| T3 | 后端：重构/扩展教师 Workspace DTO | Q2, Q3 | `[ ]` | 首页项目卡片 + 二级页详情 |
| T4 | 后端：新增学生/老师上传作品与海报 API | T1, Q5 | `[ ]` | multipart，限制格式/大小需按确认实现 |
| T5 | 后端：新增老师选择最终作品/海报、发布决策、可选系统反馈、打开评价阶段 API | T1, Q5, Q7 | `[ ]` | Project Closure 只进入已关闭待评估，不直接 completed |
| T6 | 前端：教师 Workspace 首页改为项目卡片 | T3, Q3, Q8 | `[ ]` | 主按钮 `Manage Project` |
| T7 | 前端：新增教师项目二级页 | T3, T5, Q3, Q8 | `[ ]` | `Team Members` / `Project Closure` 胶囊 |
| T8 | 前端：教师二级页 Team Members 保留旧成员卡片交互 | T7, Q6, Q8 | `[ ]` | 退出理由、approve/reject、feedback |
| T9 | 前端：教师二级页 Project Closure | T4, T5, Q5, Q7 | `[ ]` | 作品/海报/发布/可选系统反馈/打开评价阶段 |
| T10 | 前端：学生 Workspace 单页重组 | T2, T4, Q4, Q6, Q8 | `[ ]` | 状态栏、老师信息、上传、退出 |
| T11 | 前端：处理学生边界状态 | T10, Q6, Q7 | `[ ]` | no project / pending / rejected / approved / completed |
| T12 | 后端/前端：项目结束评价 | Q9 | `[ ]` | 学生教师评分+文字评估必填；老师学习建议必填；问卷选填；不做成员间小组互评矩阵 |
| T13 | 验证：PowerShell API 冒烟测试 | T1-T5 | `[ ]` | Phase 4 必须有 PASS 日志 |
| T14 | 验证：前端 build 和基础路由检查 | T6-T11 | `[ ]` | `npm.cmd run build` |

---

## 4. MVP 范围与验收标准 (Acceptance Criteria)

- [ ] 教师 `/teacher/workspace` 显示真实项目卡片，而不是直接平铺所有成员。
- [ ] 教师项目卡片数量根据真实项目数量生成，不写死。
- [ ] 教师项目卡片主按钮为 `Manage Project`。
- [ ] 点击 `Manage Project` 能进入项目二级页。
- [ ] 项目二级页包含 `Team Members` 和 `Project Closure` 胶囊切换。
- [ ] `Team Members` 根据真实成员数量显示学生卡片。
- [ ] pending termination 成员卡片保留旧版 warning/pending 交互。
- [ ] 老师能查看退出理由，approve 或 reject。
- [ ] 老师 reject 退出申请时必须填写 feedback。
- [ ] 学生端 `/student/workspace` 是单页结构。
- [ ] 学生端显示轻量状态栏。
- [ ] 学生端无 active project 时显示空状态和行动入口。
- [ ] 学生端显示项目与老师基本信息。
- [ ] 学生可以上传作品候选。
- [ ] 学生可以上传海报候选。
- [ ] 老师可以上传作品候选。
- [ ] 老师可以上传海报候选。
- [ ] 老师可以选择最终海报。
- [ ] 老师可以决定海报是否发布。
- [ ] 老师可以提交可选系统反馈问卷。
- [ ] 老师可以在满足 Project Closure 条件后打开“已关闭待评估”阶段。
- [ ] 已关闭待评估阶段会锁定作品、海报、发布决策和退出申请。
- [ ] 学生必须提交教师评分和文字评估；学生问卷选填。
- [ ] 老师必须为项目成员提交学习建议；老师系统反馈问卷选填。
- [ ] 所有必填评价完成后，项目才变为 completed。
- [ ] 项目 completed 后，教师端项目卡片显示 completed 水印。
- [ ] 项目 completed 后，学生端变为只读归档状态。
- [ ] 评价提交后，评价表锁定为只读并显示成功完成水印。
- [ ] 退出被拒后，学生可以再次申请。
- [ ] 退出被批准后，学生不再看到原项目可操作上传区。
- [ ] Phase 4 必须提供 PowerShell 冒烟测试 PASS 记录。
- [ ] 前端 build 必须通过。

---

## 5. 不在本次范围

- [ ] 不把 `workflow/SecondRoundCollectionFlow/*` 作为本次 Workspace redesign 的需求来源。
- [ ] 不删除根目录 `vue/StudentWorkspaceView.vue` 或 `vue/TeacherWorkspaceView.vue`，它们是旧 UI 参考。
- [ ] 不把根目录 `vue/` 下的旧 Workspace 文件配置成路由目标；它们只能作为参考，真正路由必须指向 `frontend/cpt202-frontend/src/router/index.js` 中 active app 的 `src/views/...` 文件。
- [ ] 不删除 active Workspace 文件，除非 Phase 5 集成后另行确认。
- [ ] 不重构无关 dashboard、hall、offer、profile、settings、support 页面。
- [ ] 不改变普通申请、面试、offer、征集志愿主流程。
- [ ] 不新增管理员页面，除非后续另开任务。
- [ ] 不做 400 字项目总结字段。
- [ ] 本次只做项目结束评价和选填问卷，不做成员间小组互评矩阵。

---

## 6. Phase 3 启动门槛

开发 AI 进入代码实现前，必须确认本文件中 Q1-Q9 的选项已经由人类手动勾选为 `[x]`。

如果未勾选，即使用户口头说“开始开发”，开发 AI 也应停止并提示：

```text
phase2_tasks.md 中的决策项尚未勾选，请先审阅并勾选后再进入 Phase 3。
```
