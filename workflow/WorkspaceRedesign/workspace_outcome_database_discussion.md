# Workspace 结题成果数据库调整讨论备忘录

更新日期：2026-04-30

本文是给后续 agent / 开发同学的上下文备忘录，用来继续讨论 Workspace 结题成果、项目详情页、往期优秀作品之间的数据模型。本文不是最终数据库合同；如果后续用户重新调整方向，应以用户最新确认和代码现状为准。

## 1. 当前用户意图

用户希望 Workspace 负责“项目结束/结题”这一段流程。项目详情页大部分信息仍来自 `Project`，但结题后展示的内容应主要读取：

- 一个最终海报。
- 一段项目总结/概括文案，目前约定上限是 300 字。

用户后续可能继续调整数据库方向，尤其是：

- 是否继续把结题成果放在 `ProjectClosure`。
- 是否抽出独立表表示“项目完工内容”。
- 是否让往期优秀作品、项目详情页、Workspace 共享同一套结题成果模型。
- 是否保留 `ProjectArtifact` 作为文件上传/作品文件的通用表。

所以后续 agent 不应把当前实现理解为不可变最终设计。

## 2. 已实现的临时结论

截至 2026-04-30，当前工作树采用了简单版本：

- `ProjectClosure` 直接存单个共享海报和单个总结。
- 学生和老师都可以上传/修改同一个海报。
- 学生和老师都可以保存/覆盖同一个 300 字总结。
- 谁最后修改，系统记录最后修改人和修改时间。
- `ProjectArtifact` 继续用于 final work / 通用文件上传，不再作为结题海报主模型。
- 老师仍负责决定海报是否发布到项目详情/Showcase。

当前相关字段在 `ProjectClosure`：

| 字段 | 当前含义 |
| --- | --- |
| `posterUrl` | 当前项目结题成果的唯一共享海报地址 |
| `posterOriginalFilename` | 当前海报原始文件名 |
| `posterUpdatedBy` | 最后修改海报的账号 |
| `posterUpdatedAt` | 最后修改海报时间 |
| `projectSummary` | 300 字以内项目总结 |
| `summaryUpdatedBy` | 最后修改总结的账号 |
| `summaryUpdatedAt` | 最后修改总结时间 |
| `posterPublishDecision` | 老师是否已做发布/不发布决定 |
| `posterPublished` | 当前海报是否发布 |

当前相关接口：

| 角色 | 接口 | 用途 |
| --- | --- | --- |
| 学生 | `POST /api/flow/student/workspace/projects/{projectCode}/poster` | 上传/覆盖共享海报 |
| 学生 | `PUT /api/flow/student/workspace/projects/{projectCode}/summary` | 保存/覆盖项目总结 |
| 老师 | `POST /api/flow/teacher/workspace/projects/{projectCode}/poster` | 上传/覆盖共享海报 |
| 老师 | `PUT /api/flow/teacher/workspace/projects/{projectCode}/summary` | 保存/覆盖项目总结 |
| 老师 | `POST /api/flow/teacher/workspace/projects/{projectCode}/poster-publication` | 发布或保持私有 |

当前前端复用组件：

- `frontend/cpt202-frontend/src/components/ProjectOutcomePanel.vue`

它被以下页面复用：

- 学生 Workspace：编辑/上传口吻，提醒用户上传。
- 教师项目 Workspace：编辑/上传口吻，老师可以发布。
- 项目详情页：只读口吻，未发布时提示该项目尚未发布成果。

## 3. 为什么用户可能还会调整数据库

用户之前提到过“pastshowcase 数据库”“project 数据库轻一些”“poster 和技术用语是否作为项目完工内容单独成库”等想法。这里的核心不是字段名，而是责任边界：

- `Project` 是否只描述项目本身，例如标题、简介、要求、容量、老师。
- `ProjectClosure` 是否只描述结题流程状态，例如是否进入评价、是否 finalized。
- 结题展示内容是否应该单独成为一个概念，例如 `ProjectOutcome` / `ProjectFinalContent`。
- 往期优秀作品/Showcase 是否应该是从结题成果派生出来，而不是自己重复存海报和总结。

