# 开发AI任务单

## 0. 任务信息
- 任务名：Teacher Frontend Restructure
- 所属模块：教师端导航 / Applications / 项目详情页 QV / Profile & Settings
- 所属流程：教师进入工作台 -> 处理申请 -> 查看候选人 -> 查看项目详情
- 类型：逻辑补全 / 流程修正 / 小需求变更
- 优先级：P1
- 相关角色：Teacher / Student / Admin
- 测试账号 / 样例身份：`TODO_CONFIRM`
- 相关页面 / 路由：
  - `/teacher/applications`
  - `/teacher/projects`
  - `/teacher/settings`
  - `/teacher/workspace`
  - `/teacher/showcase`
  - `/teacher/projects/:projectCode`
- 相关接口：
  - `GET /api/flow/teacher/dashboard`
  - `POST /api/flow/teacher/projects`
  - `POST /api/flow/teacher/schedule`
  - `POST /api/flow/teacher/offers`
  - `POST /api/flow/teacher/projects/{projectCode}/second-round-request`
  - `GET /api/flow/showcase`
  - `GET /api/flow/student/projects/{projectCode}`
  - `GET /api/flow/student/projects/{projectCode}/questions`
  - `POST /api/flow/student/projects/{projectCode}/questions`
  - `GET /auth/me`
  - `POST /auth/profile`

## 1. 一句话任务目标
- 在尽量不改后端和既有业务逻辑的前提下，重组教师端导航与 `Applications` 页面层级，并补齐候选人简历页和项目详情页的角色化展示。

## 2. 当前问题
- 触发场景：
  - 教师进入工作台后使用侧边栏。
  - 教师在 `Applications` 中发布项目、安排面试、查看候选人。
  - 教师从项目列表跳转到项目详情页。
- 触发角色 / 账号：
  - 教师账号
  - 学生账号
- 当前操作步骤：
  1. 教师进入教师端首页并查看侧边栏。
  2. 教师进入 `/teacher/applications`，尝试发布项目、安排面试、查看候选人档案。
  3. 教师进入项目详情页，查看底部 QV 区域。
- 当前实际表现：
  - 教师侧边栏中 `Settings` 同时承担 Profile 与语言设置，`Project Hall` 语义也与需求不一致。
  - `Applications` 把发布项目、面试安排、候选人档案都做成了同页嵌套内容，不是独立二级页。
  - 候选人简历通过新标签页打开，不能在当前页面右侧直接浏览。
  - 候选人页缺少 `Reject` 按钮，按钮顺序也不符合要求。
  - 旧 `Project Hall` 独立存在，但用户希望把它的核心信息并入 `Applications`。
  - 教师进入项目详情页时，QV 被整体隐藏。
- 明确不符合预期的点：
  - 侧边栏命名和学生端不一致。
  - 页面层级不清晰，无法深链直达发布项目、面试、候选人页。
  - 查看简历的交互方式错误。
  - 项目详情页没有完成教师/学生角色区分。
- 当前影响：
  - 教师端信息架构混乱，页面语义和操作路径不清晰。
  - 教师查看候选人简历的体验错误。
  - 旧 `Project Hall` 与 `Applications` 职责重叠。
  - QV 需求无法按角色落地。
