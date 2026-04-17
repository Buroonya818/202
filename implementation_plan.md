# CPT202 通用协作工作流实施计划 (反推驱动型)

依据用户需求，我们将把“从既有 Vue 文件反推功能需求”作为核心工作流。这种方式特别适用于“半成品”项目的补全开发。

## 方案设计

### 1. 核心工作流：六阶段反推集成 (6-Phase Reverse-Engineering Pipeline)

我们将标准化以下六个阶段：

| 阶段 | 核心任务 | 交付物 |
|---|---|---|
| **Phase 1: 反推审计 (Audit)** | 分析现有 Vue 代码，列出所有按键、对话框和交互点。标注哪些已实现、哪些是 Mock、哪些缺失。 | `phase1_audit.md` |
| **Phase 2: 蓝图确认 (Blueprint)** | 用户审阅审计报告，确认哪些功能需要补全，并批准数据库和 API 契约（DTO）。 | `phase2_tasks.md` |
| **Phase 3: 构造实现 (Build)** | AI 完成后端 Java 开发、数据库变更，并替换前端的 Mock 逻辑。 | 代码更新 |
| **Phase 4: 自动化验证 (Verify)** | 运行 PowerShell 脚本进行 API 冒烟测试，确保数据契约正确。 | `phase4_smoke_report.md` |
| **Phase 5: 视觉巡检 (Inspect)** | 在浏览器中实际运行，检查样式细节、报错提示和交互流畅度。 | `phase5_bug_report.md` |
| **Phase 6: 验收归档 (Close)** | 修复巡检发现的问题，交付完整功能模块。 | `walkthrough.md` |

### 2. 反推审计报告模板 (Phase 1 规范)

每次启动新页面集成时，AI 必须生成如下格式的表格：

#### 交互元素审计表

| UI 元素 | 预期功能 | 当前逻辑 (Vue 反推) | 后端状态 | 补全方案建议 |
|---|---|---|---|---|
| 示例：提交按钮 | 提交申请 | 调用 `api.post('/applications')` | ❌ 404 | 新建 Controller 接口 |
| 示例：列表渲染 | 显示项目 | 使用 `sessionStorage` Mock | ⚠️ 假数据 | 迁移至 API 驱动 |

---

## 实施步骤

1. **[UPDATE] [workflow_framework.md](file:///d:/01_Workspace/code/CPT202-Group-Work/vue工作流/workflow_framework.md)**: 将“反推审计”正式写入项目宪法。
2. **[NEW] [audit_template.md](file:///d:/01_Workspace/code/CPT202-Group-Work/vue工作流/_template/audit_template.md)**: 创建标准的审计模板。
3. **[EXECUTE] 示例运行**: 询问用户下一个需要集成的页面（或者直接对 `StudentProjectDetailView` 进行一次完整演示）。

## 验收标准

- [ ] 工作流文档能够清晰反映出“有哪些按键还没通”。
- [ ] 每一个 Vue 开发任务都有配套的 `phase1_audit.md`。
- [ ] 用户可以通过勾选 `phase2_tasks.md` 来控制开发节奏。



我觉得当前的流程已经非常扎实，但在处理“半成品”项目的特定场景下，有三个细节如果能补充进去，会让我们的协作更完美：

1. “不可见状态”审计 (Invisible State Audit)
半成品代码通常只写了“顺境”逻辑（Happy Path）。在 Phase 1 的反推中，我除了看按键，还应该额外分析：

加载中状态：Vue 里有没有写 v-if="loading"？
报错反馈：当 API 返回 500 或网络断开时，界面有没有提示（ElMessage），还是直接没反应？
空状态 (Empty State)：当列表中没有数据时，是显示一片空白，还是有一个精美的“暂无数据”插图？
补充建议：我会把这些“体验细节”也列入审计表，提醒您是否需要补全。

2. “双向联动”提醒 (Cross-Role Impact)
我们的项目有学生端和教师端。很多时候，反推一个学生端功能，意味着教师端也需要配套修改。

比如：学生端反推出一个“向老师提问”的按键。
联动提醒：我会自动提醒您——“这意味着教师端的项目管理页面也需要增加一个‘待回复提问’的红点提醒”。
补充建议：在审计报告中加入【跨角色影响分析】，防止按下葫芦浮起瓢。

3. “数据契约”对齐 (Data Contract Mapping)
前端 Vue 里的变量名经常和数据库字段不一致。

例如：Vue 里用的是 project.projectName，但数据库表里可能是 title。
补充建议：在 Phase 1 的文档中，我会明确标注每一条 [前端变量 → 后端字段] 的映射关系。这样在 Phase 3 写后端 Java 代码时，我们可以一次性精准对接，避免“字段对不上”导致的白屏。