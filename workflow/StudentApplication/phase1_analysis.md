# Phase 1 分析报告 - 学生申请界面 (Student Application Interface)

## 1. 交互元素清单 (Interaction Mapping)
| 元素 | 触发事件 | 技术路径 | 用户视角 (User Perspective) | 当前状态 |
|------|---------|---------|---------------------------|---------|
| 立即申请 (Hall) | click | 打开申请对话框 | 学生看到心仪项目，想发起申请 | ✅ 功能已实现 |
| 确认提交 (Dialog) | click | POST `/api/flow/student/applications` | 学生确认投递简历和动机 | ✅ 功能已实现 |
| 撤回申请 (Tracker) | click | POST `/api/flow/student/applications/{id}/withdraw` | 学生改变主意，想腾出申请位 | ✅ 功能已实现 |
| 查看项目 (Tracker) | click | 路由跳转到详情页 | 学生想再次确认项目细节 | ✅ 功能已实现 |
| 申请概览卡片 | - | 展示 `summary` 数据 | 学生想知道自己还有几个坑位 | ⚠️ 逻辑正确但视觉表达单一 |
| 征集志愿模式切换 | - | 基于 `dashboard.summary.slided` | “滑档”学生进入二次机会模式 | ❌ 前端缺乏显式的 UI 提示 |

## 2. API 接口清单
| # | 路径 | 方法 | 参数 | 期望返回 | 后端状态 |
|---|------|------|------|---------|---------|
| 1 | `/api/flow/student/dashboard` | GET | - | 包含 projects, applications, summary | ✅ 已存在 |
| 2 | `/api/flow/student/applications` | POST | projectCode, motivation, etc. | Void | ✅ 已存在 |
| 3 | `/api/flow/student/applications/{id}/withdraw` | POST | - | Void | ✅ 已存在 |

### 路径冲突检查
- 无明显冲突。

## 3. Mock / 假数据清单
| 位置 | 内容 | 解决方案 |
|------|------|---------|
| `StudentTrackerView.vue` | Recent Updates (部分) | 目前代码中是 slice 前三个申请，比较生硬，可根据后端日志优化 |

## 4. 数据库依赖分析
### 已有数据（无需新建表）
| 表 | 用途 | 所需字段 |
|----|------|---------|
| `application` | 存储申请记录 | `application_id`, `project_code`, `status`, `second_round_application` |
| `system_policy_settings` | 控制全局开关 | `second_round_enabled` |

## 5. 任务表草稿
- [ ] T1: 在 `StudentTrackerView` 增加“当前阶段”标识（正常志愿 vs 征集志愿）。
- [ ] T2: 优化 `StudentHallView` 的顶部提示，告知学生当前是否处于征集志愿阶段。
- [ ] T3: 在申请限制达到上限时，提供更友好的文案提示（区分正常 5 个和征集 1 个）。
- [ ] T4: 增强“滑档 (Slided)”状态的视觉表现，引导学生进入征集志愿。

## Phase 2 你需要确认的问题
- [ ] **Q1**: 正常志愿和征集志愿是否共用同一个“名额”统计？（后端逻辑是正常 5 个，征集 1 个，且互斥）
- [ ] **Q2**: UI 上是否需要一个明显的倒计时或阶段说明文案？
- [ ] **Q3**: “滑档”学生在征集志愿阶段，是否应该在项目大厅看到特殊的“征集专用”标识？