- 已知相关文件：
  - 前端：
    - `frontend/cpt202-frontend/src/router/index.js`
    - `frontend/cpt202-frontend/src/views/teacher/TeacherDashboard.vue`
    - `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`
    - `frontend/cpt202-frontend/src/views/TeacherProjectsView.vue`
    - `frontend/cpt202-frontend/src/views/TeacherSettingsView.vue`
    - `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue`
    - `frontend/cpt202-frontend/src/views/SharedShowcaseView.vue`
    - `frontend/cpt202-frontend/src/views/StudentProjectDetailView.vue`
  - 后端：
    - `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`
    - `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
    - `backend/src/main/java/com/cpt202/backend/dto/flow/TeacherDashboardResponse.java`
    - `backend/src/main/java/com/cpt202/backend/dto/flow/ProjectQuestionResponse.java`
    - `backend/src/main/java/com/cpt202/backend/entity/ProjectQuestion.java`

## 3. 最终要实现的结果
- 用户侧结果：
  - 学生端 QV 仍然只负责提问，不因本轮教师端重组而被破坏。
- 教师侧结果：
  - 侧边栏包含 `Browse Projects`、`Past Showcase`、`Profile`、`Settings`。
  - `Profile` 和 `Settings` 拆成两个入口。
  - `Applications` 成为教师处理项目申请的主入口。
  - 当教师切到某个具体项目时，在 `Applications` 顶部能看到：
    - `Capacity`
    - `Current Members`
    - `Offers Issued / Offer Limit`
    - 二轮征集开关或状态区
  - `Publish Project`、`Interview`、`Candidate Profile` 都是独立二级页。
  - 候选人页右侧直接预览 PDF；没有 PDF 时显示“没有查找到学生的简历”。
  - 候选人页右上角按钮顺序固定为 `Interview`、`Reject`、`Offer`。
  - 教师进入项目详情页时，能看到 QV 区域，且不再显示“提问”入口。
- 管理员侧结果：
  - 管理员页面本轮不改。
  - 现有 `secondRoundEnabled` 策略继续决定教师能否开启二轮征集。
- 系统侧结果：
  - 前端页面结构完成重组，尽量复用现有接口和既有业务逻辑。
  - 若 `TODO_CONFIRM` 未放开，则本轮不伪造教师端 `Browse Projects` 真数据能力，也不伪造教师端 QV 提交回答能力。
- 改完后什么情况算完成：
  - 除 `TODO_CONFIRM` 挂起项外，教师端页面结构调整完成，且不破坏现有主流程。

## 4. 确认过的业务规则
这里只写用户已经明确说过、开发 AI 必须遵守的规则。

- 规则 1：教师端当前 `Settings` 要改名为 `Profile`。
- 规则 2：语言切换要拆成独立 `Settings`，与学生端保持一致。
- 规则 3：教师端侧边栏要新增 `Browse Projects` 和 `Past Showcase`。
- 规则 4：教师端旧 `Project Hall` 不再作为老师项目管理页保留；它现有的项目状态与二轮控制能力要并入 `Applications`。
- 规则 5：`Publish Project`、`Interview`、`Candidate Profile` 都要改成独立二级页，不继续做同页板块切换。
- 规则 6：候选人页必须在当前页面右侧内嵌 PDF；如果没有 PDF，显示“没有查找到学生的简历”。
- 规则 7：候选人页按钮文案保持英文风格，顺序固定为 `Interview`、`Reject`、`Offer`。
- 规则 8：`Workspace` 本轮不改。
- 规则 9：教师问卷调查、本轮完成度逻辑、本轮反馈逻辑都不做。
- 规则 10：项目详情页底部保留 QV；学生端只能提问，教师端只能回答。
- 规则 11：本轮尽量只做前端页面调整，不默认改后端和既有主流程。
- 规则 12：旧 `/teacher/projects` 路由不再保留原页面，而是跳转到 `Applications`。
- 规则 13：如果旧入口本身带有具体项目语义，应尽量直接落到对应项目的 `Applications` 视图，而不是全局 `All Applications`。

## 5. 倾向实现方式
这里只写用户口述中提到的“可能怎么改”或当前代码下最稳妥的落地方式。
这一部分是实现提示，不等于强制业务规则。

- 可能的前端处理方式：
  - 在教师壳层中调整侧边栏信息架构，把 `Profile`、`Settings`、`Browse Projects`、`Past Showcase` 补齐。
  - 将当前 `TeacherApplicationsView.vue` 里的发布项目、面试安排、候选人档案拆成独立二级路由页面。
  - 将当前 `TeacherProjectsView.vue` 里的项目状态块和二轮控制迁移到 `Applications` 的项目级视图。
  - 将当前 `TeacherSettingsView.vue` 拆分为两个路由页面，继续共用 `GET /auth/me` 与 `POST /auth/profile`。
  - 将候选人简历由 `window.open` 改成当前页面内的 `iframe`、`object` 或等价嵌入方案，并保证内部滚动。
  - 将 `StudentProjectDetailView.vue` 改成按角色渲染不同的 QV 交互区。
- 可能的后端处理方式：
  - 默认不改后端。
  - 若后续明确批准 `TODO_CONFIRM 1`，允许补一个教师可访问的开放项目只读接口，或放宽现有只读接口权限。
  - 若后续明确批准 `TODO_CONFIRM 2`，允许补一个教师回答 QV 的最小接口。
- 可能涉及的状态变化：
  - 本轮不新增申请状态，不新增数据库字段。
  - 二轮控制继续复用现有 `secondRoundEnabled` 与项目请求状态。
  - QV 若只做角色显示，则仅调整页面行为，不改变数据结构。
- 如果和现有代码冲突，优先保证第 4 节的业务规则：
  - 不允许为了页面重组而顺手改写现有申请主流程。

## 6. 流程 / 状态要求

- 状态字段：
  - `route`
  - `selectedProjectCode`
  - `application.status`
  - `policy.secondRoundEnabled`
  - `project_question.answer`
- 允许状态值：
  - 申请状态继续使用现有状态枚举
  - 二轮控制继续使用现有策略字段和项目请求字段
- 初始状态：
  - 教师进入 `/teacher/applications` 时，默认处于申请列表视图

### 6.1 允许流转
- `/teacher/applications -> /teacher/applications/publish`：教师点击 `Publish Project`
- `/teacher/applications -> /teacher/applications/interview`：教师点击 `Interview`
- `/teacher/applications -> /teacher/applications/candidates/:applicationId`：教师点击候选人 `Profile`
- `/teacher/projects -> /teacher/applications`：旧入口统一跳转到教师申请中心
- `/teacher/projects?projectCode=XXX -> /teacher/applications?projectCode=XXX`：旧入口若具备项目标识，应直接落到对应项目申请视图
- 具体项目视图 -> 显示项目状态块：教师选中某个具体项目
- 学生端项目详情 -> 提交问题：学生使用现有 QV 提问能力

### 6.2 禁止流转
- `/teacher/applications -/-> 同页 publish 板块`：本轮不再保留原有同页嵌套发布项目入口
- `/teacher/applications -/-> 同页 interview 板块`：本轮不再保留原有同页嵌套面试入口
- `/teacher/applications -/-> 同页 candidate overlay`：本轮不再保留原有档案 overlay 入口
- 教师项目详情页 -/-> 提问表单：教师不应看到学生式“提问”交互
- 候选人页 -/-> 新标签页打开 PDF：本轮必须改为页内预览

### 6.3 前端显示限制
- 哪些状态下应该显示什么：
  - 当教师在 `Applications` 中选中具体项目时，应显示项目状态块和二轮控制。
  - 当教师在 `Applications` 中停留在全量申请视图时，可以不显示项目级状态块。
  - 当用户通过旧 `Project Hall` 相关入口进入时，如果入口自带项目标识，应优先自动选中对应项目，而不是停留在 `All Applications`。
  - 当管理员未开启二轮权限时，教师端二轮操作应显示禁用态或只读提示。
  - 当候选人存在 PDF 简历时，右侧应直接显示 PDF 预览。
  - 当候选人不存在 PDF 简历时，右侧应显示“没有查找到学生的简历”。
  - 当角色是学生时，QV 显示提问能力。
  - 当角色是教师时，QV 不显示提问能力，只显示回答视角。
- 哪些状态下不应该再显示什么：
  - `Applications` 首页不应继续在同一页面里混入发布项目、面试安排、候选人 overlay 三种子视图。
  - 教师端不应继续显示旧 `Settings` 混合页语义。
  - 教师端项目详情页不应继续隐藏整个 QV。
- 哪些状态下只能看结果，不能继续操作：
  - 若 `TODO_CONFIRM 2` 未放开，教师端 QV 本轮只能看问题与已有回答，不能提交新回答。

## 7. 范围和边界

### 7.1 这次应该改
- 前端页面 / 组件：
  - `frontend/cpt202-frontend/src/router/index.js`
  - `frontend/cpt202-frontend/src/views/teacher/TeacherDashboard.vue`
  - `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`
  - `frontend/cpt202-frontend/src/views/TeacherProjectsView.vue`
  - `frontend/cpt202-frontend/src/views/TeacherSettingsView.vue`
  - `frontend/cpt202-frontend/src/views/StudentProjectDetailView.vue`
  - 如拆页需要，可新增教师二级页组件文件
- 后端接口 / service：
  - 默认不改
  - 仅当 `TODO_CONFIRM 1` 或 `TODO_CONFIRM 2` 被明确批准时，允许最小范围修改 Controller / Service
- 数据表 / 字段 / 状态：
  - 默认不改

### 7.2 这次尽量不要改
- 无关页面：
  - `Workspace`
  - 学生问卷相关页面
  - 教师问卷相关页面
  - 管理员页面
- 无关接口：
  - 非 selection flow 接口
  - 与本轮无关的工作台接口
- 无关重构：
  - 不要统一全站导航体系
  - 不要顺手重做整个教师工作台设计
  - 不要顺手重构无关 composable、store 或 service

### 7.3 本次不做
- 不做 `Workspace` 的反馈完成度改造。
- 不做教师问卷调查功能。
- 不做新的数据库表、字段、状态枚举设计。
- 不做与本轮无关的项目推荐、申请规则、管理员流程调整。

### 7.4 超出范围处理
- 如果修复过程中发现必须改动 7.1 之外的内容，是否允许继续扩 scope：不允许
- 如果不允许扩 scope，开发 AI 必须停止实现并输出：`TODO_SCOPE`
- 是否允许为了“代码更优雅”顺手做额外重构：不允许

### 7.5 契约变更许可
- 是否允许新增状态枚举：不允许
- 是否允许新增数据库字段 / migration：不允许
- 是否允许修改 API 请求或返回结构：不允许，除非 `TODO_CONFIRM 1` 或 `TODO_CONFIRM 2` 被明确批准
- 是否允许修改已有页面文案：允许，但仅限本任务相关文案

## 8. 给开发 AI 的明确任务
把任务拆成开发 AI 可以直接执行的动作。

1. 先检查并确认教师端实际生效的路由与视图文件，以 `frontend/cpt202-frontend/src/router/index.js` 当前引用为准，不要误改同名未生效文件。
2. 重构教师端侧边栏信息架构：把原 `Settings` 改为 `Profile`，新增独立 `Settings`，补 `Browse Projects` 和 `Past Showcase`。
3. 将教师端旧 `Project Hall` 的项目状态块和二轮控制迁移到 `Applications` 的项目级视图。
4. 保持 `Applications` 作为教师申请主入口，不要把 `Workspace` 的逻辑混入本轮。
5. 处理旧 `/teacher/projects` 入口：统一跳转到 `Applications`；如果存在项目标识，优先落到对应项目视图，而不是全局视图。
6. 将 `Publish Project` 拆成独立二级页，并尽量复用现有表单和 `POST /api/flow/teacher/projects`。
7. 将 `Interview` 拆成独立二级页，并尽量复用现有排期逻辑和 `POST /api/flow/teacher/schedule`。
8. 将候选人档案拆成独立二级页，不再使用原 overlay 方案。
9. 将候选人简历展示改为页内右侧嵌入 PDF；若无 PDF，显示“没有查找到学生的简历”。
10. 调整候选人页右上角按钮顺序为 `Interview`、`Reject`、`Offer`，尽量复用现有动作逻辑，不改后端主流程。
11. 调整项目详情页 QV 的角色显示：学生保留提问能力；教师不显示提问入口。
12. 如果 `TODO_CONFIRM 2` 未被放开，不要伪造教师回答提交能力；只能做到角色化展示和已有回答显示。
13. 如果 `TODO_CONFIRM 1` 未被放开，不要伪造教师端开放项目真数据；必须显式保留该项为待确认能力缺口。
14. 严格控制改动范围，只修改第 7.1 节允许改动的最小文件集合，不要顺手重构无关模块。

## 9. 验收标准
- [ ] 教师端侧边栏最终包含 `Browse Projects`、`Past Showcase`、`Profile`、`Settings`
- [ ] 教师端不再只有一个混合 `Settings` 页
- [ ] 教师端旧 `Project Hall` 的项目状态展示和二轮控制并入 `Applications`
- [ ] 旧 `/teacher/projects` 入口统一跳转到 `Applications`
- [ ] 旧入口若具备项目标识，会优先落到对应项目申请视图，而不是全局 `All Applications`
- [ ] `Publish Project` 成为独立二级页
- [ ] `Interview` 成为独立二级页
- [ ] 候选人档案成为独立二级页，而不是 overlay
- [ ] 候选人页有 PDF 时，右侧直接内嵌预览并可在区域内滚动
- [ ] 候选人页没有 PDF 时，显示“没有查找到学生的简历”
- [ ] 候选人页右上角按钮顺序为 `Interview`、`Reject`、`Offer`
- [ ] 学生端项目详情页仍然可以提问
- [ ] 教师端项目详情页不再显示学生式提问入口
- [ ] `Workspace` 本轮没有被顺手修改
- [ ] 未经明确批准，不新增数据库字段、不新增状态枚举、不改后端主流程
- [ ] 对于 `Browse Projects` 真数据和教师 QV 提交回答能力，若未获批准，不会被假装实现

## 9.1 必须回归的旧行为
- [ ] 旧行为 1：教师端现有发布项目接口仍可正常使用
- [ ] 旧行为 2：教师端现有面试安排接口仍可正常使用
- [ ] 旧行为 3：学生端现有 QV 提问能力不被破坏

## 10. 测试场景
- 场景 1：教师进入工作台后，逐个点击 `Applications`、`Browse Projects`、`Past Showcase`、`Profile`、`Settings`，确认导航结构符合新信息架构。
- 场景 2：教师通过旧 `/teacher/projects` 或旧 `Project Hall` 相关入口进入，确认页面会跳到 `Applications`；如果入口带有项目标识，确认自动落到对应项目视图。
- 场景 3：教师从 `Applications` 进入 `Publish Project` 与 `Interview` 二级页，确认不再依赖同页嵌套状态。
- 场景 4：教师进入候选人页，分别测试“有 PDF 简历”和“无 PDF 简历”两种情况，确认右侧展示正确，按钮顺序正确。
- 场景 5：学生与教师分别进入同一个项目详情页，确认学生仍能提问，教师不再看到提问入口；若已有回答，教师能看到回答视图。

## 11. 不确定项
这里不允许假装确定，拿不准就写 `TODO_CONFIRM`。

- `TODO_CONFIRM 1`：教师端 `Browse Projects` 本轮是否允许新增或放宽只读接口，以支持真实开放项目浏览。（这里功能和学生端保持一致就行，只是跳转详情界面的时候，只能回答，不能提问）
- `TODO_CONFIRM 2`：教师端 QV 本轮是否允许新增“教师回答”接口，以支持真正的“只回答”能力。（这里只允许回答，不能提问）

## 12. 开发 AI 交付格式
- 实际修改文件：
- 实际读取但未修改的关键文件：
- 已运行测试：
- 未运行测试及原因：
- 残余风险：
- 未解决的 `TODO_CONFIRM`：
- 未解决的 `TODO_SCOPE`：
