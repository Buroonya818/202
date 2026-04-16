# Phase 1 分析报告 - StudentProjectDetailView.vue

> 生成时间：2026-04-16  
> 分析文件：`frontend/cpt202-frontend/src/views/StudentProjectDetailView.vue`  
> 状态：**等待 Phase 2 你的确认**

---

## 1. 交互元素清单

| 元素 | 触发事件 | 期望行为 | 当前实现状态 |
|---|---|---|---|
| `← Back` 按钮 | click | 返回上一页 | ✅ `router.back()` — 纯前端，无需后端 |
| `Open Poster in New Tab` 链接 | click | 新标签打开 poster PDF | ⚠️ 依赖 `posterMap` Mock，需替换为真实接口 |
| `Submit Question` 按钮 | click | 提交问题到后端 | ⚠️ 有 API 调用，失败时降级到 sessionStorage |
| Q&A 列表（展示） | 页面加载 | 显示 Q&A 问答 | ⚠️ 有 API 调用，失败时从 sessionStorage 读取 |

---

## 2. API 接口清单

| # | 路径 | 方法 | 参数 | 期望返回 | 后端状态 |
|---|---|---|---|---|---|
| 1 | `/flow/student/projects/{projectCode}` | GET | `projectCode` (path) | project 对象 | ❌ **缺失，需要新建** |
| 2 | `/flow/student/projects/{projectCode}/questions` | GET | `projectCode` (path) | QA 数组 | ❌ **缺失，需要新建** |
| 3 | `/flow/student/projects/{projectCode}/questions` | POST | `{ question: string }` | 无（201/200即可） | ❌ **缺失，需要新建** |

### 已有路径冲突检查

- `/api/qa/posts` — 存在，但这是**社区 QaPost**（通用问答社区），与项目详情 Q&A 是**不同功能**
- 项目详情 Q&A 逻辑是：学生向特定项目提问，教师针对该项目回答

---

## 3. Mock / 假数据清单

| 位置 | 内容 | 解决方案 |
|---|---|---|
| `import { posterMap } from '@/mock/posterMap'` | projectCode → PDF URL 的硬编码映射 | `Project` 实体已有 `posterUrl` 字段，后端直接返回即可 |
| `sessionStorage` 降级（submitQuestion catch块） | 提交失败时本地保存问题 | 这是容错逻辑，不需要改，但要确保正常路径 API 通了 |
| `sessionStorage` 缓存（loadQaFromSession） | API 失败时读缓存 | 同上，容错逻辑 |

---

## 4. 数据库依赖分析

### 已有数据（无需新建表）

| 表 | 用途 | 所需字段 |
|---|---|---|
| `project` | 项目详情 | `project_code, title, description, required_skills, tags, capacity, poster_url, teacher_id` |
| `teacher` | 导师信息 | `teacher_id, name, email` |

### 需要新建的表

> ⚠️ **需要你确认后才创建**

**方案 A：新建 `project_question` 表（推荐）**

| 字段 | 类型 | 说明 |
|---|---|---|
| `question_id` | BIGINT (PK, AUTO) | 主键 |
| `project_code` | VARCHAR(14) (FK) | 关联项目 |
| `student_account_id` | BIGINT | 提问者账号 ID |
| `student_name` | VARCHAR(100) | 提问者显示名 |
| `question` | TEXT | 提问内容 |
| `answer` | TEXT (nullable) | 教师回答（null=待回复） |
| `teacher_name` | VARCHAR(100) (nullable) | 回答教师名 |
| `created_at` | DATETIME | 提问时间 |
| `answered_at` | DATETIME (nullable) | 回答时间 |

**方案 B：复用现有 `qa_post` 表（不推荐）**

现有 `qa_post` 是社区问答，结构不适合项目专属问答（无 `project_code` 字段，无 answer 字段，只有 content）。

---

## 5. 任务表草稿

```
[ ] T1: 确认是否新建 project_question 表 — ★ 需要你先批准
[ ] T2: 创建 ProjectQuestion Entity
[ ] T3: 创建 ProjectQuestionRepository
[ ] T4: 在 SelectionFlowService（或新建 ProjectQaService）添加业务逻辑
        - getProjectQa(projectCode) → List<QaResponse>
        - submitQuestion(accountId, projectCode, question)
[ ] T5: 在 SelectionFlowController（或新建 ProjectQaController）添加 3 个端点
[ ] T6: 确认 GET /flow/student/projects/{projectCode} 如何实现
        （使用现有 projectRepository.findById() 包装一个 DTO 即可）
[ ] T7: 在 DataLoader 或 SQL 确认测试数据存在
[ ] T8: 编写 phase4_smoke_test.ps1 并运行
```
---

## 6. 前端字段映射验证

Vue 文件期望后端返回的 project 字段：

```
project.projectCode     → project_code
project.title           → title (可能是 {en, zh} 对象或字符串)
project.teacher.name    → teacher.name
project.teacher.email   → teacher.email (需确认隐私设置)
project.description     → description (可能是 {en, zh} 对象或字符串)
project.tags            → tags (JSON array)
project.requiredSkills  → required_skills (JSON array)
project.capacity        → capacity
```

> 注意 `text()` 函数：Vue 使用 `text(project.title)` 说明前端处理了中英文对象，后端返回的可能是 `{en: "...", zh: "..."}` 对象，也可能是字符串。需要和后端统一格式。

---

## Phase 2 你需要确认的问题

- [ ] **Q1**：是否批准新建 `project_question` 表？（方案A）
- [ ] **Q2**：`GET /flow/student/projects/{projectCode}` 是新建 endpoint 还是已有？
- [ ] **Q3**：`project.title` 后端返回格式是字符串还是 `{en, zh}` 对象？
- [ ] **Q4**：poster 图片 URL 是从 `project.posterUrl` 字段返回，还是另有接口？
