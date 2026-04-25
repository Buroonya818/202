# Flow-A: 认证与资料 —— Phase 1 现状审计报告

> 生成时间: 2026-04-25  
> 覆盖范围: 注册 → 登录 → 首次资料填写 → Profile管理 → 头像/简历管理 → 退出登录

---

## 一、全量涉及文件清单

### 前端 (Vue)
| 文件路径 | 行数 | 状态 |
|---------|------|------|
| `frontend/cpt202-frontend/src/views/Login.vue` | 280 | ✅ 存在 |
| `frontend/cpt202-frontend/src/views/Register.vue` | 307 | ✅ 存在 |
| `frontend/cpt202-frontend/src/views/StudentDashboard.vue` | 140 | ✅ 存在 |
| `frontend/cpt202-frontend/src/views/StudentProfileView.vue` | 431 | ✅ 存在 |
| `frontend/cpt202-frontend/src/components/ProfileCompletionDialog.vue` | 170 | ✅ 存在 |
| `frontend/cpt202-frontend/src/router/index.js` | 113 | ✅ 存在 |
| `frontend/cpt202-frontend/src/stores/user.js` | 127 | ✅ 存在 |
| `frontend/cpt202-frontend/src/lib/api.js` | 31 | ✅ 存在 |

### 后端 (Spring Boot)
| 文件路径 | 状态 |
|---------|------|
| `backend/src/main/java/com/cpt202/backend/controller/AuthController.java` | ✅ 存在 |
| `backend/src/main/java/com/cpt202/backend/service/AccountService.java` | ✅ 存在 |
| `backend/src/main/java/com/cpt202/backend/entity/Account.java` | ✅ 存在 |
| `backend/src/main/java/com/cpt202/backend/entity/Student.java` | ✅ 存在 |
| `backend/src/main/java/com/cpt202/backend/entity/Teacher.java` | ✅ 存在 |
| `backend/src/main/java/com/cpt202/backend/dto/auth/*` | ✅ 存在 (8个DTO) |
| `backend/src/main/java/com/cpt202/backend/repository/AccountRepository.java` | ✅ 存在 |
| `backend/src/main/resources/application.yml` | ✅ 存在 |

---

## 二、功能实现度矩阵

| 功能点 | 前端实现 | 后端实现 | 整体状态 | 关键问题 |
|--------|---------|---------|---------|---------|
| 用户注册 | ✅ 表单+校验 | ✅ API完整 | ⚠️ 可用但有缺陷 | major无校验；phone/email唯一性校验逻辑怪 |
| JWT登录 | ✅ 完整 | ✅ API完整 | ⚠️ 可用但有缺陷 | 硬编码测试账号；登录后未校验资料完整度 |
| 首次登录强制填资料 | ⚠️ 弹窗存在但字段不全 | ⚠️ 复用updateProfile | ⚠️ 半成品 | **弹窗字段与Profile页必填字段不重叠** |
| 资料查看与编辑 | ✅ UI完整 | ✅ API完整 | 🔴 有严重Bug | **saveProfile可能清空identity/username** |
| 头像上传 | ⚠️ 前端有裁剪UI | ❌ 无专用上传接口 | 🔴 不可用 | 前端传base64，后端只接受URL字符串 |
| 简历上传 | ⚠️ 前端有上传UI | ⚠️ 有接口但逻辑错误 | 🔴 严重不一致 | **后端每次只保留最新一份，与前端"多简历"矛盾** |
| 简历删除 | ❌ 无按钮 | ❌ 无接口 | ❌ 未实现 | 完全缺失 |
| 简历设默认 | ❌ 无按钮 | ❌ 无接口 | ❌ 未实现 | 完全缺失 |
| 退出登录 | ✅ 前端清除状态 | ⚠️ 仅返回成功 | ⚠️ 可用但有缺陷 | Token未失效，仅客户端删除 |
| 密码找回(密保) | ✅ UI+API | ✅ API完整 | ✅ 可用 | - |

**图例**: ✅ 完成 | ⚠️ 有缺陷/可用 | 🔴 严重问题 | ❌ 未实现

---

## 三、前后端契约一致性检查

