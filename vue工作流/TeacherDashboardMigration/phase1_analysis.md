# Phase 1 分析报告 - 教师端门户 (外壳 + 欢迎页)

> 生成时间：2026-04-18  
> 分析文件：  
> 1. `src/views/teacher/TeacherDashboard.vue` (外壳容器)  
> 2. `src/views/teacher/TeacherWelcomeView.vue` (默认首页内容)  
> 状态：**全量交互倒推完成 (包含子页面按键)**

---

## 1. 交互元素全量清单 (Comprehensive Interaction Mapping)

### 1.1 外壳容器层 (TeacherDashboard.vue)
| 序号 | 页面元素 | 用户操作 | 用户体验描述 (User Perspective) | 技术映射 (Technical Action) |
|---|---|---|---|---|
| 1 | **侧边栏导航项** | 点击“仪表盘/申请...” | 用户希望切换到不同的功能模块。点击后，侧边栏对应项变色，中心区域内容即刻更新。 | `@click="router.push(item.path)"` |
| 2 | **个人头像区域** | 点击头像/姓名 | 用户想修改个人设置或退出系统。点击后，右侧弹出下拉式操作菜单。 | `el-dropdown` (trigger: click) |
| 3 | **下拉菜单：设置** | 点击“设置” | 用户进入身份偏好中心。页面跳转，用户开始调整语言等配置。 | `@click="router.push('/teacher/settings')"` |
| 4 | **下拉菜单：退出** | 点击“退出登录” | 用户结束工作。界面瞬间推回登录页，确保账号安全退出。 | `userStore.logout()` -> `router.push('/login')` |

### 1.2 英雄展示区 (TeacherWelcomeView.vue - Hero)
| 序号 | 页面元素 | 用户操作 | 用户体验描述 (User Perspective) | 技术映射 (Technical Action) |
|---|---|---|---|---|
| 5 | **Review applicants** | 点击按钮 | 用户看到欢迎语后，想直接处理学生申请。点击后直达申请中心。 | `@click="router.push('/teacher/applications')"` |
| 6 | **Manage projects** | 点击按钮 | 用户想查看自己发布的项目详情。点击后直达项目大厅。 | `@click="router.push('/teacher/projects')"` |
| 7 | **Settings (Hero)** | 点击按钮 | 用户在首页直接点击设置，快速进入配置页面。 | `@click="router.push('/teacher/settings')"` |

### 1.3 全局最近动态 (TeacherWelcomeView.vue - Timeline)
| 序号 | 页面元素 | 用户操作 | 用户体验描述 (User Perspective) | 技术映射 (Technical Action) |
|---|---|---|---|---|
| 8 | **查看申请中心** | 点击文字链接 | 用户想从动态区快速切换到完整的申请中心列表。 | `@click="router.push('/teacher/applications')"` |
| 9 | **动态操作按钮** (如: 查看申请/查看项目) | 点击动态条目右下角按钮 | 用户看到一条具体的动态（如“某学生提交申请”），点击按钮直接跳转到处理该动态的详情页。 | `router.push(item.actionPath)` (路径随动态类型变化) |

### 1.4 今日日程 (TeacherWelcomeView.vue - Agenda)
| 序号 | 页面元素 | 用户操作 | 用户体验描述 (User Perspective) | 技术映射 (Technical Action) |
|---|---|---|---|---|
| 10 | **查看会议链接** | 点击面试项下的按钮 | 此时正值面试时间，用户点击按钮，浏览器在新标签页打开 Zoom 或腾讯会议房间。 | `window.open(link, '_blank')` |
| 11 | **地点显示** | 视觉查阅 | 如果是线下面试，用户直接看到“SA楼348”等文字信息，无需点击。 | 静态 `{{ agenda.location }}` 渲染 |

---

## 2. 状态映射与数据驱动 (Data & State Mapping)

| 核心状态变量 | 来源 | 用户侧表现 | 变更触发交互 |
|---|---|---|---|
| `dashboard.applications` | 后端 API | 驱动“待处理申请”数字和“最近动态”列表。 | 页面加载或点击“刷新” |
| `isChinese` | Pinia Store | 决定侧边栏导航和欢迎语的语种（中/英）。 | 设置页面保存偏好 |
| `route.path` | 浏览器 URL | 决定侧边栏哪个图标是“亮”的。 | 所有路由跳转按键 |

---

## 3. 迁移结论 (Phase 1 Conclusion)

1. **依赖风险**：首页强烈依赖 `teacherDemoDashboard` 假数据或 `/flow/teacher/dashboard` 接口。若接口不稳定，会导致首页呈现大面积空白。
2. **交互完整性**：新版 Portal 提供了大量“快捷入口”（如动态区的跳转按钮），这些路径必须严格校验。
3. **缺失功能补偿**：由于确定不加 Bell 通知图标，首页的“全局最近动态”将成为教师获取最新消息的 **唯一核心窗口**，建议确保数据加载的实时性。
