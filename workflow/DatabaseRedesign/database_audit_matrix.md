# 数据库审计矩阵（产品可读版）

更新日期：2026-05-03

本文用于后续数据库大规模调整前的讨论。它不是开发任务卡，也不是删表清单。它的目标是把当前数据库从“代码黑盒”翻译成产品视角：每张表到底在业务里代表什么，为什么存在，哪里可能冗余，下一步需要人来确认什么。

用户在 2026-05-03 追加了一个重要边界：**Workspace 相关数据库暂时不动，Past Showcase / Showcase 相关数据库也暂时不动**。原因是这两部分业务逻辑后续可能会调整，现在提前改数据库容易改错方向。本文会继续记录它们的现状，但不把它们列入当前数据库删改候选。

## 0. 阅读方式

你可以先不看字段名，只看每张表的三句话：

1. 它在产品里代表什么。
2. 如果删掉或合并，会影响哪个用户流程。
3. 它是否值得进入下一轮“保留 / 简化 / 删除 / 合并”讨论。

本文里的“当前行数”来自本地 H2 数据库 `backend/data/appdb` 在 2026-05-03 的只读查询。行数只能说明当前演示快照，不代表业务一定不用。很多流程表现在是 0 行，是因为 seed 或本地运行状态没有走到那一步，不能直接按 0 行删除。

最推荐的阅读顺序：

1. 先看“0.1 一页看懂版”，知道哪些表现在能讨论，哪些表先冻结。
2. 再看每个分组的表格，只读“人话解释”和“下一步确认”。
3. 最后再看“本轮推荐讨论范围”，决定下一次要审哪块。

### 0.1 一页看懂版

#### A. 本轮先不动，只记录现状

| 冻结区域 | 涉及表/字段 | 为什么先不动 |
| --- | --- | --- |
| Workspace / 结项 / 评价 | `PROJECT_MEMBER`, `PROJECT_CLOSURE`, `PROJECT_ARTIFACT`, `EVALUATION` | Workspace 业务逻辑后续可能调整，现在改表容易把临时设计固化。 |
| Past Showcase / Showcase | `PROJECT_LIKE`, `PROJECT.likes_count`, `PROJECT.poster_url`, `PROJECT.final_outcome_pdf`, `PROJECT_CLOSURE` 里的 poster 发布字段 | Showcase 展示规则后续可能变化，现在不决定是自动展示、人工精选，还是未来新建 Showcase 表。 |

这两块当前只做记录，不做删表、拆表、字段迁移建议。

#### B. 本轮比较适合先讨论

| 优先级 | 业务对象   | 对应表                           | 为什么适合先讨论                           |
| --- | ------ | ----------------------------- | ---------------------------------- |
| 高   | 特殊申请   | `SPECIAL_PROJECT_REQUEST`     | 它是例外流程，不是主线申请；如果产品上不保留，可以成为独立清理主题。 |
| 高   | 疑似多余的 Support 帖子 | `QA_POST` | 用户已确认正式 Q&A 只有详情页问答；`QA_POST` 对应独立 `/student/support`、`/teacher/support` 页面。 |
| 中   | 项目收藏   | `FAVORITE_PROJECT`            | 功能轻，表也简单，适合做低风险“保留/删除”判断。          |
| 中   | 紧急通知   | `EMERGENCY_NOTICE`            | 属于 admin 增强功能，可能不是主流程必需。           |
| 中   | 账号安全问题 | `ACCOUNT` 里的安全问题/找回字段         | 不影响主业务流程，可以单独判断是否保留。               |

#### C. 底座表，暂时不作为删表对象

| 类型 | 表 | 当前判断 |
| --- | --- | --- |
| 登录与档案 | `ACCOUNT`, `STUDENT`, `TEACHER` | 保留，可审字段。 |
| 主流程 | `PROJECT`, `APPLICATION` | 保留；只讨论语义边界，不急着改结构。 |
| 全局策略 | `SYSTEM_POLICY_SETTINGS` | 保留，二轮和盲招依赖它。 |
| 审计/通知来源 | `OPERATION_LOG` | 保留但可瘦身，通知逻辑可能依赖 action type。 |

## 1. 总览

当前实际数据库共有 18 张表。