### 3.1 简历存储：前端期望 vs 后端实际

**前端期望**（从UI和Store推断）：
- 学生可上传多份简历（页面显示列表，且有"最多5份"的提示）
- 每份简历可预览、删除、设为默认
- `resumeLinks` 是数组，每项包含文件名、上传时间等元数据

**后端实际**：
- `Student.resumeLinks`: JSON数组，`@Size(max=10)`（数据库允许10份）
- `Student.resumeMetadata`: JSON数组，存储文件名/时间/大小
- **但 `AccountService.uploadStudentResume()` 的逻辑是：每次上传新文件 → 将 `resumeLinks` 和 `resumeMetadata` 清空 → 只放入最新一条**

**结论**: 🔴 **前后端严重不一致**。前端做多简历展示，后端做单文件覆盖。必须二选一统一。

### 3.2 头像存储：前端期望 vs 后端实际

**前端实际**：
- 使用 `vue-cropper` 裁剪后，生成 **base64 Data URL**（如 `data:image/jpeg;base64,/9j/4AAQ...`）
- 将 base64 字符串直接放入 `avatarUrl` 字段，通过 `POST /auth/profile` 以JSON提交

**后端实际**：
- `Student.avatarUrl`: `@Lob`, `columnDefinition="CLOB"`，存储字符串
- **没有 `/auth/profile/avatar` 的多文件上传接口**
- `updateProfile` 直接把 `avatarUrl` 字符串存入数据库

**结论**: ⚠️ **功能上能跑通**，但 base64 存在隐患：
1. 大图片的 base64 体积膨胀约33%，可能超出JSON请求体限制
2. H2 CLOB 字段虽大，但长期存 base64 不是最佳实践
3. 与其他文件（resume）的存储方式不一致

### 3.3 资料"完整度"定义：前端多处不一致

| 来源 | 判定条件 | 要求的字段 |
|------|---------|-----------|
| `ProfileCompletionDialog.vue` | `name && department && major && grade` | 姓名、院系、专业、年级 |
| `userStore.checkStudentProfileComplete()` | `name && department && major && grade` | 同上 |
| `StudentProfileView.vue` 表单校验 | `name && studentNo && email && phone` | 姓名、学号、邮箱、手机 |
| PBI-S101 文档要求 | `真实姓名、学号、院系、专业、年级` | 姓名、学号、院系、专业、年级 |

**结论**: 🔴 **三处定义都不一致**。这导致：用户在弹窗填完4项后以为资料完善，实际上申请时可能缺少学号/邮箱/手机。

---

## 四、关键Bug清单（按优先级排序）

### P0 —— 阻塞级（必须修复，否则功能不可用或数据损坏）

#### Bug-P0-001: saveProfile 可能清空用户身份状态
- **位置**: `StudentProfileView.vue` 第 ~380 行 `saveProfile()` 方法
- **现象**: 保存Profile成功后执行 `userStore.setUserInfo(data)`，如果后端 `POST /auth/profile` 返回的 `data` 不包含 `identity`/`username`，则 `userStore` 中的这两个字段会被清空为 `''`
- **后果**: 
  1. 侧边栏头像旁显示空白名字
  2. `isProfileComplete` 因 identity 为空而进入 else 分支被设为 `true`
  3. 刷新后路由守卫无法识别角色，可能跳错页面或无限重定向
- **根因**: `userStore.setUserInfo` 使用 `info.identity ?? ''` 的默认空值逻辑，应改为保留旧值

#### Bug-P0-002: 资料完整度定义不一致导致"假完善"
- **位置**: `ProfileCompletionDialog.vue` + `userStore.checkStudentProfileComplete()` + `StudentProfileView.vue`
- **现象**: 弹窗只要求填 name/department/major/grade，填完 `isProfileComplete=true`，但申请项目时后端或Profile页要求 studentNo/email/phone
- **后果**: 用户被弹窗放行后，以为自己资料已完善，实际缺少关键信息
- **修复方向**: 统一完整度定义。建议以 PBI-S101 文档为准：`name + studentNo + department + major + grade`

