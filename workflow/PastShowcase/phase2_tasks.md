# Phase 2 任务表 - 往届优秀作品展示板块 (Past Showcase)

> 状态：**等待你的批准**
> 相关视图：`frontend/cpt202-frontend/src/views/SharedShowcaseView.vue`
> 相关接口：`GET /api/flow/showcase`, `GET /api/flow/student/projects/{projectCode}`

---

## 1. 你需要确认的决策 (Blueprint Decisions)

### ❓ Q1：喜欢/点赞功能的处理方式
> 当前页面有爱心按钮、“仅看已喜欢作品”筛选，以及 likes 数字；但 `SharedShowcaseView.vue` 里的 `toggleLike()` 只是本地改值，刷新后丢失，后端也没有对应接口。

- [ X] ✅ 方案 A：**把点赞做成真实功能（推荐）**
  - 复用现有 `project_like` 表和 `project.likes_count` 字段
  - 新增点赞 / 取消点赞接口
  - `/api/flow/showcase` 返回每个项目的 `liked` 状态
- [ ] ❌ 方案 B：本期不做真实点赞，移除爱心按钮与“仅看已喜欢作品”筛选，避免假交互误导用户

### ❓ Q2：教师端查看详情的跳转契约
> 当前 `SharedShowcaseView.vue` 同时用于 `/student/showcase` 和 `/teacher/showcase`，但“查看详情”固定跳到 `student-project-detail`。

- [ X] ✅ 方案 A：教师端也允许进入同一详情页（复用学生详情页，只读浏览）
- [ ] ❌ 方案 B：教师端进入教师专属详情页（需补教师路由/视图）
- [ ] ❌ 方案 C：教师端不提供详情跳转，只允许在展示板块浏览卡片

### ❓ Q3：优秀作品的判定来源
> 旧版 Mock 页面是按“每年点赞前 5%”动态计算优秀作品；当前真实接口直接返回后端字段 `isExcellent`。

- [ X] ✅ 方案 A：以后端 `project.isExcellent` 为唯一标准（推荐）,这里其实可以结合一下，这里的优秀作品确实是动态的计算每年点赞前 5%”动态计算优秀作品。不过放到后端来处理这个逻辑吧
- [ ] ❌ 方案 B：前端继续按点赞数动态计算每年 Top 5%

---

## 2. 任务执行表 (Construction Roadmap)

| # | 任务 | 依赖 | 状态 | 备注 |
|---|------|------|------|------|
| T1 | 根据 Q1 确定“点赞功能真实化”或“移除假交互”路线 | Q1 | `[x]` | 已实现真实点赞与取消点赞，状态持久化 |
| T2 | 根据 Q2 修正 `SharedShowcaseView.vue` 的详情入口契约 | Q2 | `[x]` | 已支持教师进入只读详情页 |
| T3 | 根据 Q3 统一优秀作品判定逻辑 | Q3 | `[x]` | 已改为后端按年度动态计算 Top 5% |
| T4 | 更新代码并记录到 `phase3_code_changes.md` | T1,T2,T3 | `[x]` | Phase 3 记录已补齐 |
| T5 | 编写 `phase4_smoke_test.ps1` 并输出 PASS 日志 | T4 | `[x]` | 已提供脚本与验证报告；后端 test 受网络阻塞 |
| T6 | 检查学生端/教师端导航与路由集成 | T4,T5 | `[x]` | 路由已补齐，编译通过 |

---

## 3. MVP 范围与验收标准 (Acceptance Criteria)

- [x] “优秀作品”页面的每个交互都与真实后端能力一致，不再出现刷新即失效的假交互。
- [x] 学生端与教师端进入展示板块后，详情入口行为与决策项完全一致。
- [x] “仅看优秀作品”的判定逻辑在前后端之间保持唯一来源，不出现双重标准。
- [x] 若保留点赞功能，则刷新页面后点赞状态与点赞数保持正确。
- [x] **Phase 4 已提供 PowerShell 冒烟测试脚本与验证记录；完整后端 test 因 Maven 依赖网络握手问题阻塞**
