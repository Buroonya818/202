# Flow-A Auth & Profile —— Agent 接力上下文

> 生成时间: 2026-04-25  
> 当前执行阶段: Phase 3 构造实现（第一批 PBI-A001 + PBI-A002 前端修改已完成）

---

## 一、项目背景（给新Agent的速览）

- **项目**: CPT202 学术项目协作平台，Vue3 + Spring Boot + H2
- **当前工作流**: `workflow/Flow-A_auth_profile/`
- **目标**: 重写认证与资料模块（Flow-A），共8个PBI
- **PBI文档**: `phase2_tasks.md`（已按7要素模板重写）
- **现状审计**: `phase1_analysis.md`

**关键决策（用户已确认）**:
1. `isProfileComplete` = `name + studentNo + department + major + grade`（5项全非空）
2. 头像存文件系统 `uploads/avatars/`，数据库只存URL路径
3. 简历支持多份（最多5份），追加逻辑，支持删除/设默认
4. 默认头像用**文字头像**（用户名首字母），不是图片
5. 全英文界面
6. 密码找回用 `Login.vue` 内 `el-dialog` 弹窗
7. Token仅客户端清除（无黑名单）

---

## 二、已完成的修改（截至本Agent交接）

### PBI-A001: 用户注册（前端小修）
**修改文件**: `frontend/cpt202-frontend/src/views/Register.vue`
- 为学生身份增加了 `major` 字段的必填校验（validator方式，条件于 `form.identity === 'STUDENT'`）
- `el-form-item` 增加了 `prop="major"`

### PBI-A002: JWT登录与路由守卫（前端中修）
**修改文件**:
1. `frontend/cpt202-frontend/src/views/Login.vue`
   - 删除了硬编码测试账号的 `.quick-tip` div
   - 登录成功后支持 `?redirect=` 参数回跳

2. `frontend/cpt202-frontend/src/router/index.js`
   - 导入 `useUserStore`
   - `beforeEach` 守卫中增加：学生身份且 `!isProfileComplete` 时，拦截所有 `/student/*` 子路由到 `/student`（触发ProfileCompletionDialog）

3. `frontend/cpt202-frontend/src/lib/api.js`
   - 401拦截器跳转时携带 `?redirect=` 参数

**尚未验证**: 以上前端修改尚未启动项目做冒烟测试。

---

## 三、待完成的PBI清单（按依赖顺序）

### 🔴 第二批（核心地基）—— 建议下一个Agent优先做

#### PBI-A003: 首次登录强制资料填写
**前端修改**:
- `ProfileCompletionDialog.vue`:
  - 增加 `studentNo` 必填字段输入框
  - `name` 不再预填充 `username`，改为空占位提示
  - 保存成功后增加引导文案
- `userStore.js`:
  - `checkStudentProfileComplete()` 改为5项判定（加 `studentNo`）
  - 教师完整度保持 `name + department` 不变
- `StudentProfileView.vue`:
  - `completionPercent` 计算逻辑与 Store 一致
- `router/index.js`:
  - 守卫逻辑已在前一批修改，无需再改（但需验证）

**后端修改**: 无（复用现有 `POST /auth/profile`）

#### PBI-A004: Profile资料管理（含P0 Bug修复）
**前端修改**:
- `StudentProfileView.vue`:
  - 修复 `saveProfile`: 保存成功后正确合并数据到 `userStore`，**不覆盖 `identity` 和 `username`**
  - 删除个人简介默认文案 "Turns coursework into practical prototypes."
  - 增加 placeholder: "Please briefly describe your strengths and characteristics"
  - 增加 email 格式前端校验（正则）
  - 增加 studentNo 格式校验（待定规则）
  - `cancel` 按钮增加返回 Dashboard 的导航
- `userStore.js`:
  - `setUserInfo()` 防御性增强：传入对象缺少 `identity` 时保留已有值，缺少 `username` 时保留已有值

**后端修改**:
- `AccountService.updateProfile()`:
  - 增加 email / phone 唯一性校验（排除自身）
