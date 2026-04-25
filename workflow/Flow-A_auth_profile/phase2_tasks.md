# Flow-A: 认证与资料 —— Phase 2 蓝图确认 (PBI重写)

> 基于 Phase 1 现状审计报告编写  
> 每个PBI遵循7要素模板：背景与现状 / 用户故事 / 页面&组件拆解 / 交互&状态设计 / 数据契约 / 验收标准 / 依赖与风险

---

## PBI-A001: 用户注册

### 1. 背景与现状
- **当前状态**: 注册页UI完整，基本功能可用，但存在校验缺陷。
- **涉及文件**:
  - 前端: `frontend/cpt202-frontend/src/views/Register.vue`
  - 后端: `backend/src/main/java/com/cpt202/backend/controller/AuthController.java`（`register`方法）
  - 后端: `backend/src/main/java/com/cpt202/backend/service/AccountService.java`（`register`方法）
  - 后端: `backend/src/main/java/com/cpt202/backend/dto/auth/RegisterRequestDTO.java`
- **参考**: 无

### 2. 用户故事
作为一名新用户，我希望通过填写基本信息完成注册，以便后续登录系统。

### 3. 页面/组件拆解
- **修改** `Register.vue`:
  - 为学生身份增加 `major` 必填校验
  - 注册协议勾选框（非阻塞，可先UI占位）
- **无需修改**后端API结构，当前 `POST /api/auth/register` 已满足字段需求

### 4. 交互与状态设计
| 步骤 | 用户操作 | 系统响应 | 异常处理 |
|------|---------|---------|---------|
| 1 | 填写表单 | 实时前端校验 | 字段不符合规则时标红提示 |
| 2 | 选择 identity=STUDENT | 显示 name/department/major 字段 | - |
| 3 | 点击 Create Account | 调用注册API | 用户名/邮箱已存在 → 提示具体字段 |
| 4 | 注册成功 | 1秒后自动跳转登录页 | - |

**表单校验规则**:
| 字段 | 规则 |
|------|------|
| username | 必填, 长度 3-50, 仅字母/数字/下划线/点 |
| email | 必填, 合法邮箱格式 |
| phone | 必填, 中国大陆或国际手机号格式 |
| password | 必填, 长度 ≥8, 包含大小写字母+数字+特殊字符 |
| confirmPassword | 必填, 必须与 password 一致 |
| passwordHintKeyword | 必填, 长度 ≥2 |
| identity | 必填, STUDENT / TEACHER |
| name | 必填, 长度 2-50 |
| department | 必填 |
| major | **STUDENT身份时必填** |

### 5. 数据契约
- **接口**: `POST /api/auth/register`
- **请求 Body**: `RegisterRequestDTO`（现有结构已满足，无需修改）
- **响应 200**: `RegisterResponseDTO`（accountId, username, identity, isActive）
- **响应 400**: `{"message": "Username already exists"}` 或类似字段级错误

### 6. 验收标准
- [ ] 学生注册时 `major` 字段为必填，未填写无法提交
- [ ] 所有必填字段未填时，提交按钮禁用或点击后聚焦到第一个错误字段
- [ ] 注册成功后自动跳转登录页
- [ ] 后端对 username/email/phone 的唯一性校验正常返回错误信息

### 7. 依赖与风险
- **依赖**: 无
- **风险**: 低

---

## PBI-A002: JWT登录与路由守卫

### 1. 背景与现状
- **当前状态**: 登录功能可用，但存在安全缺陷（硬编码测试账号）和体验缺陷（401直接刷新页面）。
- **涉及文件**:
  - 前端: `frontend/cpt202-frontend/src/views/Login.vue`
  - 前端: `frontend/cpt202-frontend/src/router/index.js`
  - 前端: `frontend/cpt202-frontend/src/lib/api.js`
  - 后端: `backend/src/main/java/com/cpt202/backend/controller/AuthController.java`（`login`, `me`）
  - 后端: `backend/src/main/java/com/cpt202/backend/service/AccountService.java`（`login`）

