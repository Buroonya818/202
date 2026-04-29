# Application 状态码与征集志愿流程对照

Last updated: 2026-04-29

这份文档用于确认数据库里已有状态码、用户能理解的状态类型，以及普通志愿、征集志愿、录取后退出之间的状态切换。

结论先写在前面：这次不新增 `EXITED` 或 `CLOSED_BY_SECOND_ROUND`。录取后退出、学生主动撤回、管理员开放征集时统一关闭普通申请，都使用已有的 `WITHDRAWN` 状态码。

## 1. 数据库里已有的核心状态码

### application.status

代码位置：`backend/src/main/java/com/cpt202/backend/enums/ApplicationStatus.java`

```text
PENDING
PROVISIONAL_ACCEPTED
ACCEPTED
REJECTED
WITHDRAWN
```

用户视角含义：

```text
PENDING
  申请还在处理中。
  它可能是刚提交、已收到面试邀请、已确认面试、已拒绝面试但老师还没最终拒绝。
  数据库只存 PENDING；更细的阶段由 interview 字段推导。

PROVISIONAL_ACCEPTED
  老师已经发 offer，但学生还没确认。
  普通志愿会进入这个状态，并有 48 小时确认时间。

ACCEPTED
  学生最终进入项目。
  系统会创建 project_member，并同步项目当前成员数。

REJECTED
  申请被拒绝，或 offer 超时/学生拒绝 offer。
  它是终态，学生不能再用这条申请继续流程。

WITHDRAWN
  申请被撤回或被系统关闭。
  这次需求决定：所有“撤回/关闭/退出后释放”的 application 最终都用这个状态码。
```

### application 的辅助字段

这些不是状态码，但会影响用户看到的类型：

```text
second_round_application
  false：普通志愿申请
  true：征集志愿申请

special_approval
  false：普通入口创建的申请
  true：special request 被管理员批准后创建的普通申请

special_request_id
  special request 创建的申请会关联原特殊申请材料

withdrawn_at
  申请变成 WITHDRAWN 的时间

offer_expire_at
  普通 offer 的 48 小时过期时间

interview_slots / selected_interview_slot / interview_accepted
  application.status 仍然是 PENDING，但前端据此显示不同阶段

note
  目前已有字段。若后续要在前端区分 WITHDRAWN 的原因，可以写入人类可读原因。
```

### application phase

代码位置：`backend/src/main/java/com/cpt202/backend/enums/ApplicationPhase.java`

`ApplicationPhase` 不是数据库主状态，它是给前端展示用的阶段。

```text
SUBMITTED
INTERVIEW_INVITED
INTERVIEW_CONFIRMED
INTERVIEW_DECLINED
OFFER_SENT
ACCEPTED
REJECTED
WITHDRAWN
```

当前推导关系：

```text
status = WITHDRAWN -> phase = WITHDRAWN
status = REJECTED -> phase = REJECTED
status = ACCEPTED -> phase = ACCEPTED
status = PROVISIONAL_ACCEPTED -> phase = OFFER_SENT
status = PENDING -> 根据面试字段推导
```

`PENDING` 下的阶段推导：

```text
征集志愿申请 -> SUBMITTED
没有 interview_slots -> SUBMITTED
有 interview_slots 且 interview_accepted = null -> INTERVIEW_INVITED
有 interview_slots 且 interview_accepted = true -> INTERVIEW_CONFIRMED
有 interview_slots 且 interview_accepted = false -> INTERVIEW_DECLINED
```

### project 相关状态

代码位置：`backend/src/main/java/com/cpt202/backend/enums/ProjectStatus.java`

```text
DRAFT
AVAILABLE
CLOSED
REQUESTED
AGREED
ARCHIVED
COMPLETED
```

征集志愿主要依赖这些字段：

```text
project.status = AVAILABLE
project.second_round_requested = true
project.current_members < project.capacity
system_policy_settings.second_round_enabled = true
```

### project_member 状态

代码位置：`backend/src/main/java/com/cpt202/backend/enums/ProjectMemberStatus.java`

```text
ACTIVE
PENDING_TERMINATION
TERMINATED
```

当前征集志愿需求里，你已经确认：退出成功后不保留项目成员历史，直接删除或移除当前成员关系，并同步减少 `current_members`。因此这次不依赖 `TERMINATED` 表示退出历史。

### special request 状态

代码位置：`backend/src/main/java/com/cpt202/backend/enums/SpecialRequestStatus.java`

```text
PENDING
APPROVED
REJECTED
```

