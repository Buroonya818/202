# Phase 2 任务表 - StudentProjectDetailView.vue
# 请在此文件上标注你的确认意见，然后告知 AI 开始 Phase 3

> 状态：**等待你的批准**  
> 更新时间：2026-04-16

---

## 你需要确认的决策

### ❓ Q1：是否批准新建 `project_question` 表？
> 用于存储「学生对具体项目的提问 + 教师回答」

- [ ] ✅ 批准新建（推荐）
- [ ] ❌ 不建新表，用其他方案：___________
回答，创建新的表格

### ❓ Q2：`GET /flow/student/projects/{projectCode}` 实现方式
- [ ] 新建一个专属接口（直接查 project 表）
- [ ] 已有其他接口能返回项目详情，路径是：___________
回答。检查以下，看有没有已经能返回项目详情的接口，没有则自己新建
### ❓ Q3：`project.title` 字段格式确认
- [ ] 返回字符串（如 `"AI Research Project"`）
- [ ] 返回对象（如 `{en: "...", zh: "..."}`）
回答，这里我不确定，你自己看
### ❓ Q4：poster 展示方案
- [ ] 使用 `project.posterUrl` 字段直接返回 URL（已有字段）
- [ ] 另有接口或存储方案：___________
这里查看数据库，我记得project数据库下面，可以标记有没有poster。有的话则展示，没有则不展示。
---

## 任务表（Phase 3 执行顺序）

| # | 任务 | 依赖 | 状态 |
|---|---|---|---|
| T1 | 创建 `ProjectQuestion` Entity | Q1 批准 | `[ ]` |
| T2 | 创建 `ProjectQuestionRepository` | T1 | `[ ]` |
| T3 | 创建 `ProjectQuestionService` (getQa, submitQuestion) | T2 | `[ ]` |
| T4 | 在 `SelectionFlowController` 添加 3 个端点 | T3 | `[ ]` |
| T5 | 添加项目详情端点 `GET /flow/student/projects/{projectCode}` | — | `[ ]` |
| T6 | 验证 `project.posterUrl` 字段在返回 DTO 中包含 | T5 | `[ ]` |

---

## 关于 MVP 范围（你来划分）

哪些功能本次必须实现，哪些可以先 Mock？

- [x] 项目详情展示（title/description/teacher/tags）→ **MVP 必须**
- [ ] Q&A 功能（提问 + 列表） → MVP / 暂时 Mock？
- [ ] Poster 预览 → MVP / 完成