### 2. 用户故事
作为一名已注册用户，我希望通过账号密码安全登录，并在会话过期时被优雅地引导重新登录。

### 3. 页面/组件拆解
- **修改** `Login.vue`:
  - 删除/隐藏硬编码测试账号提示区
  - （可选）增加"记住我"checkbox，控制token是否持久化到localStorage
- **修改** `router/index.js`:
  - 路由守卫中增加 `isProfileComplete` 检查，资料不完整时强制拦截到Dashboard（让ProfileCompletionDialog显示）
- **修改** `lib/api.js`:
  - 401拦截器改为 `router.replace('/login')` + 保留当前路径为 `?redirect=`

### 4. 交互与状态设计
| 步骤 | 用户操作 | 系统响应 | 异常处理 |
|------|---------|---------|---------|
| 1 | 输入账号密码 | 前端基础非空校验 | - |
| 2 | 点击 Sign In | 调用 login API | 401 → 提示"Invalid credentials" |
| 3 | 登录成功 | 调用 `/auth/me` 获取用户信息 → 存入 Pinia → 按角色跳转 | - |
| 4 | Token过期后访问页面 | Axios拦截器捕获401 → 清除Pinia状态 → 路由跳转到登录页并携带redirect参数 | 用户重新登录后自动回到原页面 |

**登录失败次数逻辑（保持现有）**:
- 连续失败 < 3 次：仅显示错误提示
- 连续失败 ≥ 3 次：返回 `hintTriggered=true`，前端显示 `passwordHintKeyword`

### 5. 数据契约
- **登录**: `POST /api/auth/login`
  - 请求: `{ loginId: string, password: string }`
  - 响应: `LoginResponseDTO`（含 token, identity, hintTriggered, passwordHintKeyword 等）
- **获取用户信息**: `GET /api/auth/me`
  - Header: `Authorization: Bearer <token>`
  - 响应: `UserInfoResponseDTO`

### 6. 验收标准
- [ ] 登录页不再显示任何硬编码的测试账号密码
- [ ] 登录成功后，根据 identity 正确跳转到对应 Dashboard
- [ ] 资料不完整的用户，通过URL直接访问 `/student/hall` 等子页面时，被重定向到 `/student`（触发ProfileCompletionDialog）
- [ ] Token过期或无效时，用户被引导回登录页，且登录成功后自动回到之前尝试访问的页面
- [ ] 登录失败3次后，密码提示关键词正确显示

### 7. 依赖与风险
- **依赖**: PBI-A003（`isProfileComplete` 的定义必须先在PBI-A003中确定）
- **风险**: 修改路由守卫影响全系统跳转，需测试所有角色

---

## PBI-A003: 首次登录强制资料填写

### 1. 背景与现状
- **当前状态**: `ProfileCompletionDialog.vue` 已存在，但字段不完整，且与 `userStore` / `StudentProfileView` 的完整度定义不一致。
- **涉及文件**:
  - 前端: `frontend/cpt202-frontend/src/components/ProfileCompletionDialog.vue`
  - 前端: `frontend/cpt202-frontend/src/views/StudentDashboard.vue`
  - 前端: `frontend/cpt202-frontend/src/stores/user.js`
  - 前端: `frontend/cpt202-frontend/src/router/index.js`
  - 后端: `backend/src/main/java/com/cpt202/backend/controller/AuthController.java`（`updateProfile`）
- **参考**: PBI-S101 文档要求

### 2. 用户故事
作为一名首次登录的学生，我需要被强制引导填写基本真实资料，以便教师能够正确评估我的背景。

### 3. 页面/组件拆解
- **修改** `ProfileCompletionDialog.vue`:
  - 在现有字段（name, department, major, grade）基础上，**增加 `studentNo` 必填字段**
  - name 输入框不再默认预填充 `username`，改为空占位提示 "Your real name"
  - 保存成功后增加提示文案："Basic info saved. You can complete more details in Profile."
- **修改** `userStore.checkStudentProfileComplete()`:
  - 统一完整度判定为：**`name && studentNo && department && major && grade`**