special request 是学生特殊情况提交材料，管理员批准后创建一条普通 `Application`。它不是征集志愿。

## 2. 人类可读类型

数据库状态码保持简单，前端/文案可以按场景显示成更清楚的类型。

```text
普通申请处理中
  application.status = PENDING
  second_round_application = false

普通 offer 待确认
  application.status = PROVISIONAL_ACCEPTED
  second_round_application = false

普通录取成功
  application.status = ACCEPTED
  second_round_application = false
  project_member 存在

征集志愿处理中
  application.status = PENDING
  second_round_application = true

征集志愿录取成功
  application.status = ACCEPTED
  second_round_application = true
  project_member 存在

学生主动撤回
  application.status = WITHDRAWN
  withdrawn_at 有值
  典型来源：学生点击撤回普通 pending 申请

征集开放后普通申请关闭
  application.status = WITHDRAWN
  withdrawn_at 有值
  典型来源：管理员开放征集志愿时，系统统一关闭未最终录取的普通申请

录取后退出项目成功
  application.status = WITHDRAWN
  withdrawn_at 有值
  典型来源：学生已 accepted，征集开放前申请退出，老师批准
  project_member 被移除
  project.current_members 同步减少
```

如果只看 `application.status`，以上三类都会是 `WITHDRAWN`。用户已确认：前端需要拆分为不同展示类型。数据库状态码仍然不变，后端应该在响应 DTO 里返回一个不入库的展示类型，或者在已有 `note` 字段里写入原因后再由 DTO 转换为展示类型。

确认采用的人类可读展示类型，不作为数据库 enum：

```text
STUDENT_WITHDRAWN
  文案：已撤回申请

WITHDRAWN_BY_SECOND_ROUND_OPEN
  文案：征集志愿开放，普通申请已关闭

WITHDRAWN_AFTER_APPROVED_EXIT
  文案：已退出项目
```

## 3. 普通志愿状态切换

### 学生提交普通申请

```text
学生提交普通志愿
  -> application.status = PENDING
  -> second_round_application = false
  -> phase = SUBMITTED
```

### 老师发面试邀请

```text
老师发面试邀请
  -> application.status 仍然是 PENDING
  -> interview_slots 写入候选时间
  -> interview_accepted = null
  -> phase = INTERVIEW_INVITED
```

### 学生接受面试

```text
学生选择面试时间
  -> application.status 仍然是 PENDING
  -> selected_interview_slot = 学生选择的时间
  -> interview_accepted = true
  -> phase = INTERVIEW_CONFIRMED
```

### 学生拒绝面试

```text
学生拒绝面试
  -> application.status 仍然是 PENDING
  -> selected_interview_slot = null
  -> interview_accepted = false
  -> phase = INTERVIEW_DECLINED
```

### 老师拒绝申请

```text
老师拒绝普通申请
  -> application.status = REJECTED
  -> phase = REJECTED
```

### 老师发普通 offer

```text
老师给普通申请发 offer
  -> application.status = PROVISIONAL_ACCEPTED
  -> offer_expire_at = 当前时间 + 48 小时
  -> phase = OFFER_SENT
```

### 学生接受普通 offer

```text
学生接受 offer
  -> application.status = ACCEPTED
  -> phase = ACCEPTED
  -> 创建或更新 project_member
  -> project.current_members 同步增加
  -> 学生其他未终态申请变成 REJECTED
```

### 学生拒绝普通 offer 或 offer 超时

```text
学生拒绝 offer
  -> application.status = REJECTED
  -> offer_expire_at 清空

offer 超过 48 小时
  -> application.status = REJECTED
  -> offer_expire_at 清空
```

### 学生主动撤回普通申请

```text
学生撤回 pending 申请
  -> application.status = WITHDRAWN
  -> withdrawn_at = 当前时间
  -> 老师端不再把它作为有效申请处理
```

当前代码只允许 `PENDING` 状态主动撤回。已经发 offer 的 `PROVISIONAL_ACCEPTED` 不能走普通撤回按钮。

## 4. 征集志愿状态切换

### 老师申请项目参加征集

```text
老师项目未招满
  -> 老师点击申请参加征集
  -> project.second_round_requested = true
  -> project.second_round_requested_at = 当前时间
```

项目本身仍然是 `AVAILABLE`，不是老师直接开放征集。真正开放由管理员决定。

### 管理员开放征集志愿

