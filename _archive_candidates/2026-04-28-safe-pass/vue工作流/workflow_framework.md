# CPT202 通用协作工作流框架 V1.1 (Specification)

## 1. 目录组织标准 (`工作流/$TaskName/`)
每个开发任务（PBI）必须拥有独立的文件夹，包含：
- `phase1_analysis.md`: 静态 Vue 分析 + 接口 DataContract 定义。
- `phase2_tasks.md`: **必须使用 `_template/` 下的标准模板**，包含决策点与依赖表。
- `phase4_smoke_test.ps1`: 针对接口契约的专属 PowerShell 测试脚本。
- `phase4_junit_report.md`: 模块化 JUnit 运行结果记录。
- `phase5_bug_report.md`: 用户/AI 巡检后的 Bug 分类清单。

## 2. 六阶段流水线

### Phase 1: 契约挖掘 (Discovery)
- **输出**: `analysis.md`。
- **强制要求**: **交互元素清单 (Interaction Mapping)**。
    - 必须包含“技术路径”与“用户视角 (User Perspective)”双列描述。
    - 不仅要说明点击跳转到哪，还要说明用户执行此操作的业务意图。

### Phase 2: 蓝图确认 (Blueprint)
- **输出**: `phase2_tasks.md`。
- **审计挂门 (Gatekeeping)**: AI 必须等待用户在 `phase2_tasks.md` 中**手动勾选 [x] 确认决策项**。仅凭对话中的“可以开始”不足以启动 Phase 3，除非 AI 已确认文件已被修改。

### Phase 3: 构造实现 (Construction)
- **操作**: AI 编写后端代码、完成前端变量替换。不建议在此阶段擅自修改 UI 文案，除非蓝图中有定义。

### Phase 4: 自动化验收 (Validation)
- **强制要求**: 在宣称任务完成前，AI 必须在对话中提供 **PowerShell 冒烟测试的 PASS 日志块**。
- **目的**: 绕过复杂的 UI，直接验证后端接口契约的健壮性。

### Phase 5: 入口集成 (Integration)
- **操作**: 确保从 Dashboard 或 Hall 等既有入口能正确跳转。

### Phase 6: 巡检与闭环 (Inspection)
- **AI 代巡**: 需获得用户单次显式授权后，方可启动浏览器子智能体进行视觉巡检。

## 3. 给 AI 的指令原则 (Rules of Engagement)
1. **模板至上**: 禁止 AI 自创任务列表格式，必须套用标准模板。
2. **测试先行**: 没有冒烟测试通过的记录，严禁进入集成验收阶段。
3. **备份意识**: 在 Phase 5 之前，严禁擅自物理删除任何旧版视图文件，除非 Blueprint 中明确要求删除。