- **修改** `StudentProfileView.vue`:
  - 统一完整度判定逻辑，与 Store 保持一致
- **修改** `router/index.js`:
  - 路由守卫中增加：学生身份且 `!isProfileComplete` 时，拒绝访问所有 `/student/*` 子路由，重定向到 `/student`（Dashboard会触发弹窗）

### 4. 交互与状态设计
| 步骤 | 用户操作 | 系统响应 | 异常处理 |
|------|---------|---------|---------|
| 1 | 首次登录成功 | 跳转到 StudentDashboard → ProfileCompletionDialog 自动弹出 | - |
| 2 | 填写 name/studentNo/department/major/grade | 实时校验非空 | 未填写时保存按钮禁用 |
| 3 | 点击 Save | 调用 `POST /auth/profile` | 后端错误 → 弹窗提示 |
| 4 | 保存成功 | `userStore` 更新 `isProfileComplete=true` → 弹窗关闭 → Dashboard正常显示 | - |
| 5 | 用户尝试通过URL跳过 | 路由守卫拦截 → 强制回到 Dashboard → 弹窗重新弹出 | - |

**弹窗约束**:
- `close-on-click-modal: false`
- `close-on-press-escape: false`
- `show-close: false`
- 在 `isProfileComplete == true` 前无法关闭

### 5. 数据契约
- **接口**: `POST /api/auth/profile`（复用现有接口）
- **请求 Body** (`ProfileUpdateRequestDTO`):
  ```json
  {
    "name": "string",
    "studentNo": "string",
    "department": "string",
    "major": "string",
    "grade": "FRESHMAN"
  }
  ```
- **响应**: 更新后的 `UserInfoResponseDTO`

### 6. 验收标准
- [ ] 学生首次登录后，ProfileCompletionDialog 自动弹出且无法关闭
- [ ] 弹窗必填字段：name, studentNo, department, major, grade
- [ ] name 输入框不预填充 username
- [ ] 所有必填项未填完时，保存按钮禁用
- [ ] 保存成功后弹窗关闭，Dashboard 正常交互
- [ ] 直接访问 `/student/hall` 等子路由时，被重定向回 Dashboard 并触发弹窗
- [ ] `isProfileComplete` 判定标准统一为：name + studentNo + department + major + grade

### 7. 依赖与风险
- **依赖**: PBI-A002（路由守卫修改）
- **风险**: 修改 `isProfileComplete` 判定逻辑后，现有数据库中的老用户可能因缺少 `studentNo` 被误判为"不完整"而强制弹窗。需考虑迁移策略（如给现有空 studentNo 设为占位值，或在更新逻辑中兼容）。

---

## PBI-A004: Profile资料管理

### 1. 背景与现状
- **当前状态**: `StudentProfileView.vue` UI完整，但存在严重Bug：`saveProfile` 可能清空 `userStore` 的 `identity` 和 `username`。
- **涉及文件**:
  - 前端: `frontend/cpt202-frontend/src/views/StudentProfileView.vue`
  - 前端: `frontend/cpt202-frontend/src/stores/user.js`
  - 后端: `backend/src/main/java/com/cpt202/backend/controller/AuthController.java`（`updateProfile`）
  - 后端: `backend/src/main/java/com/cpt202/backend/service/AccountService.java`（`updateProfile`）
  - 后端: `backend/src/main/java/com/cpt202/backend/dto/auth/ProfileUpdateRequestDTO.java`

### 2. 用户故事
作为一名学生，我希望在 Profile 页面查看和编辑我的个人资料，以便保持信息的准确性和完整性。

### 3. 页面/组件拆解
- **修改** `StudentProfileView.vue`:
  - 修复 `saveProfile` 方法：保存成功后正确合并响应数据到 `userStore`，**不覆盖 `identity` 和 `username`**
  - 删除个人简介 textarea 的默认文案 "Turns coursework into practical prototypes."
  - 增加 placeholder: "Please briefly describe your strengths and characteristics"
  - 增加 email 格式前端校验（正则）
  - 增加 studentNo 格式校验（根据实际学号规则，如纯数字/字母数字组合，长度限制）
  - `cancel` 按钮增加返回 Dashboard 的导航