```text
管理员点击开放征集志愿
  -> system_policy_settings.second_round_enabled = true
  -> system_policy_settings.second_round_initialized_at = 当前时间
  -> 未最终录取的普通申请统一改为 WITHDRAWN
  -> 这些 application.withdrawn_at = 当前时间
  -> 老师端不再显示这些普通申请
  -> 学生项目大厅切换为征集志愿大厅
```

这里“未最终录取的普通申请”建议包括：

```text
PENDING
PROVISIONAL_ACCEPTED
```

是否也处理已经 `REJECTED` 的普通申请：可以不动，因为它们本来就是终态。

是否处理已经 `WITHDRAWN` 的普通申请：可以不动，因为它们已经是撤回状态。

是否处理已经 `ACCEPTED` 的普通申请：不能自动撤回。已录取学生只有在征集开放前完成退出审批，才会被释放出来。

### 学生提交征集志愿

```text
符合条件的学生提交征集志愿
  -> application.status = PENDING
  -> second_round_application = true
  -> phase = SUBMITTED
  -> 只能提交 1 个征集志愿
```

征集志愿项目必须满足：

```text
project.status = AVAILABLE
project.second_round_requested = true
project.current_members < project.capacity
system_policy_settings.second_round_enabled = true
```

### 征集志愿录取

```text
老师或委托审核人通过征集申请
  -> application.status = ACCEPTED
  -> offer_expire_at = null
  -> phase = ACCEPTED
  -> 创建 project_member
  -> project.current_members 同步增加
```

征集志愿不走普通 48 小时 offer 确认，也不走面试阶段。

### 征集志愿拒绝

```text
老师或委托审核人拒绝征集申请
  -> application.status = REJECTED
  -> phase = REJECTED
```

## 5. 已录取学生退出后参加征集

这是需要补齐的后端流程。

### 退出申请发起

```text
学生已经 ACCEPTED
  -> project_member 存在
  -> 学生在征集开放前申请退出
  -> application.status 仍然保持 ACCEPTED
  -> project_member 仍然保留
```

原因：老师还没批准前，学生仍然属于原项目，不能提前进入征集池。

### 老师批准退出

```text
老师在征集开放前批准退出
  -> 原 accepted application.status = WITHDRAWN
  -> application.withdrawn_at = 当前时间
  -> 删除或移除 project_member
  -> project.current_members 同步减少
  -> 学生变成未最终录取状态
```

因为你已经决定直接用 `WITHDRAWN`，这里不再新增 `EXITED`。

### 老师拒绝退出

```text
老师拒绝退出
  -> application.status 保持 ACCEPTED
  -> project_member 保持存在
  -> 学生不能参加征集志愿
```

### 征集开放后仍未批准的退出申请

```text
管理员开放征集志愿时
  -> 未审批通过的退出申请不再生效
  -> application.status 保持 ACCEPTED
  -> project_member 保持存在
  -> 学生不能参加本次征集志愿
```

这里不能把 `ACCEPTED` 自动改成 `WITHDRAWN`，否则等于管理员替老师批准了退出。

## 6. special request 状态切换

special request 保留，但它不是征集志愿。

```text
学生提交特殊情况材料
  -> special_project_request.status = PENDING

管理员拒绝
  -> special_project_request.status = REJECTED
  -> 不创建 application

管理员批准
  -> special_project_request.status = APPROVED
  -> 创建一条普通 application
  -> application.status = PENDING
  -> application.special_approval = true
  -> application.special_request_id = 原 special request id
```

管理员批准后的 application 继续走普通志愿流程，不自动进入征集志愿。

## 7. 总流程变化确认

新的征集志愿流程可以理解为：

```text
普通阶段
  -> 学生提交普通申请
  -> 老师处理面试和 offer
  -> 学生可能被录取，或滑档

征集开放前
  -> 未招满项目的老师申请参加征集
  -> 已录取但想退出的学生申请退出
  -> 老师必须在开放前批准，学生才算退出成功

管理员开放征集
  -> 系统进入征集阶段
  -> 未最终录取的普通申请统一 WITHDRAWN
  -> 未批准的退出申请失效
  -> 项目大厅只展示征集项目

征集阶段
  -> 符合条件学生只能提交 1 个征集志愿
  -> 征集志愿不走面试和 48 小时 offer
  -> 老师或委托审核人通过后直接 ACCEPTED
```

这个版本的核心取舍是：数据库状态码保持简单，所有撤回/关闭/退出后的 application 都归到 `WITHDRAWN`。如果后续前端需要展示更细原因，需要靠后端返回展示类型或使用已有 `note`/日志记录原因，而不是新增 application 状态码。
