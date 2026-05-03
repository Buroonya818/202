# Application 流程图通俗版：三端按钮与状态变化

Last updated: 2026-05-03

这份是给报告、展示、组员讲解用的通俗版。上一份 `application_state_machine_flowcharts.md` 更偏技术状态机；这一份重点回答：

- 学生端、教师端、管理员端分别点了什么按钮？
- 点完以后后端状态变成什么？
- 页面接下来会显示什么，或者跳到哪里？

## 0. 一句话先讲清楚

普通志愿像“完整招聘流程”：学生申请，老师面试，老师发 offer，学生确认，最后进入项目。

征集志愿像“补录流程”：管理员先打开全局征集，老师再把未招满项目打开给学生，学生只能选 1 个，老师通过后直接录取，不再走面试和 48 小时 offer。

## 1. 三端按钮总表

| 角色 | 页面位置 | 用户点击 | 后端接口 | 状态变化 | 用户看到的结果 |
|---|---|---|---|---|---|
| 学生 | `/student/hall` 项目大厅 | `立即申请` -> 弹窗 `确认提交` | `POST /api/flow/student/applications` | 普通阶段：`PENDING / SUBMITTED`；征集阶段：`PENDING / SUBMITTED / secondRoundApplication=true` | 项目卡片变成已申请；申请记录出现在 `/student/tracker` |
| 学生 | `/student/tracker` | `Withdraw` | `POST /api/flow/student/applications/{id}/withdraw` | `PENDING -> WITHDRAWN` | Tracker 显示 Withdrawn |
| 学生 | `/student/tracker` 或 `/student/offer` | `Respond` / `Accept Slot` | `POST /api/flow/student/applications/{id}/interview-response` | `PENDING` 不变，但 `interviewAccepted=true`，展示为 `INTERVIEW_CONFIRMED` | 面试从“待回复”变成“已确认” |
| 学生 | `/student/offer` | `Decline` | `POST /api/flow/student/applications/{id}/interview-response` | `PENDING` 不变，但 `interviewAccepted=false`，展示为 `INTERVIEW_DECLINED` | 面试显示已拒绝 |
| 学生 | `/student/offer` | `Accept Offer` | `POST /api/flow/student/applications/{id}/offer-response` | `PROVISIONAL_ACCEPTED -> ACCEPTED`，生成 `ProjectMember` | 进入 `/student/workspace`，其他未结束申请自动关闭为 `REJECTED` |
| 学生 | `/student/offer` | `Decline Offer` | `POST /api/flow/student/applications/{id}/offer-response` | `PROVISIONAL_ACCEPTED -> REJECTED` | Offer 卡片变成已拒绝 |
| 学生 | `/student/workspace` | `Request Exit` -> 弹窗 `Submit` | `POST /api/flow/student/members/{memberId}/termination-request` | `ProjectMember ACTIVE -> PENDING_TERMINATION`，Application 仍是 `ACCEPTED` | Workspace 锁定，等待老师审批 |
| 教师 | `/teacher/applications` | `Interview` | 跳转 `/teacher/applications/interview` | 还不改状态 | 进入面试安排页 |
| 教师 | `/teacher/applications/interview` | `Send Interview Invite` | `POST /api/flow/teacher/schedule` | `PENDING` 不变，写入 `interviewSlots`，展示为 `INTERVIEW_INVITED` | 学生端看到面试邀请 |
| 教师 | `/teacher/applications` | `Offer` | `POST /api/flow/teacher/offers` | 普通：`PENDING -> PROVISIONAL_ACCEPTED`；征集：`PENDING -> ACCEPTED` | 普通学生收到待确认 offer；征集学生直接录取 |
| 教师 | `/teacher/applications` | `Reject` | `POST /api/flow/teacher/offers` | `PENDING -> REJECTED` | 学生端申请显示 Rejected |
| 教师 | `/teacher/applications` | `Open 征集志愿` | `POST /api/flow/teacher/projects/{projectCode}/second-round-request` | `project.secondRoundRequested=true` | 该项目进入征集池，学生大厅可见 |
| 教师 | `/teacher/workspace/projects/{projectCode}` | `Review Exit Request` -> `Approve Exit` | `POST /api/flow/teacher/members/{memberId}/termination-decision` | Application `ACCEPTED -> WITHDRAWN`，删除 `ProjectMember` | 学生退出项目，可在征集开放后参与征集 |
| 教师 | `/teacher/workspace/projects/{projectCode}` | `Review Exit Request` -> `Reject Exit` | 同上 | `ProjectMember PENDING_TERMINATION -> ACTIVE`，Application 保持 `ACCEPTED` | 学生继续属于原项目 |
| 管理员 | `/admin/second-round` | `Initialize global 征集志愿` | `POST /api/admin/second-round/initialize` | 全局 `secondRoundEnabled=true`；普通未完成申请关闭为 `WITHDRAWN`；未审批退出请求失效 | 学生大厅切到征集模式，教师可打开未满项目 |