| 分组 | 表 | 产品含义 |
| --- | --- | --- |
| 身份与档案 | `ACCOUNT`, `STUDENT`, `TEACHER` | 登录账号、学生档案、教师档案 |
| 项目与申请 | `PROJECT`, `APPLICATION`, `SPECIAL_PROJECT_REQUEST`, `PROJECT_QUESTION` | 项目主体、普通/二轮申请、特殊申请、详情页公开问答 |
| Workspace 与结项 | `PROJECT_MEMBER`, `PROJECT_CLOSURE`, `PROJECT_ARTIFACT`, `EVALUATION` | 已录取成员、结项状态/成果、上传文件、评价 |
| 互动与支持 | `FAVORITE_PROJECT`, `PROJECT_LIKE`, `QA_POST` | 收藏、作品点赞、疑似多余的 Support 帖子 |
| 运营与策略 | `OPERATION_LOG`, `EMERGENCY_NOTICE`, `ACTION_RATE_LIMIT_RECORD`, `SYSTEM_POLICY_SETTINGS` | 操作日志/通知来源、公告、限流、全局开关 |

当前有几个底层事实很重要：

- 数据库由 JPA 实体驱动，`schema.sql` 为空，`ddl-auto=update` 会根据实体更新表结构。
- 启动时 `app.seed.reset-on-startup=true`，会清一批表再重新导入 `init-data.json`。
- 目前 seed reset 没有清 `PROJECT_CLOSURE` 和 `PROJECT_ARTIFACT`，所以 Workspace/结项相关数据最容易出现“旧数据残留”。
- 现在没有 `PROJECT_OUTCOME`、`PAST_SHOWCASE` 或 `SHOWCASE_ENTRY` 表。

## 2. 保留/调整标签

下面先用讨论标签，不直接下最终结论。

| 标签 | 含义 |
| --- | --- |
| 核心保留 | 当前主流程强依赖，不能作为第一批删改对象 |
| 保留但可瘦身 | 表可能要保留，但字段、职责或兼容字段可以继续审 |
| 可合并讨论 | 业务语义可能和别的表重叠，需要产品上先定边界 |
| 可删除候选 | 可能不再需要，但必须先证明入口、API、测试、seed 都不依赖 |
| 冻结观察 | 先记录现状，不进入当前数据库改动范围 |
| 高风险暂不动 | 改动会牵动状态机、数据迁移或演示数据，先只审不改 |

## 3. 身份与档案

| 表 | 当前行数 | 人话解释 | 现在服务的业务 | 初步判断 | 冗余/疑点 | 下一步确认 |
| --- | ---: | --- | --- | --- | --- | --- |
| `ACCOUNT` | 57 | 系统登录账号。它回答“谁在登录、是什么身份、是否激活”。 | 登录、注册、权限、管理员账号、密码找回、安全问题、通知确认。 | 核心保留 | 它同时存账号安全信息、身份、语言偏好、通知确认，职责略宽但合理。 | 是否还需要安全问题找回密码？如果不要，相关字段可以审。 |
| `STUDENT` | 50 | 学生个人资料。它回答“这个学生是谁、专业年级是什么、简历和技能是什么”。 | 学生 profile、项目申请、教师查看候选人、Workspace 成员。 | 核心保留 | 简历链接和简历元数据都在这里，未来可以讨论是否拆成 Resume 表。 | 简历是否需要多版本、审核、历史记录？如果不需要，保持简单。 |
| `TEACHER` | 6 | 教师个人资料。它回答“这个老师是谁、属于哪个 department、公开什么资料”。 | 教师 profile、项目发布、项目归属、学生浏览项目。 | 核心保留 | 隐私设置是 JSON，灵活但不太强约束。 | 教师隐私设置是否只是 demo 功能？如果不是主需求，可以降低优先级。 |

产品判断：这三张是身份底座，第一轮数据库瘦身不建议动结构。可以审字段，但不应该先改表关系。

## 4. 项目与申请

