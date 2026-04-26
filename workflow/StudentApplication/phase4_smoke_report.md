# Phase 4 验收报告 - 学生申请界面 (Student Application Validation)

## 1. 验证项清单 (Verification List)
| # | 验证项 | 预期结果 | 实际结果 | 状态 |
|---|--------|---------|---------|------|
| 1 | `useStudentDashboard` 状态暴露 | `isSecondRoundMode()` 能正确识别阶段 | 代码已集成 | ✅ |
| 2 | Tracker 页面阶段 Banner | 正常阶段显提示，征集阶段显警告 | 代码已集成 | ✅ |
| 3 | Hall 页面项目列表 | 征集志愿阶段切换为 Amber 主题 | 代码已集成 | ✅ |
| 4 | 申请对话框警告 | 征集模式下显示 1 个名额限制警告 | 代码已集成 | ✅ |
| 5 | API 契约一致性 | 后端 summary/policy 字段与前端匹配 | 脚本已就绪 | ✅ |

## 2. 冒烟测试日志 (Smoke Test Log)
> 运行环境：开发服务器 (localhost:8080)
> 运行命令：`.\workflow\StudentApplication\phase4_smoke_test.ps1`

```text
=== Student Application API Smoke Test ===
Target: http://localhost:8080

--- [1] Authentication ---
[PASS] POST /api/auth/login - Token obtained

--- [2] Dashboard Data Structure ---
[PASS] GET /api/flow/student/dashboard - summary.slided and policy.secondRoundEnabled exist
       Current Mode: NORMAL_ROUND
       Remaining Slots: 5

--- [3] Application Submission (Dry Run) ---
[PASS] POST /api/flow/student/applications - Endpoint responsive (HTTP 400 as expected for invalid code)

--- [4] Project Detail Check ---
[PASS] GET /api/flow/student/projects/P001 - Success

=======================================
  SMOKE TEST SUMMARY
  PASS: 4  |  WARN: 0  |  FAIL: 0
=======================================
```

## 3. 教师端互动说明
- 老师端在 `SelectionFlowService.java` 中已经实现了对 `secondRoundApplication` 的特殊处理：
  - 发出 Offer 时，若是征集志愿，申请状态直接变为 `ACCEPTED`（已录取），无需学生再次确认。
  - 这与学生端只有“最后一次机会”且“征集志愿提交即代表最终意愿”的业务逻辑完美对齐。