## 2. 学生端：从申请到进入项目

```mermaid
flowchart TD
    S0["学生进入 /student/hall 项目大厅"] --> S1{"页面当前是什么模式？"}

    S1 -->|"普通模式"| S2["看到普通项目<br/>最多可以占用 5 个申请位"]
    S1 -->|"征集模式"| S3["看到征集项目<br/>只允许提交 1 个征集志愿"]

    S2 -->|"点 立即申请"| S4["打开提交项目申请弹窗"]
    S3 -->|"点 立即申请"| S4

    S4 -->|"填写简历和申请理由<br/>点 确认提交"| S5["后端创建 Application<br/>status=PENDING<br/>phase=SUBMITTED"]

    S5 -->|"普通申请"| S6["/student/tracker 显示 Submitted<br/>等待老师处理"]
    S5 -->|"征集申请"| S7["/student/tracker 显示 Submitted<br/>等待老师直接 Offer 或 Reject"]

    S6 -->|"学生点 Withdraw"| S8["status=WITHDRAWN<br/>显示已撤回"]
    S6 -->|"老师发面试邀请"| S9["/student/offer 出现 Interview Invitation"]

    S9 -->|"学生点 Accept Slot"| S10["phase=INTERVIEW_CONFIRMED<br/>面试已确认"]
    S9 -->|"学生点 Decline"| S11["phase=INTERVIEW_DECLINED<br/>面试已拒绝"]

    S10 -->|"老师发 Offer"| S12["/student/offer 出现 Offer Received<br/>status=PROVISIONAL_ACCEPTED"]
    S12 -->|"学生点 Accept Offer"| S13["status=ACCEPTED<br/>生成 ProjectMember<br/>进入 /student/workspace"]
    S12 -->|"学生点 Decline Offer"| S14["status=REJECTED<br/>流程结束"]

    S7 -->|"老师征集阶段点 Offer"| S15["status=ACCEPTED<br/>不需要学生再次确认<br/>直接进入 Workspace"]
    S7 -->|"老师点 Reject"| S14
```

学生端可以这样解释：

- `立即申请` 是入口，普通和征集复用同一个提交按钮。
- 普通阶段提交后，后面可能出现面试、offer、学生确认。
- 征集阶段提交后，后面只有老师直接通过或拒绝，没有面试确认和 48 小时 offer 确认。
- 学生只要 `Accept Offer` 成功，就会锁定申请入口，不能继续申请其他项目。

## 3. 教师端：从处理申请到发结果

```mermaid
flowchart TD
    T0["教师进入 /teacher/applications"] --> T1["选择项目卡片或查看全部申请"]
    T1 --> T2{"当前是否征集阶段？"}

    T2 -->|"普通阶段"| T3["可以选择学生后点 Interview"]
    T3 --> T4["跳转 /teacher/applications/interview"]
    T4 -->|"填写线上/线下面试信息<br/>添加时间段<br/>点 Send Interview Invite"| T5["学生申请仍是 PENDING<br/>但展示为 INTERVIEW_INVITED"]

    T5 --> T6{"学生是否回应面试？"}
    T6 -->|"学生 Accept Slot"| T7["展示为 INTERVIEW_CONFIRMED"]
    T6 -->|"学生 Decline"| T8["展示为 INTERVIEW_DECLINED"]

    T7 -->|"教师点 Offer"| T9["普通 offer 发出<br/>status=PROVISIONAL_ACCEPTED<br/>等待学生 Accept Offer"]
    T7 -->|"教师点 Reject"| T10["status=REJECTED"]
    T8 -->|"教师点 Reject"| T10

    T2 -->|"征集阶段"| T11["Interview 按钮隐藏或不可用<br/>老师直接 Offer / Reject"]
    T11 -->|"选择征集申请后点 Offer"| T12["status=ACCEPTED<br/>直接录取并生成 ProjectMember"]
    T11 -->|"选择征集申请后点 Reject"| T10

    T9 -->|"学生接受 offer"| T13["学生进入 Workspace<br/>老师在 /teacher/workspace 看到成员"]
```

