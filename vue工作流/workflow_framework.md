# CPT202 通用协作工作流框架 V1.0 (Specification)

本规范是 AI 与用户在 CPT202 项目中进行全栈集成的“宪法”，旨在确保代码质量、提高验收效率、支持分模块报告输出。

## 1. 目录组织标准 (`工作流/$TaskName/`)
每个开发任务（PBI）必须拥有独立的文件夹，包含：
- `phase1_analysis.md`: 静态 Vue 分析 + 接口 DataContract 定义。
- `phase2_tasks.md`: 功能分解表 + 后端 DTO 原型。
- `phase4_smoke_test.ps1`: 针对接口契约的专属 PowerShell 测试。
- `phase4_junit_report.md`: 模块化 JUnit 运行结果记录。
- `phase5_bug_report.md`: 用户/AI 巡检后的 Bug 分类清单。

## 2. 六阶段流水线

### Phase 1: 契约挖掘 (Discovery)
- **输入**: 静态 Vue 文件。
- **输出**: `analysis.md`。
- **目的**: 明确需要哪些 API、哪些字段是数据库新增的。

### Phase 2: 蓝图确认 (Blueprint)
- **输入**: AI 提出的方案。
- **操作**: 用户进行审核，确认数据库变更和 DTO 结构。

### Phase 3: 构造实现 (Construction)
- **操作**: AI 编写后端代码、完成前端变量替换。

### Phase 4: 自动化验收 (Validation)
1. **API 冒烟 (PS)**: 模拟请求，验证字段是否符合契约。
2. **逻辑 JUnit (Modular)**: 运行 `src/test/java/com/cpt202/backend/modules/Module-N/` 下的逻辑测试。

### Phase 5: 入口集成 (Integration)
- **操作**: 确保从 Dashboard 或 Hall 等既有入口能正确跳转。

### Phase 6: 巡检与闭环 (Inspection)
1. **用户巡检**: 手动点击浏览器，记录视觉 Bug。
2. **AI 代巡 (可选/需授权)**: 用户授权后，AI 使用浏览器子智能体自动截图、报错分析、逻辑检查。

## 3. 测试组织规范 (Feature-based Architecture)
所有的集成测试必须按照以下规则组织：
- **物理路径**: `src/test/java/com/cpt202/backend/integration/[feature_name]/`
- **命名规范**: `[VueComponentName]IntegrationTest.java` (例如 `StudentProjectDetailIntegrationTest.java`)
- **标签注解**: 使用 `@Tag("Feature:[Name]")` 标注核心功能。
- **目的**: 这种“按功能分包”的方式是演进式的，未来可以非常容易地通过“文件夹移动”操作划归到具体的业务模块中。

## 4. 给 AI 的指令原则
- **不擅自改库**: 涉及数据库变动，必须先在 Phase 2 等待用户确认。
- **测试先行**: 在说“我改完了”之前，必须展示通过 Phase 4 冒烟测试的截图/日志。
- **保护 Token**: 只有用户说“允许巡检”，才使用浏览器工具。