#### Bug-P0-003: 后端简历上传实际为"单文件覆盖"，与前端多简历UI矛盾
- **位置**: `AccountService.uploadStudentResume()` 第 ~380 行
- **现象**: 每次上传新简历，后端执行 `resumeLinks.clear()` 然后 `add(newLink)`，数据库始终只有1条
- **后果**: 用户上传第2份简历时，第1份从数据库消失（但文件还留在磁盘）
- **修复方向**: 二选一：
  - 方案A（推荐）: 后端改为真正的多简历追加逻辑，支持删除、设默认
  - 方案B: 前端改为单文件替换UI，与后端对齐（但违背产品需求）

### P1 —— 严重级（影响体验或安全）

#### Bug-P1-001: 登录页硬编码测试账号明文
- **位置**: `Login.vue` 模板底部
- **现象**: 页面直接显示 `kanon.zhang24 / Password123!`
- **修复方向**: 删除硬编码，改为开发环境变量控制或文档说明

#### Bug-P1-002: 401拦截器使用 `window.location.href` 刷新页面
- **位置**: `frontend/cpt202-frontend/src/lib/api.js`
- **现象**: Token过期时直接 `window.location.href = '/login'`，丢失所有组件状态、未保存表单、路由历史
- **修复方向**: 改为 `router.replace('/login')` 并携带 `?redirect=` 参数

#### Bug-P1-003: 头像 base64 直存数据库
- **位置**: `StudentProfileView.vue` 裁剪逻辑 + `AccountService.updateProfile()`
- **现象**: 裁剪后的图片以 base64 Data URL 形式直接存入 `avatarUrl` 字段
- **风险**: 大图超出请求体限制；H2 CLOB 虽能存但性能差；与其他文件上传方式不一致
- **修复方向**: 新增 `POST /auth/profile/avatar` 接口，前端上传 Blob/File，后端存到 `uploads/avatars/`，数据库只存路径

#### Bug-P1-004: 简历上传后旧文件未清理
- **位置**: `AccountService.uploadStudentResume()`
- **现象**: 每次生成新UUID文件名保存，旧PDF仍留在 `uploads/resumes/`
- **后果**: 磁盘泄漏
- **修复方向**: 删除旧 `resumeLinks` 对应的物理文件后再写入新文件

#### Bug-P1-005: `ProfileUpdateRequestDTO` 缺少 `skills` 字段
- **位置**: DTO 定义
- **现象**: Student实体有 `skills`（JSON列表），但Profile更新接口不接收skills
- **后果**: 学生无法更新技能标签

### P2 —— 一般级（体验优化）

#### Bug-P2-001: 注册页 `major` 缺少 required 校验
- **位置**: `Register.vue` 的 `rules` 对象
- **现象**: 学生身份时 major 输入框显示，但未加入表单校验规则

#### Bug-P2-002: 弹窗提交后无引导文案
- **位置**: `ProfileCompletionDialog.vue`
- **现象**: 用户填完弹窗后不知道自己还可以去Profile页完善更多信息

#### Bug-P2-003: `logout` 后端无Token黑名单
- **位置**: `AuthController.logout()` + `AccountService.logout()`
- **现象**: 仅返回成功消息，Token在过期前仍有效
- **备注**: 对于H2+JWT的简单项目，可接受。如要修复需引入Token黑名单表或Redis

---

## 五、数据模型速查

### Student 表（与Flow-A相关字段）
```
student_id (PK, Long)
name (String, NOT NULL)
department (String, NOT NULL)
major (String)
grade (Enum: FRESHMAN, SOPHOMORE, JUNIOR, SENIOR, GRADUATE)
student_no (String)
contact_address (String)
phone (String)
email (String)
avatar_url (CLOB)        ← 存URL或base64字符串
profile_summary (String, length=500)
resume_links (JSON, max=10)      ← 字符串数组
resume_metadata (JSON)           ← 对象数组 {fileName, fileUrl, uploadedAt, size, isDefault}
skills (JSON)                    ← 字符串数组
created_at / updated_at
```