- **修改** `userStore.setUserInfo()`:
  - 防御性增强：传入对象缺少 `identity` 时，保留已有值而非清空
  - 传入对象缺少 `username` 时，保留已有值
- **修改** `AccountService.updateProfile()`:
  - 增加 email / phone 唯一性校验（与注册时一致，排除自身）
- **修改** `ProfileUpdateRequestDTO`:
  - 增加 `skills` 字段（List<String>），支持技能标签的更新

### 4. 交互与状态设计
| 步骤 | 用户操作 | 系统响应 | 异常处理 |
|------|---------|---------|---------|
| 1 | 进入 Profile 页 | 自动加载当前用户资料，表单回填 | - |
| 2 | 修改任意字段 | 底部保存按钮高亮（dirty状态） | - |
| 3 | 点击 Save | 前端校验 → 调用 updateProfile | email格式错误 → 字段级提示；email/phone已被他人使用 → 全局提示 |
| 4 | 保存成功 | `userStore` 正确更新 → 显示成功 toast | - |
| 5 | 点击 Cancel | 表单重置为原始值 → 返回 Dashboard | - |

**表单字段与校验**:
| 字段 | 前端校验 | 后端校验 |
|------|---------|---------|
| name | 必填, 2-50字符 | 非空 |
| studentNo | 必填, 格式校验（待定） | - |
| email | 必填, 邮箱正则 | 唯一性, @Email |
| phone | 必填, 手机号正则 | 唯一性, 正则 |
| department | 必填 | - |
| major | 必填 | - |
| grade | 必填 | Enum校验 |
| contactAddress | 可选 | - |
| profileSummary | 可选, ≤500字符 | length=500 |
| skills | 可选, 标签形式, 最多10个 | - |

### 5. 数据契约
- **接口**: `POST /api/auth/profile`（复用现有接口）
- **请求 Body** (`ProfileUpdateRequestDTO`) 新增/确认字段:
  ```json
  {
    "name": "string",
    "studentNo": "string",
    "department": "string",
    "major": "string",
    "grade": "FRESHMAN",
    "email": "user@example.com",
    "phone": "13800138000",
    "contactAddress": "string",
    "profileSummary": "string",
    "skills": ["Python", "Machine Learning"],
    "avatarUrl": "string (optional)",
    "removeAvatar": false
  }
  ```
- **响应**: 完整的 `UserInfoResponseDTO`
- **注意**: 后端需确保返回的 DTO 包含 `identity` 和 `username`，否则前端 Store 会丢失状态

### 6. 验收标准
- [ ] 保存 Profile 后，侧边栏的用户名和头像正常显示，不会变成空白
- [ ] 个人简介 textarea 没有默认填充文案，placeholder 为灰色提示
- [ ] email 格式错误时，前端即时标红提示
- [ ] 保存 email/phone 时，如果被其他用户占用，返回明确错误提示
- [ ] skills 字段可在 Profile 页编辑和保存（标签输入形式）
- [ ] Cancel 按钮点击后返回 Dashboard
- [ ] 资料完成度进度条计算逻辑与 `isProfileComplete` 定义一致

### 7. 依赖与风险
- **依赖**: PBI-A003（`isProfileComplete` 定义统一）
- **风险**: 修改 `userStore.setUserInfo()` 影响全系统所有调用该方法的页面，需全局检查调用点


---

## PBI-A005: 头像上传与管理

### 1. 背景与现状
- **当前状态**: 前端有头像裁剪UI，但裁剪后生成 base64 Data URL 直接通过 `POST /auth/profile` 提交。后端没有专用的头像上传接口，`avatarUrl` 字段为 CLOB 存字符串。
- **涉及文件**:
  - 前端: `frontend/cpt202-frontend/src/views/StudentProfileView.vue`（头像相关逻辑）
  - 后端: `backend/src/main/java/com/cpt202/backend/controller/AuthController.java`
  - 后端: `backend/src/main/java/com/cpt202/backend/service/AccountService.java`
  - 后端: `backend/src/main/java/com/cpt202/backend/entity/Student.java` / `Teacher.java`

