# Spring Boot 数据库开发规范

> 当前状态提示（2026-05-01）：本文是历史开发规范/早期设计说明，不是当前数据库结构的权威来源。当前后端数据库结构请优先阅读 `ai_memory/database_structure_current.md`，并以 `backend/src/main/java/com/cpt202/backend/entity/` 中的实体和本地 H2 元数据为准。

**注意：本项目使用 Java 21 + Spring Boot 3.5.11 + H2 数据库，请严格遵守以下规范：**

1. **版本禁令**：
   - 绝对禁止使用 `javax.*` 包！所有持久化注解必须使用 `jakarta.persistence.*`。
   - 所有验证注解必须使用 `jakarta.validation.constraints.*`。

2. **使用Lombok**：
   - 实体类加 `@Data` + `@NoArgsConstructor` + `@AllArgsConstructor`。
   - 需要 Builder 模式的地方加上 `@Builder`。

3. **JPA与主键规范**：
   - 自增主键 (Long)：`@Id @GeneratedValue(strategy = GenerationType.IDENTITY)`
   - UUID主键 (String)：`@Id @GeneratedValue(strategy = GenerationType.UUID)`
   - 外键：`@ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "xxx_id")`
   - 枚举：`@Enumerated(EnumType.STRING)`

4. **H2 数据库 JSON 字段兼容处理**：
   - 绝对禁止使用 MySQL 专用的 `columnDefinition = "json"` 或 `JSON_CONTAINS` 等原生查询。
   - 对于所有 JSON 数组/对象字段（如 List<String> skills, Map<String, Object>），请为我手写一个通用的 `JpaConverterJson` (实现 AttributeConverter接口)，并用 `@Convert(converter = JpaConverterJson.class)` 注解这些字段，将它们以 String (TEXT) 格式存储在 H2 中。

5. **验证注解**：
   - `@NotBlank(message = "不能为空")`
   - `@Email(message = "邮箱格式不正确")`

6. **安全与审计要求**：
   - 密码字段命名为 `password`，无需在这里实现加密逻辑，但必须留出字段。
   - 使用 `@CreationTimestamp` 和 `@UpdateTimestamp` 处理时间。

------

# 数据库设计 (Spring Boot + JPA + H2)

## 1. 账号管理数据库 (account)
**主键**  
- `account_id` (自增主键)

**字段**  
- username (唯一约束)
- password (加密存储)
- phone (带格式验证)
- email (带格式验证 + 唯一约束)
- identity (枚举: STUDENT/TEACHER)
- student_id (外键 → student.student_id, 可为空)
- teacher_id (外键 → teacher.teacher_id, 可为空)
- created_at (创建时间, timestamp)
- updated_at (更新时间, timestamp)
- is_active (账户状态, boolean 默认true)

**外键关系**  
- 若identity=STUDENT，则student_id必须非空，teacher_id必须为空
- 若identity=TEACHER，则teacher_id必须非空，student_id必须为空

## 2. 学生信息数据库 (student)
**主键**  
- `student_id` (自增主键)

**字段**  
- name (非空)
- department (院系, 非空)
- major (专业)
- grade (年级, 枚举: FRESHMAN/SOPHOMORE/JUNIOR/SENIOR/GRADUATE)
- skills (JSON数组存储, 如: ["Java","Python"])
- avatar_url (头像CDN链接)
- profile_summary (个人简述, ≤500字符)
- resume_links (JSON数组, 最多5个PDF链接)
- created_at (自动记录)
- updated_at (自动更新)

## 3. 教职工数据库 (teacher)
**主键**  
- `teacher_id` (自增主键)

**字段**  
- name (非空)
- department (院系)
- avatar_url
- profile_summary (≤1000字符)
- resume_url (PDF链接)
- phone (加密存储)
- email (加密存储)
- privacy_settings (JSON对象, 如: {"show_phone": false})
- created_at
- updated_at

## 4. 项目数据库 (project)
**主键**  
- `project_code` (UUID生成, 格式: PROJ-XXXX-XXXX)

**字段**  
- title (非空, ≤100字符)
- description (富文本, ≤5000字符)
- required_skills (JSON数组)
- capacity (额定录取人数, 正整数)
- current_members (已录取人数, 默认0)
- ra_positions (科研助理名额)
- tags (JSON数组, 如: ["AI","NLP"])
- poster_url (海报CDN链接)
- status (枚举: AVAILABLE/REQUESTED/AGREED/ARCHIVED)
- created_at
- updated_at
- teacher_id (外键 → teacher.teacher_id)

**外键关系**  
- teacher_id 引用教职工表

## 5. 申请数据库 (application)
**主键**  
- `application_id` (自增主键)

**字段**  
- apply_time (申请时间, timestamp)
- is_group_leader_request (boolean)
- status (枚举: PENDING/PROVISIONAL_ACCEPTED/ACCEPTED/REJECTED/WITHDRAWN)
- cover_letter (申请理由, ≤1000字符)
- created_at
- updated_at
- project_code (外键 → project.project_code)
- student_id (外键 → student.student_id)
- teacher_id (外键 → teacher.teacher_id)

**唯一约束**  
(student_id, project_code) 防止重复申请

## 6. 项目成员数据库 (project_member)
**主键**  
- `member_id` (自增主键)

**字段**  
- join_time (录用时间)
- role (枚举: MEMBER/GROUP_LEADER)
- performance_score (绩效评分, 1-5分)
- created_at
- project_code (外键 → project.project_code)
- student_id (外键 → student.student_id)

**唯一约束**  
(student_id, project_code) 确保学生不重复加入

## 全局补充字段
1. **审计字段** (所有表)：
   - `created_at` (JPA自动填充: @CreationTimestamp)
   - `updated_at` (JPA自动填充: @UpdateTimestamp)

2. **软删除** (可选)：
   - `is_deleted` (boolean, 默认false)
   - 配合@Where(clause = "is_deleted=false")实现

3. **版本控制** (防并发修改)：
   - `version` (long, @Version注解)
