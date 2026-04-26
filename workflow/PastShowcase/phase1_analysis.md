# Phase 1 分析报告 - 往届优秀作品展示板块 (Past Showcase)

## 1. 交互元素清单 (Interaction Mapping)
| 元素 | 触发事件 | 技术路径 | 用户视角 (User Perspective) | 当前状态 |
|------|---------|---------|---------------------------|---------|
| 左侧菜单“优秀作品” | click | 学生端 `/student/showcase`；教师端 `/teacher/showcase` | 用户想浏览往届成果、优秀作品和项目详情 | ✅ 已接入路由与导航 |
| 关键字搜索框 | Enter / 清空 | `fetchShowcase()` → GET `/api/flow/showcase?keyword=...` | 用户想按主题/标题快速筛选感兴趣的往届作品 | ✅ 已实现 |
| 年份时间轴（全部 / 指定年份） | click | `fetchShowcase()` → GET `/api/flow/showcase?year=...` | 用户想按届别查看不同年份成果 | ✅ 已实现 |
| “仅看优秀作品” 复选框 | change | 前端 `filteredProjects` 本地过滤 `project.isExcellent` | 用户只想看被评为优秀的往届作品 | ✅ 已实现 |
| “仅看已喜欢作品” 复选框 | change | 前端 `filteredProjects` 本地过滤 `project.liked` | 用户想只看自己点过赞/喜欢的作品 | ⚠️ 前端有入口，但后端未返回 liked 状态 |
| 排序方式（点赞/年份/标题） | change | 前端 `filteredProjects` 本地排序 | 用户想快速浏览热度最高或最新作品 | ✅ 已实现 |
| 爱心点赞按钮 | click | `toggleLike(project)` 仅修改本地 `project.likes` / `project.liked` | 用户以为自己可以对优秀作品点赞并保留偏好 | ❌ 悬空交互：无后端接口、刷新后丢失 |
| “查看详情”按钮 | click | 统一跳到 `student-project-detail` | 用户想进一步查看项目详情或成果材料 | ⚠️ 学生端可用，教师端入口共用同页时可能跳错路由 |
| 作品封面/海报展示 | 页面加载 | 后端 `posterUrl` / PDF iframe | 用户想直接预览往届项目海报或成果物 | ✅ 已实现 |

## 2. API 接口清单
| # | 路径 | 方法 | 参数 | 期望返回 | 后端状态 |
|---|------|------|------|---------|---------|
| 1 | `/api/flow/showcase` | GET | `keyword?`, `year?` | `availableYears`, `projects[]` | ✅ 已存在 |
| 2 | `/api/flow/student/projects/{projectCode}` | GET | `projectCode` | 项目详情 | ✅ 已存在 |
| 3 | `/api/flow/showcase/likes/{projectCode}` 或等价接口 | POST/DELETE | `projectCode` | 点赞/取消点赞结果、最新 likes/liked | ❌ 缺失 |
| 4 | `/api/flow/showcase` 返回 `liked` 字段 | GET | 同 #1 | 每个项目是否已被当前用户点赞 | ❌ 缺失 |

### 路径冲突检查
- 当前 `SharedShowcaseView.vue` 同时挂在学生端和教师端路由下，但详情按钮固定跳转 `student-project-detail`，存在“同一视图被不同角色复用、却调用学生专属详情路由”的入口不对齐风险。
- 仓库中仍保留旧版 `frontend/cpt202-frontend/src/views/ShowcaseView.vue` 与 `post_project/StudentShowcaseView.vue` 的 Mock 方案，易与当前 `SharedShowcaseView.vue` 真实接口版本产生认知冲突，但当前路由已指向 `SharedShowcaseView.vue`。

## 3. Mock / 假数据清单
| 位置 | 内容 | 解决方案 |
|------|------|---------|
| `frontend/cpt202-frontend/src/views/ShowcaseView.vue` | 整页基于 `@/mock/showcaseData` 的旧版展示逻辑 | 保留旧文件但不要继续接入；以 `SharedShowcaseView.vue` + `/api/flow/showcase` 为准 |
| `frontend/cpt202-frontend/src/mock/showcaseData.js` | 静态作品、点赞状态、年份数据 | 若当前板块要正式化点赞功能，应改为后端真实数据，不再依赖本地 mock |
| `frontend/cpt202-frontend/src/views/SharedShowcaseView.vue` | `toggleLike(project)` 仅本地加减 likes | 改为真实 API；否则应移除“已喜欢/点赞”相关 UI，避免误导 |
| `post_project/StudentShowcaseView.vue` | 历史原型文件 | 仅作参考，不应视为当前实现 |

## 4. 数据库依赖分析
### 已有数据（无需新建表）
| 表 | 用途 | 所需字段 |
|----|------|---------|
| `project` | 展示往届项目主数据 | `project_code`, `title`, `description`, `poster_url`, `academic_year`, `likes_count`, `is_excellent`, `status`, `teacher_id` |
| `project_member` | 组装团队成员展示 | `project_code`, 学生关联字段 |
| `teacher` | 组装指导教师与院系信息 | `teacher_id`, `name`, `department` |
| `project_like` | 记录用户对作品点赞/喜欢关系 | `account_id`, `project_code`, `created_at` |

### 需要新建的表（⚠️ 需人类确认）
- 当前分析未发现必须新建表。
- 已存在 `project_like` 实体与 `project.likes_count` 聚合字段，优先考虑复用，而不是新增点赞表。

## 5. 任务表草稿
- [ ] T1: 明确“喜欢/点赞”是否为本期必须上线的真实功能，还是仅保留展示态。
- [ ] T2: 若保留点赞功能，补齐 `/api/flow/showcase` 的 `liked` 返回和点赞/取消点赞接口。
- [ ] T3: 修正 `SharedShowcaseView.vue` 的角色化详情跳转，避免教师端进入学生专属详情路由。
- [ ] T4: 清理当前页中的假交互，确保“仅看已喜欢作品”不会基于不存在的真实状态误导用户。
- [ ] T5: 编写冒烟测试，验证展示列表筛选、年份过滤、点赞状态与详情入口契约。

## Phase 2 你需要确认的问题
- [ ] **Q1**: 这个板块本期是否必须支持“真实点赞/取消点赞 + 已喜欢筛选”，还是先去掉喜欢相关功能，仅保留展示？
- [ ] **Q2**: 教师端进入 `/teacher/showcase` 时，点击“查看详情”应该如何处理？是复用学生详情页、跳到教师项目详情页，还是教师端只允许浏览不进详情？
- [ ] **Q3**: “优秀作品”判定是否完全以后端 `project.isExcellent` 为准，还是需要按年份重新计算 Top 5%（旧 Mock 逻辑）？