| 表 | 当前行数 | 人话解释 | 现在服务的业务 | 初步判断 | 冗余/疑点 | 下一步确认 |
| --- | ---: | --- | --- | --- | --- | --- |
| `PROJECT` | 28 | 项目主体。它回答“项目是什么、谁发布、容量多少、现在是否可申请”。 | 项目大厅、教师项目、申请、二轮开放、项目详情、Showcase fallback。 | 核心保留；Showcase 字段冻结 | 里面混有项目本体字段和展示兼容字段，如 poster、likes、final outcome。 | 现在只讨论项目本体语义；poster/likes/final outcome 这类 Showcase 相关字段暂时不动。 |
| `APPLICATION` | 0 | 学生对项目的申请记录。它回答“谁申请了哪个项目、状态走到哪一步”。 | 普通申请、面试、offer、withdraw、二轮志愿、特殊批准后创建申请。 | 核心保留 | 一个表同时承载普通申请、二轮申请、特殊批准、面试/offer 状态，语义较重。 | 是否希望把二轮申请或特殊申请拆得更清楚？还是继续用一个申请表加标记？ |
| `SPECIAL_PROJECT_REQUEST` | 0 | 特殊项目申请。它回答“学生为什么要走例外流程，管理员是否批准”。 | 学生特殊申请、管理员 special request 审批。 | 可合并讨论 | 它最终可能创建 `APPLICATION`，和申请流程有连接但不是普通申请。 | 特殊申请是否仍是独立业务？如果只是历史功能，可降级或删除候选。 |
| `PROJECT_QUESTION` | 0 | 详情页公开问答。学生在课程/项目详情界面提问，项目导师回答，所有人都能看到，形成公开知识库。 | 详情页 Q&A，学生问、导师答、所有人可见。 | 正式保留 | 这是用户确认的唯一正式 Q&A 业务；未来管理员删帖/管控也应围绕具体项目下的这套问答。 | 保留这套语义；后续若清理 Q&A，应保护这张表和详情页接口，并补齐项目级管理员管控能力。 |

产品判断：`PROJECT`、`APPLICATION` 和 `PROJECT_QUESTION` 是当前明确业务的一部分。真正值得讨论的是：`APPLICATION` 是否把太多流程揉在一起、`SPECIAL_PROJECT_REQUEST` 是否还是有效业务，以及 `QA_POST` 这套支持帖是否应该删除。

## 5. Workspace 与结项

| 表 | 当前行数 | 人话解释 | 现在服务的业务 | 初步判断 | 冗余/疑点 | 下一步确认 |
| --- | ---: | --- | --- | --- | --- | --- |
| `PROJECT_MEMBER` | 0 | 已被录取并进入项目的成员关系。它回答“谁已经是哪个项目成员”。 | 学生 Workspace、教师 Workspace、退出申请、项目人数同步、评价。 | 冻结观察 | 它和 `APPLICATION.ACCEPTED` 有关联但语义不同：申请是过程，成员是结果。 | Workspace 逻辑调整前，只记录现状，不改唯一约束和成员语义。 |
| `PROJECT_CLOSURE` | 3 | 项目结项状态和当前简单成果。它回答“项目是否进入结项/评价/完成，poster 和 summary 是什么”。 | Workspace 结项、poster 发布/私有、评价解锁、项目详情/Showcase 读取成果。 | 冻结观察 | 它同时涉及 Workspace 和 Showcase，是当前最容易误改方向的表。 | 暂时不讨论 `PROJECT_OUTCOME` 迁移，也不移动 poster/summary 字段。 |
| `PROJECT_ARTIFACT` | 0 | Workspace 上传文件记录。它回答“哪个项目上传过哪个 work/poster 文件”。 | 旧 final work / artifact 兼容路径，部分 Workspace 选择最终文件逻辑。 | 冻结观察 | 当前入口弱化，但是否删除取决于未来 Workspace 是否还需要 final work/附件。 | 先不列为删除候选，等 Workspace 产品逻辑定下来再审。 |
| `EVALUATION` | 0 | 项目完成后的评价。它回答“学生是否评价老师、老师是否评价学生”。 | Workspace evaluation，匿名学生评价，教师给学生评价。 | 冻结观察 | 评价和 Workspace 完成状态有关，改动会牵动状态机。 | 暂时不讨论 completed 条件，也不调整评价表结构。 |

产品判断：这组信息要保留在审计里，但本轮不做数据库调整。尤其是 `PROJECT_CLOSURE`、`PROJECT_ARTIFACT`、未来可能的 `PROJECT_OUTCOME` 三者边界，等 Workspace 业务逻辑重新确认后再讨论。

一个更产品化的理解：

- `PROJECT`：项目本体，像“立项资料”。
- `APPLICATION`：申请过程，像“报名/面试/offer 流水”。
- `PROJECT_MEMBER`：录取后的事实，像“团队名单”。
- `PROJECT_CLOSURE`：结项流程，像“项目收尾状态”。
- `PROJECT_OUTCOME`（当前不存在）：如果未来新增，它应像“最终展示内容”。
- `PROJECT_ARTIFACT`：如果保留，它应像“上传文件历史/附件库”。

## 6. 互动与支持

