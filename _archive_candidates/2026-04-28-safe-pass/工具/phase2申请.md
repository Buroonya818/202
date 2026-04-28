## 前置内容介绍
这是一个使用java 21, springboot 3.5.11, vue3+vite的项目，dependencies有以下内容，你需要生成代码时加上注释
### ⚔️ 五大核心火力全解密

**1. Spring Web (通讯电台与火力接收器)**
* **它是干啥的：** 它是你的后端服务器能“听懂”前端 Vue 发来请求的唯一途径。没有它，你的后端就是一个哑巴。
* **你怎么用它：** 接下来让 AI 帮你写代码时，你会看到很多 `@RestController`、`@PostMapping("/api/login")` 这样的注解。这就是 Web 插件在帮你把网址（URL）和你的 Java 接口绑定起来。前端往这个地址发 JSON，Web 插件就会帮你接住。

**2. Spring Data JPA (全自动战壕挖掘机)**
* **它是干啥的：** 这是极其变态的“代码转 SQL”神器！在 Java 里，你根本不需要写 `INSERT INTO` 或者 `SELECT *`。
* **你怎么用它：** 你只要让 AI 写一个叫 `User` 的 Java 类（里面有账号密码字段），然后在类头上挂一个 `@Entity`，**JPA 就会自动跑到数据库里帮你建一张 User 表！** 然后 AI 会帮你生成一个 `UserRepository` 接口，你直接调用 `userRepository.save()` 就能存数据，调用 `userRepository.findAll()` 就能查全表。全程不碰一句 SQL！

**3. H2 Database (幽灵内存数据库)**
* **它是干啥的：** 咱们定好的“金蝉脱壳”神器。它不需要你安装任何 MySQL 软件，直接寄生在你的 Java 项目里。
* **你怎么用它：** **你根本不需要写代码来用它！** 你只需要在项目里的 `application.properties` (或 `.yml`) 文件里写三四行配置，告诉它“伪装成 MySQL 语法，数据存在本地文件中”。每次你点 VS Code 上的“运行”按钮，它就会在后台悄悄启动，接收 JPA 派发的所有建表和存取任务。

**4. Lombok (赛博外骨骼 / 代码压缩机)**
* **它是干啥的：** Java 是一门极其啰嗦的语言，定义一个变量，还要写十几行 `get()` 和 `set()` 方法才能读取。Lombok 直接把这些废话消灭。
* **你怎么用它：** 你在建数据库实体类（比如 User 类）的时候，直接在第一行写个 `@Data` 注解。然后——什么都不用管了！它会在编译时自动给你补齐所有极其繁琐的方法。你的代码文件会短得极其优雅（AI 最喜欢用这个，省 token）。

**5. Validation (边境安检处)**
* **它是干啥的：** 防御恶意攻击和脏数据的。
* **你怎么用它：** 比如有个字段是邮箱地址，你只要在上面加个 `@Email` 注解；比如密码不能为空，你加个 `@NotBlank`。前端如果瞎填一通发过来，甚至都不用经过你的业务逻辑代码，Validation 在大门口就直接拦截并抛出错误（400 Bad Request）。

## phase2 申请阶段
在当前代码结构基础上，（注意前后端）
结合当前已有的init-data.json中的学生，老师，项目的具体内容，完成以下逻辑：

# 战术指令文档：项目双选与志愿流转系统 (Project Selection & Application Flow)

## 0. 系统上下文与前置条件 (Context & Prerequisites)
* **已存在实体 (Existing Entities):** `Student` (学生), `Teacher` (教师), `Project` (项目).
* **待操作核心业务表 (Core Target Tables):**
  1. `Application` (申请数据库): 记录学生对项目的申请流转。字段包含：项目代码, 学生id, 教职工id, 是否申请Group Leader (boolean), 申请时间, 申请状态 (Status).
  2. `Project_Member` (项目成员数据库): 记录最终成功双选的结果。字段包含：记录id, 项目代码, 学生id, 录用时间, 成员身份 (普通/GL).

---

## 1. 阶段一：学生检索与志愿填报 (Student Search & Apply - Module 4)