因此，后续讨论时应把“结题流程”和“结题展示内容”分开看。

## 4. 关键概念拆分

### 4.1 Project

`Project` 更适合表示项目本体：

- 项目编号。
- 标题。
- 简介。
- 老师。
- 容量。
- 要求技能/标签。
- 当前项目状态。

不建议继续往 `Project` 塞更多结题展示字段。`Project.posterUrl` 目前更多是为了兼容项目详情/Showcase 的旧读取方式。

### 4.2 ProjectClosure

`ProjectClosure` 更适合表示项目收尾流程：

- 项目是否处于开放、评价中、完成状态。
- final work 是否已准备。
- 是否有 pending exit。
- 是否可以进入评价阶段。
- 老师/学生评价是否完成。
- 最终是否 finalized。

当前简单实现把海报和总结也放在这里，是为了快速满足“单海报 + 单总结”的需求。

### 4.3 ProjectArtifact

`ProjectArtifact` 当前更适合表示上传文件记录：

- final work 文件。
- 通用项目文件。
- 如果未来要多文件、多候选、多版本，也可以继续扩展。

但在用户最新确认的简单版本里，结题海报暂时不走 `ProjectArtifact` 候选列表，而是直接存在 `ProjectClosure.posterUrl`。

### 4.4 ProjectOutcome / ProjectFinalContent（未来可选）

如果后续想让模型更清晰，可以新增独立表表示“项目最终展示内容”：

- 海报。
- 300 字总结。
- 发布状态。
- 最后修改人。
- 最后修改时间。
- 未来可能加演示链接、视频、GitHub 链接、技术标签、成果类型等。

这个表可以让 `ProjectClosure` 更纯粹，只负责结题流程；让 `ProjectOutcome` 负责展示内容。

## 5. 可选数据库方案

### 方案 A：继续使用 ProjectClosure 存单海报 + 总结

这是当前实现。

建议字段：

```text
project_closure
  project_code PK / FK
  final_work_artifact_id
  poster_url
  poster_original_filename
  poster_updated_by_account_id
  poster_updated_at
  project_summary varchar(300)
  summary_updated_by_account_id
  summary_updated_at
  poster_publish_decision
  poster_published
  closure_status
  evaluation_opened_at
  finalized_at
  finalized_by_account_id
```

优点：

- 改动最小。
- 当前代码已经按这个方向实现。
- 适合“一个项目只有一个最终海报和一个总结”的简单业务。
- 对学生/老师“谁改谁覆盖”的语义很直接。

缺点：

- `ProjectClosure` 同时承担流程状态和展示内容，概念稍微混杂。
- 如果后续增加视频、链接、技术总结、多个展示版本，会让 `ProjectClosure` 变重。
- 如果 Showcase 未来需要独立审核、排序、精选理由，`ProjectClosure` 会不够清楚。

适合条件：

- 用户确认只做简单结题成果。
- 不需要多版本。
- 不需要独立 Showcase 审核流。

### 方案 B：新增 ProjectOutcome，单行表示最终展示内容

建议表：

```text
project_outcome
  project_code PK / FK
  poster_url
  poster_original_filename
  poster_updated_by_account_id
  poster_updated_at
  summary varchar(300)
  summary_updated_by_account_id
  summary_updated_at
  published boolean
  publish_decision boolean nullable
  published_at
  published_by_account_id
  updated_at
```

`ProjectClosure` 保留：

```text
project_closure
  project_code PK / FK
  final_work_artifact_id
  closure_status
  teacher_survey
  evaluation_opened_at
  finalized_at
  finalized_by_account_id
  updated_at
```

优点：

- 结题流程和结题展示内容分离。
- 未来更容易让项目详情页、Workspace、Showcase 统一读取 `ProjectOutcome`。
- `Project` 和 `ProjectClosure` 都更轻。
- 更贴合用户“专门表示项目完工内容”的想法。

缺点：

- 需要新增实体、Repository、DTO 映射、迁移逻辑。
- 当前已经实现的 `ProjectClosure.posterUrl/projectSummary` 要迁移或兼容。
- 测试要重新覆盖读取/写入/发布路径。

适合条件：

