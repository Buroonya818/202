# CPT202 项目工作流文档

## 工作流说明

本工作流用于将前端Vue文件中的静态假数据迁移到数据库驱动的真实数据。

### 工作流核心理念

```
前端静态假数据 → 识别分析 → 确认方案 → 创建测试数据 → 替换代码 → 验证验收
```

### 适用场景

- 前端为了展示效果使用了静态假数据
- 需要将静态数据替换为数据库查询
- 需要创建完整的测试数据（包括所有关联数据）

---

## 工作流程概览

```
┌─────────────────────────────────────────────────────────────────┐
│                        工作流六阶段                               │
└─────────────────────────────────────────────────────────────────┘

Phase 1: 静态数据识别分析
  ↓ 读取Vue文件，识别所有静态数据
  ↓ 生成分析报告（phase1_analysis.md）

Phase 2: 数据方案确认
  ↓ 用户审阅分析报告
  ↓ 确认数据获取策略和测试数据方案
  ↓ 生成确认文档（phase2_confirmation.md）

Phase 3: 测试数据生成
  ↓ 生成完整的SQL插入脚本
  ↓ 包含所有关联数据（账户→学生/教师→项目→申请）
  ↓ 生成数据脚本（phase3_data_insertion.sql）

Phase 4: 代码变更实施
  ↓ 替换前端静态数据为API调用
  ↓ （如需要）创建/修改后端API
  ↓ 生成变更记录（phase4_code_changes.md）

Phase 5: 自动化测试验证
  ↓ 运行Smoke测试脚本
  ↓ 验证API功能、数据完整性、关联关系
  ↓ 生成测试脚本（phase5_smoke_test.ps1）

Phase 6: 完成报告
  ↓ 汇总整个迁移过程
  ↓ 记录测试结果和已知问题
  ↓ 生成完成报告（phase6_completion.md）
```

---

## 目录结构

```
workflow/
├── README.md                      # 本文件
│
├── _template/                     # 通用模板
│   ├── phase1_template.md        # Phase 1 分析模板
│   ├── phase2_template.md        # Phase 2 确认模板
│   ├── phase3_data_template.sql  # 测试数据SQL模板
│   ├── phase4_code_template.md   # 代码变更模板
│   ├── phase5_smoke_template.ps1 # Smoke测试模板
│   └── phase6_completion.md      # 完成报告模板
│
├── _common/                       # 公共资源
│   ├── sql_functions.sql        # SQL常用函数
│   ├── test_credentials.txt     # 测试账号信息
│   └── data_examples.sql        # 示例数据
│
├── [页面名]/                      # 每个页面的独立工作区
│   ├── README.md                 # 该页面工作流说明
│   ├── phase1_analysis.md        # Phase 1 输出
│   ├── phase2_confirmation.md    # Phase 2 输出
│   ├── phase3_data_insertion.sql # Phase 3 输出
│   ├── phase4_code_changes.md    # Phase 4 输出
│   ├── phase5_smoke_test.ps1     # Phase 5 输出
│   └── phase6_completion.md      # Phase 6 输出
│
└── _worklog.md                   # 工作日志（可选）
```

---

## 快速开始

### 1. 发起工作流

**用户指令**：
```
处理 frontend/cpt202-frontend/src/views/StudentProjectDetailView.vue
```

### 2. AI 执行 Phase 1

AI 会：
1. 读取指定的Vue文件
2. 创建 `workflow/[页面名]/` 目录
3. 复制所有模板文件
4. 分析Vue文件中的静态数据
5. 生成 `phase1_analysis.md`

### 3. 用户确认

用户审阅 `phase1_analysis.md` 后回复：
```
确认，可以继续
```

### 4. AI 自动执行

AI 自动完成 Phase 2-6

### 5. 用户验收

用户查看页面效果后反馈：
```
验收通过
```
或
```
有问题：[具体问题描述]
```

---

## 模板使用说明

### Phase 1 模板 (`phase1_template.md`)

**用途**：记录Vue文件中所有静态数据的分析结果

**关键内容**：
- 静态数据分类统计
- 详细数据清单（前端变量、当前值、应来源表）
- 数据依赖关系图
- Mock代码位置清单
- 新表需求分析

### Phase 2 模板 (`phase2_template.md`)

**用途**：用户确认数据获取策略

**关键内容**：
- 测试数据来源选择（现有/补充/新建）
- 需要创建的测试数据清单
- 新表需求确认
- API接口优先级

### Phase 3 模板 (`phase3_data_template.sql`)

**用途**：生成完整的测试数据SQL脚本

**关键内容**：
- 账户数据（学生/教师）
- 详细信息数据（student/teacher）
- 项目数据（关联教师）
- 申请数据（关联学生、项目、教师）
- 数据完整性验证

### Phase 4 模板 (`phase4_code_template.md`)

**用途**：记录代码变更内容

**关键内容**：
- 代码变更概览
- 详细代码变更（删除/新增/修改）
- API调用清单
- 数据字段映射验证

### Phase 5 模板 (`phase5_smoke_template.ps1`)

**用途**：自动化测试脚本

**测试内容**：
- 测试数据完整性验证
- API接口功能测试
- 关联数据完整性测试
- 边界情况测试

### Phase 6 模板 (`phase6_completion.md`)

**用途**：完成报告

**关键内容**：
- 迁移总结
- 测试数据统计
- API接口完成情况
- 测试结果
- 已知问题与限制

---

## 测试账号信息

公共测试账号信息存储在 `_common/test_credentials.txt`：

```
学生账号：test.student1 / Password123!
教师账号：test.teacher1 / Password123!
管理员账号：admin / Admin123!
```

---

## SQL 常用函数

常用的SQL辅助函数存储在 `_common/sql_functions.sql`：

- 随机数据生成函数
- 密码加密函数
- 日期时间函数
- 数据清理函数

---

## 工作流约定

### 1. 数据完整性

- 创建测试数据时必须包含所有关联数据
- 不得创建孤立数据（无外键引用的数据）
- 必须验证数据完整性

### 2. SQL 脚本规范

- 使用 `INSERT ... ON DUPLICATE KEY UPDATE` 避免重复插入
- SQL 语句要有注释说明
- 包含数据验证查询

### 3. 代码变更规范

- 删除的代码要有记录
- 新增的代码要有注释
- 保留降级方案

### 4. 测试规范

- API 必须有测试
- 关联关系必须验证
- 边界情况必须考虑

---

## 常见问题

### Q1: 如果需要新建数据库表怎么办？

A: 在 Phase 1 分析中明确标注需要新建的表，在 Phase 2 中必须等待用户确认后才能创建。

### Q2: 测试数据需要多全？

A: 原则是"做全套"。如果创建项目数据，必须同时创建关联的教师账户和教师详细信息。

### Q3: 如何处理已存在的数据？

A: SQL 脚本使用 `ON DUPLICATE KEY UPDATE`，如果数据已存在则更新，不存在则插入。

### Q4: 前端Mock数据可以保留吗？

A: 作为降级方案可以保留，但主要数据来源必须是API调用。

---

## 版本历史

| 版本 | 日期 | 变更内容 |
|------|------|---------|
| 1.0 | 2026-04-18 | 初始版本，创建完整工作流模板 |

---

**维护者**：AI 助手
**最后更新**：2026-04-18