### 1.1 检索项目 (Project Search)
* **普通检索 (Basic Search):** 支持关键词模糊匹配 (Keyword matching).
* **高级检索 (Advanced Search):** 支持多维度组合筛选，包括：教师所属院系 (Department), 项目标签 (Tag), 教师姓名 (Teacher Name), 录取人数 (Quota).

### 1.2 查看教师信息 (View Teacher Profile)
* **隐私约束规则 (Privacy Constraints):** * `IF` 教师隐私设置 (Privacy) == `True`: 学生在此时即可看见教师的手机号+邮箱。
  * `IF` 教师隐私设置 (Privacy) == `False`: 手机号和邮箱对学生隐藏，仅在**该学生被正式录取后**才可见。*(注意：请严格按照此处的 True/False 逻辑实现，不可自行翻转)*。

### 1.3 填写志愿 (Application Submission)
* **硬性约束 (Hard Constraints):** 每个学生最多允许提交 **5** 个申请 (Max limit: 5).
* **数据校验 (Data Validation):** * 必须选择所用简历。
  * 必须填写申请动机 (Motivation)，字数严格限制在 **150词以内** (< 150 words).
* **撤销机制 (Withdrawal):** 学生在教师处理前，可以撤回某个单一申请，或一键撤销所有申请。

---

## 2. 阶段二：教师筛选与面试调度 (Teacher Screening & Interview - Module 5 & 6)

### 2.1 查看申请清单 (View Applications)
* 教师可查看其名下项目的所有申请。
* 支持对申请学生进行筛选：包含院系 (Department)、专业 (Major)、年级 (Grade) 等。

### 2.2 面试调度 (Interview Scheduling)
* **操作流 (Workflow):** 教师在系统内发送面试邀请时，必须提供**多个备选时间点**。
* **学生响应 (Student Response):** 学生收到邀请后，选择“接受面试”并从备选时间中**挑选一个时间点**返回给教师，或者选择“拒绝面试”。
* *(特殊声明：视频面试本身通过外部腾讯会议进行，系统内无需实现音视频代码，只需完成状态流转和时间确认)*。

---

## 3. 阶段三：核心录取引擎与等候名单 (Offer Logic & Waiting List - Module 5)

这是整个系统最核心的算法逻辑，请严格按以下规则实现：

### 3.1 发放录取/拒信 (Issue Offers/Rejections)
* **超发机制 (Over-booking):** 教师最大发放的 Offer 数量 = 项目额定录取人数 (Quota) × **1.2**。(向下取整或向上取整由全局配置决定，默认向下取整)。
* **等候名单队列 (Waiting List Queue):** * 被教师标记为合格但未直接拿到 Offer 的学生，自动进入 Waiting List 队列。
* **顺延逻辑 (Cascading Offer Logic):** * `IF` 某个收到 Offer 的学生点击了“放弃 (Reject Offer)”:
  * `THEN` 系统自动唤醒该项目 Waiting List 中排名第一 (Rank 1) 的学生，并向其发放替补 Offer。以此类推。
* **补录通道 (Clearing Stage Trigger):** * `IF` 项目申请截止时间已到 `AND` 项目录取人数仍未满额:
  * `THEN` 教师可以向系统管理员 (ADMIN) 申请将该项目加入“第二轮志愿征集 (Phase 3)”。

### 3.2 角色分配 (Role Assignment)
* 教师可以在已录取或意向录取的学生中，分配 Group Leader 身份。

---

## 4. 阶段四：学生确认与最终归档 (Student Confirmation & Sliding - Module 6)

### 4.1 Offer 缓冲期机制 (2-Day Buffer Period)
* 学生收到 Offer 后，拥有两日 (48小时) 的决策缓冲期。
* **决策分支 A：接受 Offer (Accept)** * 触发级联操作：该学生对**其他所有项目**的申请状态立即变更为“已作废 (Invalidated/Withdrawn)”。
  * 触发归档操作：系统将该学生写入 `Project_Member` (项目成员数据库)，确认获得录取。
* **决策分支 B：放弃 Offer (Reject)** * 当前申请状态变更为“已拒绝”。
  * 学生继续等待其他项目的出炉结果。

### 4.2 滑档结算 (Sliding / Clearing Resolution)
* 随着所有志愿流程结束，系统判定：
  * `IF` 最终是否被任意志愿录取 == `Yes` -> 流程结束，写入成员库。
  * `IF` 最终是否被任意志愿录取 == `No` -> 该学生被标记为“滑档，无offer (Slided)”，获得参加下一轮“志愿征集”的资格。




