### 2. 用户故事
作为一名学生/教师，我希望上传一张个人头像，以便在系统中展示我的个人形象。

### 3. 页面/组件拆解
- **修改** `StudentProfileView.vue`:
  - 头像编辑流程保持：点击 Edit → 选择图片 → 裁剪弹窗 → 确认
  - **修改**：裁剪确认后，不再生成 base64，而是将裁剪后的 Blob 通过 **新的头像上传接口** 提交
  - 删除 "Delete" 头像按钮（按你的要求只保留 Edit）
  - 未设置头像时，显示系统默认头像 `default_picture.png`
- **新建** 后端接口: `POST /api/auth/profile/avatar`
  - 接收 `MultipartFile`，限制 PNG/JPG/JPEG，≤5MB
  - 保存到 `uploads/avatars/{accountId}_{uuid}.{ext}`
  - 更新 `Student.avatarUrl` 或 `Teacher.avatarUrl` 为可访问的URL路径（如 `/uploads/avatars/xxx.png`）
  - 返回更新后的 `UserInfoResponseDTO`
- **修改** `WebMvcConfig.java`:
  - 确认 `/uploads/avatars/**` 已映射到文件系统（如未映射则新增）

### 4. 交互与状态设计
| 步骤 | 用户操作 | 系统响应 | 异常处理 |
|------|---------|---------|---------|
| 1 | 点击 Edit 头像 | 打开文件选择器，过滤图片格式 | - |
| 2 | 选择图片 | 打开裁剪弹窗（vue-cropper） | 文件 > 5MB → 提示 "Image must be ≤ 5MB" |
| 3 | 调整裁剪区域，点击 Confirm | 调用 `POST /auth/profile/avatar` 上传 Blob | 网络错误/格式错误 → 提示重试 |
| 4 | 上传成功 | 头像即时刷新为上传后的图片，弹窗关闭 | - |

**头像约束**:
- 格式: PNG, JPG, JPEG
- 大小: ≤ 5MB
- 裁剪比例: 1:1（正方形）
- 默认头像: 项目根目录 `default_picture.png`

### 5. 数据契约
- **新建接口**: `POST /api/auth/profile/avatar`
  - Content-Type: `multipart/form-data`
  - 请求: `file: (binary)`
  - 响应 200: `UserInfoResponseDTO`（含更新后的 `avatarUrl`）
  - 响应 400: `{"message": "Invalid image format. Only PNG/JPG allowed."}`
  - 响应 400: `{"message": "Image size exceeds 5MB limit."}`

### 6. 验收标准
- [ ] 未设置头像时，显示系统默认头像 `default_picture.png`
- [ ] 点击 Edit 后可选择图片并进入裁剪
- [ ] 裁剪确认后头像即时更新，无需刷新页面
- [ ] 头像文件保存在 `uploads/avatars/` 目录，数据库只存URL路径
- [ ] 非 PNG/JPG 格式上传时被拒绝
- [ ] 超过 5MB 的图片上传时被拒绝
- [ ] Profile 页不再显示 "Delete" 头像按钮

### 7. 依赖与风险
- **依赖**: PBI-A004（`UserInfoResponseDTO` 的返回格式需正确）
- **风险**: 需确认 `WebMvcConfig` 的静态资源映射已包含 avatars 目录，否则上传后图片无法访问

---

## PBI-A006: 简历上传与管理（多简历）

### 1. 背景与现状
- **当前状态**: 前端有简历上传UI和多简历列表展示，但后端 `uploadStudentResume` 方法每次清空旧数据只保留最新一份。缺少删除、设默认功能。
- **涉及文件**:
  - 前端: `frontend/cpt202-frontend/src/views/StudentProfileView.vue`（简历区域）
  - 后端: `backend/src/main/java/com/cpt202/backend/controller/AuthController.java`（`uploadResume`）
  - 后端: `backend/src/main/java/com/cpt202/backend/service/AccountService.java`（`uploadStudentResume`）
  - 后端: `backend/src/main/java/com/cpt202/backend/entity/Student.java`（`resumeLinks`, `resumeMetadata`）