| 表 | 当前行数 | 人话解释 | 现在服务的业务 | 初步判断 | 冗余/疑点 | 下一步确认 |
| --- | ---: | --- | --- | --- | --- | --- |
| `FAVORITE_PROJECT` | 0 | 学生收藏项目。 | 学生项目大厅、收藏页、dashboard 推荐/过滤。 | 保留但可确认 | 功能轻，但用户可感知；表很简单。 | 收藏功能是否仍然是必要体验？如果不是主需求，可作为低风险删除候选。 |
| `PROJECT_LIKE` | 0 | 用户给 Showcase 作品点赞。 | Past Showcase 点赞、liked only、likes 排序。 | 冻结观察 | `PROJECT.likes_count` 是计数字段，`PROJECT_LIKE` 是逐人点赞记录，两者有重复但用途不同。 | Past Showcase 业务未定前，不讨论点赞表和计数字段迁移。 |
| `QA_POST` | 3 | 另一套 Support/论坛式帖子，不绑定具体课程/项目。 | `/student/support`、`/teacher/support`、`/api/qa/posts`、当前管理员 Q&A moderation。 | 可删除候选 | 用户确认产品里只有详情页公开问答；当前 admin moderation 管的是这套脱离项目的帖子，不是“到每个具体项目下面删帖管控”。 | 下一轮可从 Support 页面入口、`/api/qa/posts` 接口、seed 里的 3 条样例和 admin 审核页开始做删除证据审计；若需要管理员管控，应迁移到 `PROJECT_QUESTION` 的项目级管理。 |

产品判断：`PROJECT_QUESTION` 才是正式 Q&A；`QA_POST` 更像多出来的一套“Support 页面帖子”。如果产品上确实不需要独立 Support 页面，那么 `QA_POST` 是比 `PROJECT_QUESTION` 更合理的清理候选。管理员 Q&A moderation 的目标语义应调整为：管理员能进入具体项目的问答列表，对该项目下的学生问题/导师回答做删除或管控。

## 7. 运营与策略

| 表 | 当前行数 | 人话解释 | 现在服务的业务 | 初步判断 | 冗余/疑点 | 下一步确认 |
| --- | ---: | --- | --- | --- | --- | --- |
| `OPERATION_LOG` | 0 | 操作日志。它回答“谁做了什么操作”。 | 管理员 operation logs、通知 read model、审计记录。 | 保留但可瘦身 | 它既是审计日志，也被通知服务读取，职责偏重。 | 通知是否长期依赖日志？如果是，要保护 action type 语义。 |
| `EMERGENCY_NOTICE` | 0 | 管理员发布的紧急通知。 | 管理员 notice 发布、学生/教师 notice 状态。 | 可合并讨论 | 这类功能可能是 admin 增强项，不一定是主流程。 | 是否保留紧急通知作为 demo 功能？ |
| `ACTION_RATE_LIMIT_RECORD` | 0 | 限流记录。它回答“某账号某动作是否太频繁”。 | 登录/申请/操作保护，防止重复提交或滥用。 | 高风险暂不动 | 表为空很正常，它是保护机制，不是业务内容。 | 哪些动作真的需要限流？可以保表，减少使用点。 |
| `SYSTEM_POLICY_SETTINGS` | 1 | 全局策略开关。 | blind recruiting、second round enabled、推荐策略、学生总量目标。 | 核心保留 | 不同模块的开关都放一行，简单但会越来越胖。 | 是否未来需要按 policy 类型拆分？当前阶段不建议先拆。 |

产品判断：运营策略表虽然数据少，但删除风险不低。`SYSTEM_POLICY_SETTINGS` 影响二轮和盲招，`OPERATION_LOG` 还影响通知展示。

## 8. 本轮推荐讨论范围

这一轮数据库讨论建议刻意避开 Workspace 和 Past Showcase，只处理更独立、风险更低的业务对象。

1. `SPECIAL_PROJECT_REQUEST` 是否仍是独立业务。
   它不是普通申请，也不是二轮申请。若产品上不再需要特殊申请，可以单独做入口和表的证据审计。

2. `QA_POST` 这套 Support 帖子是否删除。
   正式 Q&A 已确认是详情页里的 `PROJECT_QUESTION`。`QA_POST` 不绑定项目，当前对应 `/student/support`、`/teacher/support` 和当前 admin moderation，更像额外 Support/论坛功能，应作为单独清理候选。

3. `FAVORITE_PROJECT` 是否仍是必要体验。
   收藏功能独立、轻量，适合作为低风险审计对象。

4. `EMERGENCY_NOTICE` 是否保留为 admin 增强功能。
   它不属于申请主线，可以先按产品价值判断。

5. `ACCOUNT` 的安全问题/密码找回字段是否保留。
   这属于账号体验，不牵动项目主流程，适合单独审字段。

6. `APPLICATION` 是否继续承载普通申请、二轮申请、特殊批准。
   一个表承载多种申请可以减少表数量，但状态解释会越来越重。是否拆，要看你希望产品汇报里怎样解释。

