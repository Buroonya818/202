# Phase 3 代码变更记录 - 往届优秀作品展示板块 (Past Showcase)

## 1. 前端改动

### 1.1 `frontend/cpt202-frontend/src/views/SharedShowcaseView.vue`
- 将展示卡片主键统一为 `project.projectCode`，避免依赖不存在或不稳定的 `id` 字段。
- 点赞按钮改为真实后端交互：
  - `POST /api/flow/showcase/{projectCode}/like`
  - `DELETE /api/flow/showcase/{projectCode}/like`
- 新增乐观更新与提交中禁用态，避免重复点击导致 UI 抖动。
- 展示页详情跳转改为按身份决定：
  - 学生：`student-project-detail`
  - 教师：`teacher-project-detail`
- 请求失败时补充 toast 提示，避免静默失败。

### 1.2 `frontend/cpt202-frontend/src/views/StudentProjectDetailView.vue`
- 复用为教师只读详情页。
- 新增身份判断：教师进入同一详情页时不展示 Q&A 区域，也不请求提问列表。
- 保持项目详情与海报展示逻辑一致，减少重复视图。

### 1.3 `frontend/cpt202-frontend/src/router/index.js`
- 补充教师端详情路由：
  - `/teacher/projects/:projectCode`
  - `name: teacher-project-detail`
- 复用 `StudentProjectDetailView.vue` 作为教师端只读详情页。

## 2. 后端改动

### 2.1 `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`
- `GET /api/flow/showcase` 接口补充当前登录人上下文，改为通过 `getCurrentAccountId(request)` 进入服务层。
- 新增真实点赞接口：
  - `POST /api/flow/showcase/{projectCode}/like`
  - `DELETE /api/flow/showcase/{projectCode}/like`

### 2.2 `backend/src/main/java/com/cpt202/backend/dto/flow/ShowcaseDashboardResponse.java`
- `ProjectCard` 新增 `liked` 字段，供前端正确渲染“已喜欢”状态与筛选。

### 2.3 `backend/src/main/java/com/cpt202/backend/repository/ProjectLikeRepository.java`
- 新增点赞仓储，支持：
  - 查询当前账号是否已点赞
  - 查询账号已点赞项目集合
  - 统计项目点赞数
  - 删除点赞关系

### 2.4 `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
- `getShowcaseDashboard(...)` 改为接收当前账号 ID，用于返回用户级 `liked` 状态。
- 优秀作品逻辑下沉到后端：
  - 按 `academicYear` 分组
  - 每年按点赞数排序
  - 动态计算每年 Top 5% 项目并返回 `isExcellent`
- 新增 `likeShowcaseProject(...)` 与 `unlikeShowcaseProject(...)`。
- 点赞/取消点赞后同步刷新 `project.likesCount`。
- 修复改动过程中误断裂的 `requestSecondRound(...)` 方法定义，恢复后端源码完整性。

## 3. 验证结果

### 3.1 前端
- 命令：`npm --prefix "D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend" run build`
- 结果：通过

### 3.2 后端
- 命令：`./backend/mvnw -f "D:/01_Workspace/code/CPT202-Group-Work/backend/pom.xml" -DskipTests compile`
- 结果：通过

### 3.3 受环境影响的未完成项
- 命令：`./backend/mvnw -f "D:/01_Workspace/code/CPT202-Group-Work/backend/pom.xml" test`
- 结果：未完成
- 原因：Maven 在拉取 `maven-surefire-plugin` 相关依赖时出现远端握手中断，属于依赖下载/网络问题，不是当前业务代码编译错误。

## 4. 当前结论
- 点赞能力已从前端假交互改为后端真实持久化。
- 教师端已可进入同一项目详情页，并保持只读。
- “优秀作品”已按用户确认迁移为后端按年度动态计算 Top 5% 的单一来源逻辑。