### Account 表（与Flow-A相关字段）
```
account_id (PK, Long)
username (String, NOT NULL, unique, length=50)
password (String, NOT NULL)
email (String, unique, @Email)
phone (String, 正则校验)
identity (Enum: STUDENT, TEACHER, ADMIN)
student_id (FK) / teacher_id (FK)
security_questions (JSON Map)
is_active (Boolean, default=true)
preferred_language (Enum, default=ENGLISH)
failed_login_attempts (Int, default=0)
password_hint_keyword (String)
```

---

## 六、现有API端点速查

| 方法 | 端点 | 用途 | 状态 |
|------|------|------|------|
| POST | `/api/auth/register` | 注册 | ✅ |
| POST | `/api/auth/login` | 登录 | ✅ |
| GET | `/api/auth/me` | 获取当前用户信息 | ✅ |
| POST | `/api/auth/profile` | 更新个人资料 | ⚠️ 有P0 Bug |
| POST | `/api/auth/profile/resume` | 上传简历PDF | 🔴 单文件覆盖逻辑 |
| POST | `/api/auth/security-questions` | 设置密保 | ✅ |
| GET | `/api/auth/security-questions/{loginId}` | 获取密保问题 | ✅ |
| POST | `/api/auth/reset-password` | 重置密码 | ✅ |
| POST | `/api/auth/logout` | 退出 | ⚠️ Token未失效 |

**缺失的API**（前端需要但后端没有）：
- `DELETE /api/auth/profile/resumes/{resumeId}` —— 删除简历
- `POST /api/auth/profile/resumes/{resumeId}/default` —— 设为默认简历
- `POST /api/auth/profile/avatar` —— 上传头像（多文件）

---

## 七、交互元素清单（Interaction Mapping）

### Login.vue
| 元素 | 当前实现 | 缺失 |
|------|---------|------|
| 账号输入框 | ✅ | - |
| 密码输入框（显隐切换） | ✅ | - |
| Sign In 按钮 | ✅ | - |
| 3次失败显示密码提示 | ✅ | - |
| 跳转注册链接 | ✅ | - |
| 记住我 | ❌ 未实现 | - |
| 密码找回入口 | ❌ 未实现 | 只有重置页，但登录页无入口 |
| 测试账号提示 | 🔴 硬编码明文 | 需移除或环境变量化 |

### Register.vue
| 元素 | 当前实现 | 缺失 |
|------|---------|------|
| username / email / phone | ✅ | - |
| password / confirmPassword | ✅ | - |
| passwordHintKeyword | ✅ | - |
| identity 单选 | ✅ | - |
| name / department / major(学生) | ✅ | major无校验 |
| 注册协议勾选 | ❌ 未实现 | - |
| 邮箱验证流程 | ❌ 未实现 | - |

### ProfileCompletionDialog.vue
| 元素 | 当前实现 | 缺失 |
|------|---------|------|
| 不可关闭弹窗 | ✅ | - |
| name 输入 | ✅ | 默认预填充username，可能不是真实姓名 |
| department 输入 | ✅ | - |
| major 输入（学生） | ✅ | - |
| grade 下拉（学生） | ✅ | - |
| **studentNo** | ❌ 未实现 | PBI-S101要求必填 |
| 保存按钮 | ✅ | - |
| 保存后引导去完善更多 | ❌ 未实现 | - |

### StudentProfileView.vue
| 元素 | 当前实现 | 缺失 |
|------|---------|------|
| 基本信息表单 | ✅ | - |
| 个人简介 textarea | ✅ | 有默认文案"Turns coursework..."需删除 |
| 头像编辑/裁剪弹窗 | ✅ | - |
| 头像删除按钮 | ✅ | - |
| 简历上传（仅PDF, ≤5MB） | ✅ | - |
| 简历列表展示 | ⚠️ 有UI但后端只存1条 | - |
| **简历删除** | ❌ 无按钮 | 完全缺失 |
| **简历设为默认** | ❌ 无按钮 | 完全缺失 |
| 底部保存/取消按钮 | ✅ | - |
| email格式校验 | ❌ 前端无正则 | - |
| studentNo格式校验 | ❌ 前端无校验 | - |

---

*报告完成。基于此报告，下一步进入 Phase 2: 蓝图确认（PBI重写）。*