教师端最容易讲错的地方：

- 普通阶段的 `Offer` 不是最终录取，只是 `PROVISIONAL_ACCEPTED`，还要等学生点 `Accept Offer`。
- 征集阶段的 `Offer` 是直接录取，后端直接把申请改成 `ACCEPTED`。
- 征集阶段不走 `Interview`，页面也会提醒“征集志愿阶段不需要面试，请直接 Offer 或 Reject”。

## 4. 管理员端：打开征集志愿

```mermaid
flowchart TD
    A0["管理员进入 /admin/second-round"] --> A1["查看征集志愿说明和影响范围"]
    A1 -->|"点 Initialize global 征集志愿"| A2["第一次确认弹窗<br/>说明会关闭普通未完成申请"]
    A2 -->|"点 Initialize / Continue"| A3["第二次确认弹窗<br/>最终确认"]
    A3 -->|"确认"| A4["调用 POST /api/admin/second-round/initialize"]

    A4 --> A5["系统打开全局开关<br/>secondRoundEnabled=true"]
    A4 --> A6["普通 PENDING / PROVISIONAL_ACCEPTED<br/>统一变成 WITHDRAWN<br/>note=WITHDRAWN_BY_SECOND_ROUND_OPEN"]
    A4 --> A7["未审批退出申请失效<br/>ProjectMember 回到 ACTIVE"]

    A5 --> A8["教师端解锁 Open 征集志愿 按钮"]
    A6 --> A9["学生端普通未完成申请显示<br/>征集志愿开放，普通申请已关闭"]
    A8 -->|"教师为未满项目点 Open 征集志愿"| A10["项目进入征集池<br/>project.secondRoundRequested=true"]
    A10 --> A11["学生项目大厅只显示征集项目"]
```

管理员端可以这样解释：

- 管理员不是录取某个学生，而是切换系统阶段。
- 这个动作会影响所有普通未完成申请，所以页面做了两次确认。
- 管理员打开的是“全局征集窗口”；老师还需要为具体未满项目点 `Open 征集志愿`，学生才会在大厅看到该项目。

## 5. 征集志愿：三端一起看

```mermaid
flowchart LR
    subgraph Admin["管理员"]
        A1["/admin/second-round<br/>点 Initialize global 征集志愿"]
        A2["全局征集开启"]
    end

    subgraph Teacher["教师"]
        T1["/teacher/applications<br/>看到未满项目"]
        T2["点 Open 征集志愿"]
        T3["收到征集申请后<br/>点 Offer 或 Reject"]
    end

    subgraph Student["学生"]
        S1["/student/hall<br/>大厅切换为征集模式"]
        S2["点 立即申请<br/>确认提交"]
        S3["等待结果"]
        S4["通过后进入 Workspace"]
    end

    A1 --> A2
    A2 --> T1
    T1 --> T2
    T2 --> S1
    S1 --> S2
    S2 --> S3
    S3 -->|"教师 Offer"| T3
    T3 -->|"接受"| S4
    T3 -->|"拒绝"| S3
```

注意这里的顺序：

1. 管理员先打开全局征集。
2. 教师再打开具体未满项目。
3. 学生才能在大厅看到并提交征集志愿。
4. 教师处理征集志愿时，直接 `Offer / Reject`，没有面试步骤。

## 6. 录取后退出：为什么要在征集开放前完成

