# Phase 1 契约挖掘报告 - TeacherApplicationsView

## 1. 模块静默分析 (Static Analysis)

`TeacherApplicationsView.vue` 是教师端最复杂的业务核心，它不仅是“列表页”，更是一个包含四个深层工作流的综合控制台。其核心职责包括：
- **申请生命周期管理**：待审 -> 面试 -> 候补 -> 录取/拒绝。
- **项目发布**：创建新实验/研究项目的入口。
- **面试协调**：批量为学生推选空余时段。
- **档案详查**：包含简历预览与 Q&A 对齐。

---

## 2. 交互元素清单 (Interaction Mapping) —— V1.1 语义增强版

| UI 元素 | 技术路径 (Operation) | 用户视角 (User Experience/Scenario) | 涉及接口/逻辑 |
|---|---|---|---|
| **项目筛选胶囊 (Capsule)** | `activeProjectCode` 变量切换 | **“我只想看 AI 课题组的申请。”** 用户点击特定项目标签，下方列表立即过滤显示。 | 前端 Filter 逻辑 |
| **发布项目按键** | 切换 `subView` 到 `__publish__` | **“我要新开一门暑期研讨。”** 用户希望进入一个干净的表单页创建新项目。 | `subView` 状态机 |
| **全选/单选框** | `selectedIds` 数组管理 | **“这 5 个人都不错，我要批量面试。”** 用户通过勾选来锚定待处理的候选人集合。 | Vue Data Binding |
| **批量面试 (Schedule)** | 进入 `subView === 'schedule'` | **“我们要安排一次集体群面。”** 用户将选中的学生带入一个专属的面试排期配置区。 | `subView` 状态机 |
| **批量录取 (Batch Offer)** | 调用 `batchOffer` 函数 | **“面试很满意，给这些同学发 Offer。”** 选中的学生状态批量更新为已录取。 | `POST /flow/teacher/offers` |
| **导出录取名单** | 触发 `exportAdmittedStudents` | **“我需要把名单发给行政老师。”** 系统弹出一个整理好的表格快照，供用户查看或复制。 | 前端模拟导出或 `xlsx` 库 |
| **档案详情 (Profile)** | 触发 `profileVisible = true` | **“我想仔细看看这个学生的经历。”** 侧划出/全屏浮层展示该学生的简历、自我介绍及附加题回答。 | 前端组件状态 |
| **发布-添加问题** | `addAdditionalQuestion` | **“我想知道他们是否熟悉 Python。”** 用户在发布项目时增加自定义的 Q&A 字段。 | 响应式数组 Push |
| **面试-快捷填充** | `fillShortcut(value)` | **“我就这几个时间点有空。”** 用户点击预设时间（如本周五），快速填充排期表。 | 前端 Form 填充 |
| **排期确认提交** | `submitBatchSchedule` | **“好了，邀请函发出去吧。”** 将选定的多个面试时段发送给所选学生。 | `POST /flow/teacher/schedule` |

---

## 3. 接口契约定义 (DataContract Definition)

为了支持上述交互，后端需要提供/完善以下端点：

### 1. 申请决策端点 (核心)
- **URL**: `POST /flow/teacher/offers`
- **目的**: 批量处理录取或拒绝。
- **Payload**:
  ```json
  {
    "offerApplicationIds": [101, 102],
    "rejectApplicationIds": [103],
    "projectCode": "AI-2024"
  }
  ```

### 2. 面试排期端点 (新建)
- **URL**: `POST /flow/teacher/schedule`
- **目的**: 为申请记录批量发送面试邀请。
- **Payload**:
  ```json
  {
    "applicationIds": [101, 102],
    "mode": "online",
    "locationOrLink": "https://meeting...",
    "slots": ["2024-05-20 10:00", "2024-05-21 14:00"]
  }
  ```

### 3. 项目发布端点 (新建)
- **URL**: `POST /flow/teacher/projects`
- **目的**: 创建项目并设置附加问题。
- **Payload**:
  ```json
  {
    "title": "...",
    "capacity": 5,
    "additionalQuestions": ["Skills?", "Motivation?"]
  }
  ```

---

## 4. 迁移风险点 (Risk Dashboard)
- **字段对齐**：`TeacherApplicationsView` 依赖复杂的 `student` 对象嵌套。需确保后端在 `dashboard` 数据中完整返回了 `skills`, `department`, `major`, `grade` 等。
- **盲审模式逻辑**：代码中出现了 `dashboard.policy?.blindRecruiting`。在盲审开启时，需确保前端 logic 正确隐藏了学生姓名和敏感信息（后端应负责数据脱敏，前端负责 UI 遮蔽）。
- **简历预览**：目前代码中是 `mock-line`。未来需考虑如何真正预览 PDF/DOC 文档。

这里的逻辑是未来从数据库中获得，从申请的学生里获得。只不过当前数据库里没有学生的简历