### 2. 用户故事
作为一名申请人，我希望在 Profile 页面上传和管理多份简历PDF，并设置一份默认简历，以便在申请项目时快速选用。

### 3. 页面/组件拆解
- **修改** `StudentProfileView.vue` 简历区域:
  - 显示简历列表：文件名 + 上传日期 + 默认标记
  - 每个简历项操作按钮：预览 / 设为默认 / 删除
  - 上传按钮：限制 PDF, ≤5MB
  - 达到5份上限时，上传按钮禁用，tooltip: "Maximum 5 resumes allowed"
  - 删除现有的虚假默认PDF展示（文档中提到的 "默认有一个PDF文件"）
- **修改** `AccountService.uploadStudentResume()`:
  - 改为**追加逻辑**：新简历追加到 `resumeLinks` / `resumeMetadata` 数组
  - 上限校验：当前数量 ≥ 5 时拒绝上传
  - 旧文件清理：当简历被删除时，同步删除物理文件
- **新建** 后端接口: `DELETE /api/auth/profile/resumes/{resumeId}`
  - 根据 `resumeMetadata` 中的唯一ID删除对应记录和物理文件
  - 如果删除的是默认简历，将最新一份设为默认（或取消默认）
- **新建** 后端接口: `POST /api/auth/profile/resumes/{resumeId}/default`
  - 将指定简历标记为默认，同时取消其他简历的默认标记

### 4. 交互与状态设计
| 步骤 | 用户操作 | 系统响应 | 异常处理 |
|------|---------|---------|---------|
| 1 | 点击 Upload Resume | 打开文件选择器，过滤 .pdf | 当前已有5份 → 按钮禁用 |
| 2 | 选择PDF文件 | 前端校验格式+大小 | 非PDF或>5MB → 提示错误 |
| 3 | 确认上传 | 调用上传API，显示loading | 网络错误 → "Upload failed, please retry" |
| 4 | 上传成功 | 列表自动刷新，新简历显示在顶部 | - |
| 5 | 点击 Set Default | 调用设默认API，该行显示 "Default" 标签 | - |
| 6 | 点击 Delete | 弹出二次确认框 | - |
| 7 | 确认删除 | 调用删除API，列表移除该项 | 删除默认简历时，自动将剩余最新一份设为默认 |

**简历数据结构** (`resumeMetadata` 数组项):
```json
{
  "resumeId": "uuid-string",
  "fileName": "MyResume.pdf",
  "fileUrl": "/uploads/resumes/uuid-string.pdf",
  "uploadedAt": "2026-04-25T10:00:00Z",
  "size": 2048000,
  "isDefault": true
}
```

### 5. 数据契约
- **上传简历** (现有接口修改):
  - `POST /api/auth/profile/resume`
  - Content-Type: `multipart/form-data`
  - 请求: `file: (binary)`
  - 响应 200: `UserInfoResponseDTO`（含更新后的 `resumeLinks` 和 `resumeMetadata`）
  - 响应 400: `{"message": "Maximum 5 resumes allowed."}`

- **删除简历** (新建):
  - `DELETE /api/auth/profile/resumes/{resumeId}`
  - 响应 200: `{"message": "Resume deleted successfully"}`
  - 响应 404: `{"message": "Resume not found"}`

- **设为默认** (新建):
  - `POST /api/auth/profile/resumes/{resumeId}/default`
  - 响应 200: `UserInfoResponseDTO`
  - 响应 404: `{"message": "Resume not found"}`

