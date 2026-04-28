# Phase 2 任务表 - TeacherDashboard 门户迁移

# 请在此文件上标注你的确认意见，然后告知 AI 开始 Phase 3

> 状态：**等待你的批准**  
> 更新时间：2026-04-18  
> 相关视图：`TeacherDashboard.vue`, `TeacherWelcomeView.vue`

---

## 你需要确认的决策

### ❓ Q1：关于增量迁移的范围
> 策略是“先换皮，后换瓤”。本次 Phase 3 是否仅替换外壳和首页，保持其他子页面（如 Applications）仍指向旧版代码？

- [ ] ✅ 批准：按增量方式，先稳住入口，子页面后续分批替换。（选择这个）
- [ ] ❌ 否决：要求一次性将所有 `src/views/teacher/` 下的新文件全部上线。

### ❓ Q2：关于 `GET /flow/teacher/dashboard` 的 DTO 契约
> 首页渲染依赖以下核心字段，请确认后端是否已按照此结构返回：

```json
{
  "teacher": { "name": "...", "department": "..." },
  "summary": { "totalOffers": 0, "totalAccepted": 0 },
  "applications": [{"status": "...", "applyTime": "..."}],
  "projects": [{"title": "...", "currentMembers": 0, "capacity": 0}]
}
```

- [ ] ✅ 契约一致。
- [ ] ❌ 需要调整字段名：___________

### ❓ Q3：关于旧文件的处理时机
- [ ] ✅ 确认在 Phase 5 集成验证通过后，由 AI 物理删除 `src/views/` 下的旧文件。（只删除 TeacherDashboard.vue 和 TeacherWelcomeView.vue）
- [ ] ❌ 暂不删除，保留作为备份。

---

## 任务表（Phase 3 执行顺序）

| # | 任务 | 依赖 | 状态 |
|---|---|---|---|
| T1 | 修改 `router/index.js` 指向新版 Shell 与 WelcomeView | Q1 | `[ ]` |
| T2 | 移除 `TeacherWelcomeView.vue` 中对 `teacherDemoData` 的所有引用 | — | `[ ]` |
| T3 | 修改 `TeacherWelcomeView.vue` 中的 `DEMO_MODE` 为 `false` | T2 | `[ ]` |
| T4 | 优化 `fetchDashboard` 的 Catch 逻辑，移除 fallback 到 Mock | T3 | `[ ]` |
| T5 | 编写 `phase4_smoke_test.ps1` 冒烟测试脚本 | Q2 | `[ ]` |

---

## MVP 范围与验收标准

- [ ] **视觉层面**：侧边栏必须呈现 Projex 品牌 Logo 和黑色/米色调的玻璃拟态风格。
- [ ] **数据层面**：首页 Dashboard 必须能实时渲染出当前账号名下的真实申请动态。
- [ ] **流程层面**：通过侧边栏点击能无缝进入旧版的子业务页面。


补充，这里的全局最近动态板块里的查看申请中心删除掉