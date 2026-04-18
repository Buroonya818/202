# Phase 2 任务表 - TeacherApplications 模块迁移

# 请在此文件上标注你的确认意见，然后告知 AI 开始 Phase 3

> 状态：**等待你的批准**  
> 相关视图：`teacher/TeacherApplicationsView.vue`  
> 预期目标：实现一个包含发布、审核、排期全功能的交互控制台。

---

## 1. 你需要确认的决策 (Blueprint Decisions)

### ❓ Q1：关于“写操作”接口的就绪状态
> 本模块包含 `发布项目`、`发送面试邀请`、`批量发 Offer` 三大写操作。

- [ ] ✅ **直连后端**：要求后端已实现分析报告中的 3 个主要端点。如果报错，由 AI 协助排查后端 Controller。（选择这个）
- [ ] ❌ **部分 Mock**：由于后端可能尚未完全就绪，允许对 `发布项目` 和 `排期` 功能暂时使用前端 Mock 闭环，但 `Offer/Reject` 必须走真实接口。

### ❓ Q2：关于盲审 (Blind Recruiting) 的实现深度
- [选择] ✅ **严格模式**：如果 `blindRecruiting` 为真，前端必须物理隐藏学生姓名（显示为“候选人 A”等）和学号。
  > **PDI 溯源**：对齐 [Module 8 - PBI 03: 全局盲招强制执行]。
- [ ] ❌ **宽松模式**：仅按当前 Vue 代码逻辑，如果后端返回了数据就展示，前端不额外做遮蔽逻辑。

### ❓ Q3：关于简历预览
- [选择] ✅ **维持现状**：继续使用当前的“模拟纸张 (Resume Paper)”组件，仅展示静态 Mock 文本。（选择这个）
  > **开发注记**：实现自动降级逻辑。若检测到 `selectedResumeUrl` 包含 `.pdf` 后缀则显示真实链接预览，否则降级至“模拟纸张”。
- [ ] ❌ **接入真实预览**：需要对接后端 `GET /api/files/resume/{id}` 接口。

---

## 2. 任务执行表 (Construction Roadmap)

| # | 任务 | 依赖 | 状态 | 备注 |
|---|---|---|---|---|
| T1 | 修改路由，将 `applications` 指向 `teacher/` 新目录 | — | `[ ]` | |
| T2 | 清理 `DEMO_MODE` 开关，对接 `GET /flow/teacher/dashboard` | Q1 | `[ ]` | 需确保 API 返回全量 applications |
| T3 | 实现 `batchOffer` 和 `submitDecision` 的真实 API 调用 | Q1 | `[x]` | 对接 `/flow/teacher/offers` |
| T4 | (可选) 实现 `submitBatchSchedule` 的真实/Mock 逻辑 | Q1 | `[x]` | 取决于 Q1 选择 |
| T5 | (可选) 实现 `submitPublishProject` 的真实/Mock 逻辑 | Q1 | `[x]` | 取决于 Q1 选择 |
| T6 | 编写 `phase4_smoke_test.ps1` 覆盖 4 个核心场景 | Q1, Q2 | `[x]` | 包含数据读取与状态流转 |

---

## 3. MVP 范围与验收标准 (Acceptance Criteria)

- [ ] **功能闭环**：教师能够从列表勾选学生 -> 进入面试排期工作区 -> 提交。
- [ ] **状态同步**：通过侧边栏筛选不同项目，申请列表应实时刷新。
- [ ] **异常处理**：API 报错时应有清晰的 `ElMessage` 提示。
- [ ] **Phase 4 必须提供 PowerShell 冒烟测试 PASS 记录**