```mermaid
flowchart TD
    E0["学生已经 Accept Offer<br/>Application=ACCEPTED<br/>ProjectMember=ACTIVE"] --> E1["进入 /student/workspace"]
    E1 -->|"点 Request Exit"| E2{"全局征集是否已经开放？"}

    E2 -->|"未开放"| E3["填写原因，点 Submit"]
    E3 --> E4["ProjectMember=PENDING_TERMINATION<br/>Workspace 临时锁定"]
    E4 --> E5["教师进入 /teacher/workspace/projects/{code}<br/>看到 Review Exit Request"]

    E5 -->|"教师点 Approve Exit"| E6["Application=WITHDRAWN<br/>note=WITHDRAWN_AFTER_APPROVED_EXIT<br/>ProjectMember 删除"]
    E6 --> E7["学生不再属于原项目<br/>征集开放后可参与征集"]

    E5 -->|"教师点 Reject Exit"| E8["ProjectMember=ACTIVE<br/>Application 保持 ACCEPTED"]
    E8 --> E9["学生继续留在原项目<br/>不能参加征集"]

    E2 -->|"已开放"| E10["不能提交退出申请<br/>学生继续留在原项目"]
    E4 -->|"管理员先点 Initialize global 征集志愿"| E11["退出申请失效<br/>ProjectMember 回到 ACTIVE"]
    E11 --> E9
```

这张图可以用来解释一个重要规则：

只有“学生申请退出”和“教师批准退出”都发生在管理员开放征集之前，学生才会被释放出来参加征集。否则学生仍然属于原项目。

## 7. 页面跳转关系简图

```mermaid
flowchart TD
    S_HALL["学生 /student/hall<br/>项目大厅"] -->|"查看详情"| S_DETAIL["/student/projects/{projectCode}"]
    S_HALL -->|"立即申请成功"| S_TRACKER["/student/tracker<br/>我的申请"]
    S_TRACKER -->|"Respond / View / 查看时间线"| S_OFFER["/student/offer<br/>面试与 Offer"]
    S_OFFER -->|"Accept Offer 成功"| S_WORK["/student/workspace"]
    S_WORK -->|"Request Exit"| S_WORK_LOCK["Workspace 锁定等待审批"]

    T_APP["教师 /teacher/applications"] -->|"Publish New Project"| T_PUB["/teacher/applications/publish"]
    T_APP -->|"Interview"| T_INT["/teacher/applications/interview"]
    T_APP -->|"Profile"| T_CAND["/teacher/applications/candidates/{applicationId}"]
    T_APP -->|"Offer / Reject"| T_APP
    T_APP -->|"Open 征集志愿"| T_APP
    T_WS["教师 /teacher/workspace"] -->|"打开项目"| T_WSP["/teacher/workspace/projects/{projectCode}"]
    T_WSP -->|"Review Exit Request"| T_WSP

    A_ADMIN["管理员 /admin/second-round"] -->|"Initialize global 征集志愿"| A_ADMIN
```

## 8. 最适合放报告里的简短版本

如果报告篇幅有限，可以只放下面这张总图：

```mermaid
flowchart TD
    N1["普通阶段：学生点 立即申请"] --> N2["Application=PENDING<br/>展示为 SUBMITTED"]
    N2 --> N3["教师点 Interview<br/>学生看到面试邀请"]
    N3 --> N4["学生点 Accept Slot<br/>展示为 INTERVIEW_CONFIRMED"]
    N4 --> N5["教师点 Offer<br/>普通 offer=PENDING CONFIRMATION<br/>status=PROVISIONAL_ACCEPTED"]
    N5 --> N6["学生点 Accept Offer<br/>status=ACCEPTED<br/>生成 ProjectMember"]

    N2 -->|"教师 Reject 或学生 Withdraw"| END1["REJECTED / WITHDRAWN"]
    N5 -->|"学生 Decline Offer 或超时"| END1

    N6 --> W1["学生进入 Workspace"]
    W1 -->|"征集开放前点 Request Exit"| W2["老师 Approve 后<br/>ACCEPTED -> WITHDRAWN<br/>学生可参加征集"]

    A1["管理员点 Initialize global 征集志愿"] --> A2["关闭普通未完成申请<br/>PENDING/PROVISIONAL_ACCEPTED -> WITHDRAWN"]
    A2 --> T1["教师点 Open 征集志愿<br/>未满项目进入征集池"]
    T1 --> S1["学生大厅切为征集模式<br/>只能提交 1 个征集志愿"]
    S1 --> T2["教师点 Offer / Reject"]
    T2 -->|"Offer"| S2["直接 ACCEPTED<br/>无面试，无 48h 确认"]
    T2 -->|"Reject"| END2["REJECTED"]
```

这张压缩图适合表达主线；前面的角色拆分图适合答辩时解释细节。
