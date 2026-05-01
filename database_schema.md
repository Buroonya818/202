# CPT202 项目数据库架构与实体细节

> 当前状态提示（2026-05-01）：本文是历史 schema 参考，部分字段、约束和 Workspace/outcome 表述已落后于当前代码。当前数据库结构请优先阅读 `ai_memory/database_structure_current.md`，并以 active JPA entities 与本地 H2 metadata 为准。

本文件详细说明了后端数据库中各个实体（Entity/Table）的字段定义、填写要求以及它们之间的关联关系。

## 1. 实体字段索引

### 👤 Account (账户表)
存储用户的基础登录凭证与身份类型。

| 字段名 | 类型 | 说明 | 约束 |
| :--- | :--- | :--- | :--- |
| `accountId` | Long | 唯一标识符 | 主键 (自增) |
| `username` | String | 用户登录名 | 必填, 唯一, 长度≤50 |
| `password` | String | 加密后的密码 | 必填 |
| `email` | String | 电子邮箱 | 唯一, 格式验证 |
| `phone` | String | 手机号码 | 格式验证 |
| `identity` | Enum | 身份: STUDENT, TEACHER, ADMIN | 必填 |
| `student` | Student | 关联的学生个人信息 | 多对一 (外键 student_id) |
| `teacher` | Teacher | 关联的教师个人信息 | 多对一 (外键 teacher_id) |
| `securityQuestions` | JSON | 密保问题与答案 (加密后) | JSON 格式存储 |
| `isActive` | Boolean | 账户是否激活 | 默认 true |
| `preferredLanguage`| Enum | 首选语言 | 默认 ENGLISH |

### 🎓 Student (学生表)
存储学生的学术档案与个人详情。

| 字段名 | 类型 | 说明 | 约束 |
| :--- | :--- | :--- | :--- |
| `studentId` | Long | 唯一标识符 | 主键 (自增) |
| `name` | String | 学生真实姓名 | 必填 |
| `department` | String | 所属院系 | 必填 |
| `major` | String | 专业名称 | - |
| `grade` | Enum | 年级: YEAR_1 到 YEAR_4 | - |
| `skills` | JSON | 技能列表 | JSON 数组 |
| `avatarUrl` | String | 头像地址 | - |
| `profileSummary` | String | 个人简介/摘要 | 长度≤500 |
| `resumeLinks` | JSON | 简历链接列表 | 最多 3 个链接 |

### 👨‍🏫 Teacher (教师表)
存储教师/导师的学术信息。

| 字段名 | 类型 | 说明 | 约束 |
| :--- | :--- | :--- | :--- |
| `teacherId` | Long | 唯一标识符 | 主键 (自增) |
| `name` | String | 教师姓名 | 必填 |
| `department` | String | 所属院系 | - |
| `profileSummary` | String | 个人简介 | 长度≤1000 |
| `resumeUrl` | String | 教师个人简历/主页地址 | - |
| `privacySettings` | JSON | 隐私设置 (如是否隐藏邮箱) | JSON 格式 |

### 📑 Project (项目表)
存储教师发布的学术项目课题。

| 字段名 | 类型 | 说明 | 约束 |
| :--- | :--- | :--- | :--- |
| `projectCode` | String | 项目编号 (如 PROJ-A1B2) | 主键 (自动生成) |
| `title` | String | 项目标题 | 必填, 长度≤100 |
| `description` | String | 项目详细描述 | 长度≤2000 |
| `requiredSkills` | JSON | 所需技能列表 | JSON 数组 |
| `capacity` | Integer | 招收人次上限 | 必填, ≥1 |
| `currentMembers` | Integer | 当前已录取人数 | 默认 0 |
| `status` | Enum | 状态: AVAILABLE, DRAFT, CLOSED... | 必填 |
| `teacher` | Teacher | 发布该项目的教师 | 必填 (外键 teacher_id) |

### 📩 Application (申请表)
记录学生申请项目的状态与过程。

| 字段名 | 类型 | 说明 | 约束 |
| :--- | :--- | :--- | :--- |
| `applicationId` | Long | 唯一标识符 | 主键 (自增) |
| `student` | Student | 申请的学生 | 必填 |
| `project` | Project | 申请的项目 | 必填 |
| `status` | Enum | 状态: PENDING, ACCEPTED, REJECTED... | 默认 PENDING |
| `coverLetter` | String | 自我推荐信 | 长度≤1000 |
| `interviewSlots` | JSON | 教师分配的面试时间选项 | JSON 数组 |
| `selectedSlot` | String | 学生选定的面试时间 | - |
| `offerExpireAt` | DateTime | 录取的 48 小时失效截止时间 | - |

---

## 2. 实体关系图 (ER Diagram)

如下所示为各主要实体间的关联逻辑：

```mermaid
erDiagram
    ACCOUNT ||--o| STUDENT : "has (Logical 1:1)"
    ACCOUNT ||--o| TEACHER : "has (Logical 1:1)"
    TEACHER ||--o{ PROJECT : "creates"
    STUDENT ||--o{ APPLICATION : "submits"
    PROJECT ||--o{ APPLICATION : "receives"
    STUDENT ||--o{ PROJECT_MEMBER : "enrolls"
    PROJECT ||--o{ PROJECT_MEMBER : "comprises"
    ACCOUNT ||--o{ FAVORITE_PROJECT : "stars"
    PROJECT ||--o{ FAVORITE_PROJECT : "is starred by"
```

---

## 3. 关系详细对照表

| 关联名称 | 来源实体 | 目标实体 | 关系类型 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| **账户绑定** | Account | Student / Teacher | 一对一 (1:1) | 每个账户只能绑定一个具体的学生或教师档案。 |
| **项目发布** | Teacher | Project | 一对多 (1:N) | 一名教师可以发布多个科研项目。 |
| **项目申请** | Student | Application | 多对一 (N:1) | 一个学生可以提交多份不同的项目申请。 |
| **申请接收** | Project | Application | 一对多 (1:N) | 一个项目可以接收来自许多不同学生的申请。 |
| **录取加入** | ProjectMember | Student / Project | 多对一 (N:1) | 它是最终结果表，将学生与项目正式锁定。 |
| **收藏项目** | FavoriteProject | Account / Project | 多对一 (N:1) | 学生账户收藏特定项目的记录。 |
| **问答发布** | QaPost | Account | 多对一 (N:1) | 用户（学生或教师）发布的社区讨论内容。 |

---

## 4. 架构设计备注
1. **RDBMS (关系型)**: 核心业务逻辑（如名额控制、状态流转）完全依赖外键约束确保一致性。
2. **JSON 混存**: 为了应对灵活多变的各种链接（如简历、可选技能），使用了 JSON 类型字段，避免了创建过多的碎片表。
3. **软硬结合**: 
   - `Application` 是过程数据，随申请流程变化。
   - `ProjectMember` 是结果数据，一旦确定，主要用于展示最终名单和评价。