- `ProfileUpdateRequestDTO`:
  - 增加 `skills` 字段（`List<String>`）
- `AuthController.updateProfile()` 返回的 `UserInfoResponseDTO`:
  - 确保包含 `identity` 和 `username`（否则前端Store会丢失状态）

### 🔴 第三批（文件上传）

#### PBI-A005: 头像上传与管理
**关键**: 默认头像改为**文字头像**（用户名首字母），不是 `default_picture.png`

**前端**:
- `StudentProfileView.vue`: 
  - 头像编辑流程保留裁剪，但上传方式改为新的头像上传接口
  - 删除 "Delete" 头像按钮（只保留 Edit）
  - 未设置头像时显示 `el-avatar` 文字头像

**后端新建**:
- `POST /api/auth/profile/avatar`
  - MultipartFile, 限制 PNG/JPG/JPEG, ≤5MB
  - 保存到 `uploads/avatars/{accountId}_{uuid}.{ext}`
  - 更新 avatarUrl 为路径字符串
- `WebMvcConfig.java`: 确认 `/uploads/avatars/**` 映射

#### PBI-A006: 简历上传与管理（多简历）
**后端修改**:
- `AccountService.uploadStudentResume()`:
  - 改为**追加逻辑**（不清空旧数据）
  - 上限校验：≥5份时拒绝
  - 旧文件清理：删除时同步删物理文件
- **新建接口** `DELETE /api/auth/profile/resumes/{resumeId}`
- **新建接口** `POST /api/auth/profile/resumes/{resumeId}/default`

**前端修改**:
- `StudentProfileView.vue` 简历区域:
  - 显示多简历列表（文件名、日期、默认标记）
  - 操作：预览 / 设为默认 / 删除
  - 达到5份上限时上传按钮禁用
  - 删除虚假默认PDF

### 🔴 第四批（收尾）

#### PBI-A007: 退出登录
- `StudentDashboard.vue`: `logout` 调用后端 `POST /api/auth/logout`
- 清除其他缓存状态

#### PBI-A008: 密码找回
- `Login.vue`: 增加 "Forgot Password?" 链接
- 在 `Login.vue` 内用 `el-dialog` 完成找回流程（3步：输用户名 → 答密保 → 设新密码）
- 后端API已存在，只需前端串联

---

## 四、关键Bug提醒（必须优先修）

1. **Bug-P0-001**: `saveProfile` 可能清空 `identity`/`username`（PBI-A004中修复）
2. **Bug-P0-002**: `isProfileComplete` 定义不一致（PBI-A003中修复）
3. **Bug-P0-003**: 后端简历上传实际为单文件覆盖（PBI-A006中修复）

---

## 五、冒烟测试要求

按工作流框架要求，每个PBI完成后需提供 **PowerShell 冒烟测试 PASS 日志**。

建议测试方式（后端接口直接测试）:
```powershell
# 注册
Invoke-RestMethod -Uri "http://localhost:8080/api/auth/register" -Method POST -ContentType "application/json" -Body '{...}'

# 登录
$login = Invoke-RestMethod -Uri "http://localhost:8080/api/auth/login" -Method POST -ContentType "application/json" -Body '{...}'
$token = $login.data.token

# 获取用户信息
Invoke-RestMethod -Uri "http://localhost:8080/api/auth/me" -Headers @{"Authorization"="Bearer $token"}

# 更新资料
Invoke-RestMethod -Uri "http://localhost:8080/api/auth/profile" -Method POST -Headers @{"Authorization"="Bearer $token"} -ContentType "application/json" -Body '{...}'
```

---

## 六、执行建议（给下一个Agent）

1. **先验证已完成的修改**: 启动前后端，确认PBI-A001和A002的前端修改没有语法错误
2. **从PBI-A003开始**: 它是后续所有功能的前置依赖
3. **PBI-A003和A004可以合并做**: 它们都涉及 `userStore.js` 和 `ProfileCompletionDialog.vue`，一起做效率更高
4. **注意文字头像**: PBI-A005的默认头像不再是图片文件，而是Element Plus的 `el-avatar` 组件显示首字母