不建议本轮讨论：`PROJECT_CLOSURE`、`PROJECT_ARTIFACT`、`EVALUATION`、`PROJECT_MEMBER`、`PROJECT_LIKE`、Showcase 相关的 `PROJECT` 展示字段。

## 9. 建议的人机配合方式

数据库大改建议按四轮做，每轮都让人做业务判断，AI 做证据和执行。

### 第 1 轮：产品语义确认

你只需要回答每个业务对象是否还存在：

- 项目收藏还要不要？
- `/student/support`、`/teacher/support` 这两个独立 Support 页面还要不要？
- 特殊申请还要不要？
- 紧急通知还要不要？
- 安全问题找回密码还要不要？

AI 负责把你的答案翻译成“保留/隐藏入口/合并/删除候选”。

### 第 2 轮：代码入口证明

AI 对每个删除候选做证据矩阵：

| 证据项 | 要证明什么 |
| --- | --- |
| 前端路由 | 用户是否还能打开相关页面 |
| 前端 API 调用 | 页面是否还会请求相关接口 |
| 后端 Controller | 是否还有公开接口 |
| Service/Repository | 是否还有业务写入/读取 |
| seed 数据 | 初始数据是否依赖 |
| 测试 | 是否有测试覆盖 |
| 数据库外键 | 删除是否影响其他表 |

只有证据完整，才进入删改。

### 第 3 轮：小批量迁移

不要一次性改 18 张表。建议一批只做一个主题：

- 本轮只处理“明确不用且相对独立的体验功能”，例如某个 Q&A、收藏、紧急通知。
- Workspace 成果模型先跳过，例如 `PROJECT_CLOSURE` / `PROJECT_ARTIFACT` / `PROJECT_OUTCOME`。
- Past Showcase / Showcase 先跳过，例如 `PROJECT_LIKE` 和 `PROJECT` 里的展示兼容字段。
- 主流程表例如 `APPLICATION` 只做语义讨论，不在没有确认前拆表或改状态模型。

### 第 4 轮：验证和文档同步

每次数据库改动后都要做三件事：

- 跑对应业务流 smoke test，不只看编译。
- 更新 `DataLoader.RESET_TABLES`，避免 seed 后旧数据残留。
- 更新 `ai_memory/database_structure_current.md`，让后续 AI 不误读旧结构。

## 10. 暂时不要做的事

- 不要按当前行数为 0 直接删表。
- 不要先删数据库，再回头找页面。
- 不要在本轮动 Workspace 相关数据库：`PROJECT_MEMBER`、`PROJECT_CLOSURE`、`PROJECT_ARTIFACT`、`EVALUATION`。
- 不要在本轮动 Past Showcase / Showcase 相关数据库或字段：`PROJECT_LIKE`、`PROJECT.likes_count`、`PROJECT.poster_url`、`PROJECT.final_outcome_pdf`、closure poster 发布字段。
- 不要把特殊申请强行合并进二轮申请，除非产品上重新定义它。
- 不要在没有迁移方案时删除 `PROJECT.poster_url`、`PROJECT.likes_count`、`PROJECT.final_outcome_pdf` 这类兼容字段。

## 11. 我建议你本轮优先确认的 7 个问题

下面这些问题是下一次讨论最有价值的入口：

1. 特殊申请是否还要保留，还是只保留普通申请 + 二轮申请？
2. `/student/support`、`/teacher/support` 是否删除，只保留详情页公开问答？
3. 详情页 Q&A 是否统一描述为“学生提问、项目导师回答、所有人可见的公开知识库”，并且管理员管控也应发生在具体项目的问答列表里？
4. 项目收藏是否仍然是必要体验？
5. 管理员紧急通知是否仍然要保留？
6. 安全问题找回密码是否仍然要保留？
7. 申请表是否可以继续用一个 `APPLICATION` 承载普通/二轮/特殊来源，还是你希望语义更清楚地拆分？

回答这些后，AI 就可以把当前 18 张表分成更明确的三组：

- 第一组：稳定保留。
- 第二组：保留但字段瘦身。
- 第三组：可以进入删除/合并的候选。

暂时不问的问题：

- Workspace 是否要换新的成果模型。
- `PROJECT_CLOSURE` 是否拆出 `PROJECT_OUTCOME`。
- `PROJECT_ARTIFACT` 是否删除。
- Showcase 是否自动展示、人工精选，或新建 `SHOWCASE_ENTRY`。

这些问题等相关业务逻辑重新确认后再进入数据库设计。