- 用户想让数据库语义更清楚。
- 后续会继续扩展项目完工内容。
- 未来 Showcase 要稳定依赖结题成果。

### 方案 C：ProjectOutcome + ProjectArtifact 组合

这个方案让 `ProjectOutcome` 负责“当前最终展示内容”，但海报文件本身仍进入 `ProjectArtifact`：

```text
project_outcome
  project_code PK / FK
  poster_artifact_id FK nullable
  summary varchar(300)
  published boolean
  publish_decision boolean nullable
```

```text
project_artifact
  artifact_id PK
  project_code FK
  artifact_type = WORK / POSTER / ...
  file_url
  original_filename
  uploaded_by_account_id
  created_at
  status
```

优点：

- 文件上传记录统一。
- 可以保留上传历史或候选文件。
- `ProjectOutcome` 只指向当前最终海报。

缺点：

- 比方案 B 更复杂。
- 如果用户坚持“就一个文件，谁改都覆盖”，用 `ProjectArtifact` 历史记录会显得过度设计。
- 前端要处理 artifact 选择/覆盖/状态，容易回到用户不想要的多候选模型。

适合条件：

- 用户后续又想看历史上传记录。
- 老师需要从多个候选中选择最终海报。
- 文件审计比简单覆盖更重要。

### 方案 D：独立 PastShowcase / ShowcaseEntry 表

如果“往期优秀作品”不是所有完成项目都展示，而是需要老师/admin 精选，可以建 Showcase 表：

```text
past_showcase
  id PK
  project_code FK
  outcome_project_code FK nullable
  cover_url
  summary
  featured_reason
  sort_order
  visible
  created_by_account_id
  created_at
  updated_at
```

优点：

- 适合“精选优秀作品”而不是“所有已发布成果”。
- 可以有排序、推荐理由、隐藏/显示。
- Showcase 可以独立运营。

缺点：

- 会和 `ProjectOutcome` 有重复字段风险。
- 如果只是展示已发布项目成果，这个表可能过重。

建议：

- 如果 Showcase 只是展示已发布结题成果，先不要单独建 `PastShowcase`。
- 如果 Showcase 要人工精选、排序、写推荐语，再建独立表。

## 6. 当前更推荐的长期方向

如果用户确认后续要继续整理数据库，推荐方向是：

```text
Project
  项目本体

ProjectClosure
  项目结题流程状态

ProjectOutcome
  项目最终展示内容：海报 + 300字总结 + 发布状态

ProjectArtifact
  final work / 其他上传文件；未来如需多候选海报，也可被 ProjectOutcome 引用

ShowcaseEntry（可选）
  只在需要精选、排序、运营优秀作品时加入
```

这比把所有内容都塞进 `Project` 或 `ProjectClosure` 更清楚。

但如果项目时间紧，当前 `ProjectClosure` 简单方案可以先保留，不必为了“看起来更标准”而立刻迁移。

## 7. 如果要从当前实现迁移到 ProjectOutcome

后续 agent 可以按下面顺序开发：

1. 新增 `ProjectOutcome` entity、repository、DTO。
2. 添加迁移兼容：读取时优先读 `ProjectOutcome`，没有则从 `ProjectClosure.posterUrl/projectSummary` 回退。
3. 写入接口改为写 `ProjectOutcome`。
4. 发布接口改为更新 `ProjectOutcome.published/publishDecision`。
5. `ProjectDetailResponse` 改为从 `ProjectOutcome` 返回 `outcomePosterUrl/outcomeSummary/outcomePublished`。
6. `WorkspaceClosureResponse` 可以继续返回 outcome 字段，但字段来源改为 `ProjectOutcome`。
7. `getShowcaseDashboard` 优先读取已发布 `ProjectOutcome`。
8. 测试覆盖学生上传、老师覆盖、总结 300 字校验、老师发布、项目详情读取、Showcase 读取。
9. 确认无误后，再考虑删除或弃用 `ProjectClosure` 上的 poster/summary 字段。

迁移期间建议保留兼容字段，不要一次性删除：

- `ProjectClosure.posterUrl`
- `ProjectClosure.projectSummary`
- `Project.posterUrl`