### 6. 验收标准
- [ ] 学生可上传多份PDF简历，最多5份
- [ ] 达到5份后上传按钮禁用
- [ ] 每份简历显示文件名、上传日期
- [ ] 可点击 "Set Default" 标记默认简历，申请时自动携带
- [ ] 可点击 "Delete" 删除简历，删除前有二次确认
- [ ] 删除默认简历后，系统正确处理默认状态（如将剩余最新一份设为默认）
- [ ] 删除简历时，物理文件从 `uploads/resumes/` 中移除
- [ ] 不再显示任何虚假的默认PDF
- [ ] 上传新简历后列表即时刷新

### 7. 依赖与风险
- **依赖**: PBI-A004（Profile页面基础结构）
- **风险**: 修改 `uploadStudentResume` 的追加逻辑后，现有数据库中只有1条简历数据的用户，数据结构需兼容。`resumeMetadata` 现有格式可能不含 `resumeId` 和 `isDefault`，需要确认或迁移。

---

## PBI-A007: 退出登录与安全

### 1. 背景与现状
- **当前状态**: 前端清除 Pinia 状态并跳转登录页，后端仅返回成功消息，Token 未加入黑名单。
- **涉及文件**:
  - 前端: `frontend/cpt202-frontend/src/views/StudentDashboard.vue`（logout逻辑）
  - 前端: `frontend/cpt202-frontend/src/stores/user.js`
  - 后端: `backend/src/main/java/com/cpt202/backend/controller/AuthController.java`（`logout`）

### 2. 用户故事
作为一名用户，我希望安全退出系统，确保我的会话不会被他人冒用。

### 3. 页面/组件拆解
- **修改** `StudentDashboard.vue`:
  - `logout` 方法增加：调用后端 `POST /api/auth/logout`（当前前端可能未调用）
  - 清除 Pinia 状态后，清理其他可能残留的缓存（如通知列表、dashboard数据）
- **修改** `AuthController.logout()` / `AccountService.logout()`:
  - （可选但推荐）增加 Token 黑名单机制：将当前 Token 的 jti 和过期时间存入内存/H2表，在 `JwtInterceptor` 中校验

### 4. 交互与状态设计
| 步骤 | 用户操作 | 系统响应 | 异常处理 |
|------|---------|---------|---------|
| 1 | 点击头像下拉菜单 → Logout | 前端调用 logout API → 清除所有状态 → 跳转登录页 | API失败也强制前端登出 |

### 5. 数据契约
- **接口**: `POST /api/auth/logout`
  - Header: `Authorization: Bearer <token>`
  - 响应 200: `{"message": "Logout success"}`

### 6. 验收标准
- [ ] 点击 Logout 后，用户被正确引导回登录页
- [ ] 退出后，使用浏览器的"后退"按钮无法回到受保护页面（或显示未登录状态）
- [ ] 退出后，localStorage 中的 token 和 user-info 被清除
- [ ] （可选）旧 Token 在过期前无法再访问受保护接口

### 7. 依赖与风险
- **依赖**: 无
- **风险**: Token 黑名单需要存储介质。当前项目使用 H2，可以新建一个简单的 `token_blacklist` 表。如不想增加复杂度，可以仅做客户端清除，接受 Token 在过期前仍有效的风险。

---

## PBI-A008: 密码找回（密保方式）

### 1. 背景与现状
- **当前状态**: 后端API完整（设置密保、获取密保问题、重置密码），但**登录页没有密码找回的入口链接**，用户无法触发该流程。
- **涉及文件**:
  - 前端: `frontend/cpt202-frontend/src/views/Login.vue`
  - 前端: （可能缺少）密码找回页面/弹窗
  - 后端: `backend/src/main/java/com/cpt202/backend/controller/AuthController.java`（`getSecurityQuestions`, `resetPassword`）

### 2. 用户故事
作为一名忘记密码的用户，我希望通过之前设置的密保问题来重置密码，以便重新登录系统。

### 3. 页面/组件拆解
- **修改** `Login.vue`:
  - 在密码输入框下方增加 "Forgot Password?" 链接
