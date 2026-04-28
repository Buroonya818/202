# 工作流说明 - CPT202 项目

本文件夹用于管理每个前端页面的「静态 Vue → 全栈集成」工作流文档。

## 文件夹结构

```
工作流/
├── README.md                        ← 本文件，流程总体说明
├── _template/
│   └── smoke_test_template.ps1      ← 通用 PowerShell 测试模板（含认证）
└── [页面名]/
    ├── phase1_analysis.md           ← Phase 1: AI 分析报告（接口清单 + Mock清单）
    ├── phase2_tasks.md              ← Phase 2: 你确认后的任务表
    ├── phase4_smoke_test.ps1        ← Phase 4: 此页面专属 API 测试脚本
    ├── phase4_smoke_report.md       ← Phase 4: AI 自动测试结果
    └── phase5_bug_report.md         ← Phase 5: 你的人工巡检 Bug 报告（填模板）
```

## 工作流阶段速查

| 阶段 | 执行者 | 耗时 | 产出 |
|---|---|---|---|
| Phase 1: Vue 分析 | AI | 2 分钟 | phase1_analysis.md |
| Phase 2: 你审阅确认 | **你** | 5 分钟 | phase2_tasks.md 批注 |
| Phase 3: 后端编码 | AI | 自动 | Java 代码 |
| Phase 4: API Smoke Test | AI (PowerShell) | 30 秒 | phase4_smoke_report.md |
| Phase 5: 人工巡检 | **你** | 10-20 分钟 | phase5_bug_report.md |
| Phase 6: Bug 修复 | AI | 自动 | 代码更新 |

## 关键约定

- 🚨 **新建数据库表必须先问你确认**，不自动创建
- 🔑 测试账号统一用学生 `kanon.zhang24 / Password123!`，教师账号见 init-data.json
- 📍 API 路径约定：学生端 `/api/flow/student/...`，通知 `/api/notices/...`
- 🛠️ Smoke Test 运行：在项目根目录执行 `powershell -ExecutionPolicy Bypass -File 工作流\[页面名]\phase4_smoke_test.ps1`