我提出几个问题。
1. 现在我试了一遍后，发现教师发送学生时间，学生接受面试后。教师无法发放offer或拒信。（反而还是发送面试的窗口）。你需要修改这个逻辑.
2. 我希望在开发界面全部做成中文界面（UTF-8），你把各个前端都改成中文。
3. 教师给出面试日期时，不应该手动输入，而是要做一个日历表，教师选日历。然后是时间表，教师选时间。
4. 完成我的这些逻辑，刚刚你好像忘了


### 2.2 面试调度 (Interview Scheduling)
* **操作流 (Workflow):** 教师在系统内发送面试邀请时，必须提供**多个备选时间点**。
* **学生响应 (Student Response):** 学生收到邀请后，选择“接受面试”并从备选时间中**挑选一个时间点**返回给教师，或者选择“拒绝面试”。
* *(特殊声明：视频面试本身通过外部腾讯会议进行，系统内无需实现音视频代码，只需完成状态流转和时间确认)*。

---

## 3. 阶段三：核心录取引擎与等候名单 (Offer Logic & Waiting List - Module 5)

这是整个系统最核心的算法逻辑，请严格按以下规则实现：

### 3.1 发放录取/拒信 (Issue Offers/Rejections)
* **超发机制 (Over-booking):** 教师最大发放的 Offer 数量 = 项目额定录取人数 (Quota) × **1.2**。(向下取整或向上取整由全局配置决定，默认向下取整)。
* **等候名单队列 (Waiting List Queue):** * 被教师标记为合格但未直接拿到 Offer 的学生，自动进入 Waiting List 队列。
* **顺延逻辑 (Cascading Offer Logic):** * IF 某个收到 Offer 的学生点击了“放弃 (Reject Offer)”:
  * THEN 系统自动唤醒该项目 Waiting List 中排名第一 (Rank 1) 的学生，并向其发放替补 Offer。以此类推。
* **补录通道 (Clearing Stage Trigger):** * IF 项目申请截止时间已到 AND 项目录取人数仍未满额:
  * THEN 教师可以向系统管理员 (ADMIN) 申请将该项目加入“第二轮志愿征集 (Phase 3)”。

### 3.2 角色分配 (Role Assignment)
* 教师可以在已录取或意向录取的学生中，分配 Group Leader 身份。

---

## 4. 阶段四：学生确认与最终归档 (Student Confirmation & Sliding - Module 6)

### 4.1 Offer 缓冲期机制 (2-Day Buffer Period)
* 学生收到 Offer 后，拥有两日 (48小时) 的决策缓冲期。
* **决策分支 A：接受 Offer (Accept)** * 触发级联操作：该学生对**其他所有项目**的申请状态立即变更为“已作废 (Invalidated/Withdrawn)”。
  * 触发归档操作：系统将该学生写入 Project_Member (项目成员数据库)，确认获得录取。
* **决策分支 B：放弃 Offer (Reject)** * 当前申请状态变更为“已拒绝”。
  * 学生继续等待其他项目的出炉结果。

### 4.2 滑档结算 (Sliding / Clearing Resolution)
* 随着所有志愿流程结束，系统判定：
  * IF 最终是否被任意志愿录取 == Yes -> 流程结束，写入成员库。
  * IF 最终是否被任意志愿录取 == No -> 该学生被标记为“滑档，无offer (Slided)”，获得参加下一轮“志愿征集”的资格。






  我给你说几个修改点：
1. 学生申请表的状态只有这几个指定的（唯独这个使用英文）：Pending，Accepted, Provisional Accepted，Rejected，Withdrawn
2. 你最好给我解释解释教师为什么能把学生放在候选名单中？流程理论上应该是发送面试邀请，收到面试肯定/否定的答复后，再进行同意/拒绝。并没有候选这个选项，每个老师可以发额定录取人数的120%的offer。
3. 学生总共只能申请5个project，即使被拒绝，也无法增加新的。
4. 学生被录取后不应该显示面试时间选择框了，而是标记为Provisional Accepted，学生可以有多个此状态，但是一旦接受一个，那个就会变成Accepted，其他全部变成Rejected状态。

