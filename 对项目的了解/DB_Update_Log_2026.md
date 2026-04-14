# 数据库更迭记录 (DB Changelog)

**生效日期**: 2026-04-11
**改版代号**: 过往作品展与互评机制扩容（后端 Entities 实装）

---

## 一、已有表 (Entity) 字段扩展

### 1. `Project` 表扩写
在现有的项目声明周期之外，兼容了历史存量项目的归档和作品展功能：
- **`academic_year`** (Integer)：标记项目的学年。
- **`final_outcome_pdf`** (String)：结项后海报大纲与论文等最终作品文件的地址链接。
- **`likes_count`** (Integer)：防空值，通过预处理写入默认值 0，用于历年结集筛选最受欢迎项目。
- **`is_excellent`** (Boolean)：防空值，默认 false，用于标定当年总点赞最高前 5% 的特殊荣誉标签。

### 2. `ProjectMember` 表扩写
在组员-项目确立绑定的关系表上，加入了 PBI 3 相关的机制：
- **`status`** (Enum)：通过 `ProjectMemberStatus` 管理状态流转 (`ACTIVE` [预设], `PENDING_TERMINATION`, `TERMINATED`)。
- **`termination_reason`** (String)：存放学生主动发起的撤离理由文本。
- **`teacher_feedback`** (String)：存放导师驳回撤离时给予的解释建议文本。

---

## 二、全新建立的表 (New Entities)

### 1. `ProjectLike` 表 (互动防刷)
新建专门维护账户和历史作品互通关系的表，规避刷票。
- 联合外部参照 `Account` (account_id) 与 `Project` (project_code)。
- 底层加入联合唯一索引：`@UniqueConstraint(columnNames = {"account_id", "project_code"})`。

### 2. `Evaluation` 表 (双向反馈与问卷调查)
完全承载 PBI 4 中项目终结后的问卷填写。利用外键 `@OneToOne` 锁定到单条 `ProjectMember`：
- **学生定量定性指标**：`student_rating` (学对师分数), `student_review` (学对师评语)。
- **教师定性指标**：`teacher_advice` (师对学留言)。
- **动态问卷隔离**：采用 `JpaConverterJson.class` 进行映射处理的 `student_survey` 以及 `teacher_survey` 字段（对应 HashMap/Json结构）。
- **锁定位标志**：`is_student_evaluated`, `is_teacher_evaluated`。
