# Phase 4 冒烟测试报告 - ApplicationInterviewFlowFix

> 执行时间：2026-04-27
> 执行环境：`http://localhost:8082` 独立 smoke 后端
> 数据源：`backend/data/appdb_smoke_phase`

## 1. 执行方式

- 使用独立 smoke 实例启动后端，避免污染 `8080` 主数据库。
- 使用自动化脚本 `workflow/ApplicationInterviewFlowFix/phase4_smoke_test.ps1` 走完整链路。
- 教师固定账号：
  - `prof.sun` / `Password123!`
  - `prof.wang` / `Password123!`
- 学生账号由脚本从 seed users 中动态选择两名“尚未接受 Offer 且当前无 active application”的账号。
- 本次实际执行使用：
  - accepted-offer student：`zoe.liu24`
  - interview-pending student：`felix.gao24`
- 通过 API 走完整链路，而不是只做编译检查。

## 2. 实际执行场景

1. 学生分别向 `prof.sun` 与 `prof.wang` 的项目提交申请。
2. 教师 `prof.sun` 对申请执行排期校验：
   - 重复候选时段
   - 超过 5 个候选时段
   - 线上模式缺少会议链接
   - 合法排期发送
3. 学生查询申请列表，确认面试信息已回显：
   - `interviewMode=online`
   - `interviewLocationOrLink=https://meeting.example/sun`
   - `interviewSlots` 正确返回 2 个候选时段
4. 学生接受面试时段。
5. 教师发出 Offer。
6. 学生接受 Offer。
7. 验证学生接受 Offer 后：
   - 学生 summary 中 `hasAcceptedOffer=true`
   - `activeApplicationCount=0`
   - `applicationSlotLimit=0`
8. 验证教师列表过滤：
   - `prof.sun` 的该申请不再出现在处理列表中
   - `prof.wang` 侧被自动关闭的申请也不再出现在处理列表中
9. 验证非法流转：
   - 教师尝试对已 `ACCEPTED` 申请执行 Reject，后端返回 400

## 3. 结果

- PASS：重复候选时段被拒绝，返回 `Duplicate interview slots are not allowed`
- PASS：超过 5 个候选时段被拒绝，返回 `No more than 5 candidate interview slots are allowed`
- PASS：线上面试缺少会议链接被拒绝，返回 `Online interviews require a meeting link`
- PASS：合法排期可正常发送
- PASS：学生端接口能拿到真实面试模式、会议链接、候选时段
- PASS：学生接受 Offer 后，学生 summary 正确锁定申请入口
- PASS：教师 dashboard 处理列表不再返回 `ACCEPTED`
- PASS：学生接受其他教师 Offer 后，另一位教师侧自动关闭的 `REJECTED` 申请不再出现在处理列表
- PASS：后端拒绝对已 `ACCEPTED` 申请再次 Reject，返回 `Accepted applications cannot be rejected now`
- PASS：PowerShell 全链路冒烟汇总为 `PASS: 18 | WARN: 0 | FAIL: 0`
- PASS：后端集成测试 `ApplicationInterviewFlowFixIntegrationTest` 执行通过

## 4. Browser UI Smoke

UI smoke was executed on 2026-04-27 with a temporary frontend on `http://127.0.0.1:5174`
proxying to the isolated `8082` backend. Browser automation script:
`workflow/ApplicationInterviewFlowFix/phase4_browser_smoke_test.mjs`

- PASS: student hall shows the accepted-offer banner for `zoe.liu24`
- PASS: student favorites shows the accepted-offer banner for `zoe.liu24`
- PASS: student offer page shows real interview mode, meeting link, and candidate slots for `felix.gao24`
- PASS: teacher applications page for `prof.sun` hides terminal applications and keeps only the active processing item
- PASS: teacher schedule UI blocks duplicate shortcut slots
- PASS: teacher schedule UI blocks a sixth candidate slot
- PASS: teacher schedule UI blocks online submit without meeting link
- PASS: teacher schedule UI blocks offline submit without location

## 5. Remaining Gaps

- No standalone frontend component/unit test suite was added in this round.
- Browser automation was executed through Edge CDP on one Chromium-based browser path; no cross-browser exploratory regression was run.