这些字段可能仍被旧页面、seed 数据或 Showcase fallback 使用。

## 8. 需要后续用户确认的问题

后续 agent 开发前应优先问清这些问题：

1. 结题展示内容是否仍然只有“一个海报 + 一个 300 字总结”？
2. 学生和老师是否都能覆盖同一份内容，还是老师拥有最终锁定权？
3. 是否需要保留历史版本，还是最后一次覆盖即可？
4. 是否需要记录每次修改历史，还是只记录最后修改人/时间？
5. 项目 completed 后，是否禁止继续修改海报和总结？
6. Project Detail 是否只展示老师发布后的 outcome？
7. Showcase 是否展示所有 published outcome，还是只展示 admin/teacher 精选作品？
8. 未来是否要加 `technologiesUsed`、`finalWorkUrl`、GitHub 链接、视频链接等字段？
9. 如果要加技术用语/技术栈，它属于项目要求 `requiredSkills`，还是属于结题成果 `technologiesUsed`？
10. 如果已有 `PastShowcase` 表，是否要保留为运营精选表，还是改为从 `ProjectOutcome` 派生？

## 9. requiredSkills、technologiesUsed、finalWorkUrl 的语义建议

用户之前特别问过这些字段，后续不要混淆：

- `requiredSkills`：项目开始前对学生的要求，适合放在项目卡片和项目详情页。
- `technologiesUsed`：项目完成后实际用到的技术，适合放在结题成果/Showcase，而不是项目申请要求。
- `finalWorkUrl`：如果指作品文件地址，应由 final work artifact 或 outcome/work file 表达；它不是 300 字个人总结。
- `projectSummary`：当前约定的 300 字以内项目总结/概括文案。

如果用户说“技术用语和 poster 一起作为项目完工内容”，更合理的长期模型是 `ProjectOutcome.technologiesUsed`，而不是 `Project.requiredSkills`。

## 10. 当前相关代码路径

后续 agent 接手时先看这些文件：

后端：

- `backend/src/main/java/com/cpt202/backend/entity/ProjectClosure.java`
- `backend/src/main/java/com/cpt202/backend/entity/ProjectArtifact.java`
- `backend/src/main/java/com/cpt202/backend/entity/Project.java`
- `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`
- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/WorkspaceClosureResponse.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/ProjectDetailResponse.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/WorkspaceSummaryRequest.java`
- `backend/src/test/java/com/cpt202/backend/integration/flow/WorkspaceOutcomeIntegrationTest.java`

前端：

- `frontend/cpt202-frontend/src/components/ProjectOutcomePanel.vue`
- `frontend/cpt202-frontend/src/views/StudentWorkspaceView.vue`
- `frontend/cpt202-frontend/src/views/TeacherWorkspaceProjectView.vue`
- `frontend/cpt202-frontend/src/views/StudentProjectDetailView.vue`
- `frontend/cpt202-frontend/src/views/SharedShowcaseView.vue`

## 11. 当前验证命令

后续修改数据库或接口后，至少运行：

```powershell
cd backend
.\mvnw.cmd -Dtest=WorkspaceOutcomeIntegrationTest test
```

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

如果改了 Showcase 或项目详情页数据来源，还应增加或更新后端集成测试，确认：

- Workspace 写入 outcome。
- Project Detail 读取 published outcome。
- Showcase 优先展示 published outcome。
- 未发布时详情页和 Workspace 使用不同空状态文案。

## 12. 给后续 agent 的简短提示

如果用户继续讨论数据库，不要急着改代码。先确认用户想要的是：

```text
A. 继续简单版：ProjectClosure 直接存单海报 + 300字总结
B. 语义清晰版：新增 ProjectOutcome 存结题展示内容
C. 历史/候选版：ProjectOutcome 指向 ProjectArtifact，保留多文件记录
D. 精选展示版：再加 ShowcaseEntry / PastShowcase 管理优秀作品
```

当前用户最近一次明确偏好是“先简单些，就一个文件，不考虑多文件版本”。但用户也说后续数据库方向可能调整，所以后续 agent 应把当前实现当作阶段性版本，而不是最终产品架构。