- **新建** `frontend/cpt202-frontend/src/views/ResetPasswordView.vue`:
  - 步骤1: 输入 username → 调用 `GET /api/auth/security-questions/{loginId}` 获取2个随机密保问题
  - 步骤2: 填写2个密保答案 + 新密码 + 确认新密码 → 调用 `POST /api/auth/reset-password`
  - 步骤3: 重置成功 → 跳转登录页
- **或** 使用 el-dialog 在登录页内完成，避免新建页面

### 4. 交互与状态设计
| 步骤 | 用户操作 | 系统响应 | 异常处理 |
|------|---------|---------|---------|
| 1 | 登录页点击 "Forgot Password?" | 打开找回密码弹窗/页面 | - |
| 2 | 输入 username | 点击下一步，获取密保问题 | 用户名不存在 → 提示 "User not found" |
| 3 | 回答2个密保问题 + 设置新密码 | 提交重置请求 | 答案错误 → 提示 "Incorrect answer"；密码格式不符 → 提示 |
| 4 | 重置成功 | 提示成功，自动跳转登录页 | - |

### 5. 数据契约
- **获取密保问题**: `GET /api/auth/security-questions/{loginId}`
  - 响应 200: `{"questions": [{"question": "Your pet's name?"}, ...]}`
- **重置密码**: `POST /api/auth/reset-password`
  - 请求: `{ "loginId": "string", "securityQuestions": [{"question": "...", "answer": "..."}], "newPassword": "string" }`
  - 响应 200: `{"message": "Password reset successfully"}`

### 6. 验收标准
- [ ] 登录页有可见的 "Forgot Password?" 入口
- [ ] 输入不存在的用户名时，返回明确错误提示
- [ ] 密保答案错误时，返回明确错误提示
- [ ] 新密码格式不符合要求时，前端即时校验
- [ ] 重置成功后自动跳转登录页

### 7. 依赖与风险
- **依赖**: 无
- **风险**: 低。后端API已实现，主要是前端UI和流程串联。

---

# 附录：Flow-A 决策点汇总（需用户确认）

请在以下决策项中勾选 `[x]` 确认，有修改意见请直接标注：

### 决策-1: 资料完整度定义
`isProfileComplete` 统一判定标准：
- [X] **选项A**（推荐）: `name + studentNo + department + major + grade`（5项全部非空）
- [ ] **选项B**: 仅 `name + department + major + grade`（保持现有弹窗字段）
- [ ] **选项C**: 其他标准，请说明：__________

### 决策-2: 头像存储方式
- [X] **选项A**（推荐）: 新建 `POST /auth/profile/avatar` 文件上传接口，存 `uploads/avatars/`，数据库只存URL路径
- [ ] **选项B**: 保持现有 base64 直存方案，仅修复边界问题

### 决策-3: 简历存储策略
- [X ] **选项A**（推荐）: 后端改为真正的多简历追加（最多5份），支持删除和设默认
- [ ] **选项B**: 简化为单文件替换，前端改为"上传新简历覆盖旧简历"的UI

### 决策-4: 默认头像
- [ ] **选项A**（推荐）: 使用项目根目录现有的 `default_picture.png` 作为默认头像
- [X ] **选项B**: 使用文字头像（如用户名字首字母）
- [ ] **选项C**: 其他方案，请说明：__________

### 决策-5: 语言策略
- [ X] **选项A**（推荐）: 本Flow-A全部使用英文界面（与现有主要页面一致）
- [ ] **选项B**: 保持中英混杂现状，后续统一处理

### 决策-6: 密码找回交互方式
- [ X] **选项A**（推荐）: 在 `Login.vue` 内使用 `el-dialog` 弹窗完成找回流程，不新建页面
- [ ] **选项B**: 新建独立的 `ResetPasswordView.vue` 页面

### 决策-7: Token黑名单
- [ X] **选项A**（推荐）: 仅做客户端清除（接受Token在过期前仍有效的风险，项目复杂度低）
- [ ] **选项B**: 增加 H2 表 `token_blacklist`，在 JwtInterceptor 中校验（更安全但增加复杂度）

---

*请审阅以上7个PBI和决策项，确认后我们将进入 Phase 3: 构造实现。*
