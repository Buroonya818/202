# Application 状态机与三端交互流程图

Last updated: 2026-05-03

这份图以当前代码为准，用来解释普通志愿、征集志愿，以及学生端、教师端、管理员端之间的状态切换关系。

## 1. 核心状态与展示相位

数据库主状态 `ApplicationStatus` 保持很少：

```text
PENDING
PROVISIONAL_ACCEPTED
ACCEPTED
REJECTED
WITHDRAWN
```

前端真正看到的流程阶段不是只看 `status`，而是由后端 `ApplicationPhaseResolver` 用 `status + interview fields + secondRoundApplication` 推导。

```mermaid
flowchart TD
    A["Application 记录"] --> B{"status 是什么？"}

    B -->|"PENDING"| P{"secondRoundApplication = true?"}
    P -->|"是"| SR_SUB["phase = SUBMITTED<br/>征集志愿申请<br/>跳过面试和 48h offer"]
    P -->|"否"| I{"是否已有 interviewSlots?"}

    I -->|"没有"| N_SUB["phase = SUBMITTED<br/>普通志愿刚提交"]
    I -->|"有"| IA{"interviewAccepted"}
    IA -->|"null"| N_INV["phase = INTERVIEW_INVITED<br/>教师已发面试邀请，等待学生回应"]
    IA -->|"true"| N_CON["phase = INTERVIEW_CONFIRMED<br/>学生已选择面试时间"]
    IA -->|"false"| N_DEC["phase = INTERVIEW_DECLINED<br/>学生拒绝面试"]

    B -->|"PROVISIONAL_ACCEPTED"| OFFER["phase = OFFER_SENT<br/>普通 offer 已发出，学生 48h 内确认"]
    B -->|"ACCEPTED"| ACCEPT["phase = ACCEPTED<br/>学生进入项目，生成 ProjectMember"]
    B -->|"REJECTED"| REJECT["phase = REJECTED<br/>申请结束"]
    B -->|"WITHDRAWN"| WITHDRAW["phase = WITHDRAWN<br/>撤回/征集开放关闭/批准退出都复用此状态"]
```

## 2. 普通志愿状态机

普通志愿是完整的“申请、面试、offer、学生确认”流程。

```mermaid
flowchart TD
    START["学生未申请该项目"] -->|"学生提交普通志愿<br/>POST /api/flow/student/applications"| SUB["status=PENDING<br/>phase=SUBMITTED<br/>secondRoundApplication=false"]

    SUB -->|"学生撤回<br/>POST /student/applications/{id}/withdraw"| WD_STU["status=WITHDRAWN<br/>note=STUDENT_WITHDRAWN"]
    SUB -->|"教师拒绝<br/>POST /teacher/offers rejectIds"| REJ["status=REJECTED"]
    SUB -->|"教师发送面试邀请<br/>POST /teacher/applications/{id}/interview<br/>或 POST /teacher/schedule"| INV["status=PENDING<br/>phase=INTERVIEW_INVITED<br/>interviewSlots 已写入<br/>interviewAccepted=null"]

    INV -->|"学生选择面试时间<br/>POST /student/applications/{id}/interview-response accepted=true"| CON["status=PENDING<br/>phase=INTERVIEW_CONFIRMED<br/>selectedInterviewSlot 已写入<br/>interviewAccepted=true"]
    INV -->|"学生拒绝面试<br/>POST /student/applications/{id}/interview-response accepted=false"| DEC["status=PENDING<br/>phase=INTERVIEW_DECLINED<br/>interviewAccepted=false"]
    INV -->|"学生撤回"| WD_STU
    INV -->|"教师拒绝<br/>但必须等待学生先回应面试"| REJ

    DEC -->|"教师拒绝"| REJ
    DEC -->|"学生撤回"| WD_STU

    CON -->|"教师发普通 offer<br/>POST /teacher/offers offerIds<br/>要求 interviewAccepted=true"| PO["status=PROVISIONAL_ACCEPTED<br/>phase=OFFER_SENT<br/>offerExpireAt=now+48h"]
    CON -->|"教师拒绝"| REJ
    CON -->|"学生撤回"| WD_STU

    PO -->|"学生接受 offer<br/>POST /student/applications/{id}/offer-response accepted=true"| AC["status=ACCEPTED<br/>创建/更新 ProjectMember(ACTIVE)<br/>同步 project.currentMembers"]
    PO -->|"学生拒绝 offer"| REJ
    PO -->|"48h 超时自动清理"| REJ

    AC -->|"系统副作用"| SIDE["同一学生其他未终态申请<br/>统一变为 REJECTED<br/>学生进入 Workspace"]
```

普通志愿的关键边界：

- 学生最多占用 5 个普通志愿 slot，`PENDING` 和 `PROVISIONAL_ACCEPTED` 会占用 slot。
- 学生只能主动撤回 `PENDING` 申请，已经发出 offer 的 `PROVISIONAL_ACCEPTED` 不能走普通撤回按钮。
- 普通 offer 不是最终录取，必须等学生确认后才变成 `ACCEPTED` 并生成项目成员。

## 3. 普通志愿三端协作

```mermaid
flowchart LR
    subgraph Student["学生端"]
        S1["浏览项目大厅"]
        S2["提交普通志愿"]
        S3["查看 Tracker / Offer"]
        S4["回应面试"]
        S5["接受或拒绝 offer"]
        S6["录取后进入 Workspace"]
    end

    subgraph Teacher["教师端"]
        T1["发布项目"]
        T2["查看申请中心"]
        T3["发送面试邀请"]
        T4["发 offer 或 reject"]
        T5["在 Workspace 管理成员"]
    end

    subgraph Backend["后端状态机"]
        B1["Application=PENDING<br/>phase=SUBMITTED"]
        B2["PENDING + interviewSlots<br/>phase=INTERVIEW_INVITED"]
        B3["PENDING + interviewAccepted=true<br/>phase=INTERVIEW_CONFIRMED"]
        B4["PROVISIONAL_ACCEPTED<br/>phase=OFFER_SENT"]
        B5["ACCEPTED + ProjectMember ACTIVE"]
        B6["REJECTED / WITHDRAWN 终态"]
    end

    T1 --> S1
    S1 --> S2 --> B1
    B1 --> T2
    T2 --> T3 --> B2
    B2 --> S3 --> S4 --> B3
    B3 --> T4
    T4 -->|"offer"| B4 --> S5
    T4 -->|"reject"| B6
    S5 -->|"accept"| B5 --> S6 --> T5
    S5 -->|"reject"| B6
    S2 -->|"withdraw pending"| B6
```

## 4. 征集志愿状态机

当前代码里的征集志愿是“管理员先打开全局征集，教师再为未满项目打开项目级征集入口，学生只能提交 1 个征集志愿”。

```mermaid
flowchart TD
    NORM["普通志愿阶段"] --> ADM["管理员打开全局征集<br/>POST /api/admin/second-round/initialize"]

    ADM --> SYS["system_policy_settings.secondRoundEnabled=true<br/>secondRoundInitializedAt=now"]
    ADM --> CLOSE["系统关闭未最终录取的普通申请<br/>普通 PENDING / PROVISIONAL_ACCEPTED<br/>且非 specialApproval<br/>=> WITHDRAWN<br/>note=WITHDRAWN_BY_SECOND_ROUND_OPEN"]
    ADM --> EXPIRE_EXIT["未审批的退出申请失效<br/>ProjectMember PENDING_TERMINATION<br/>=> ACTIVE"]

    SYS --> TEACHER_OPEN{"教师项目是否未满？"}
    TEACHER_OPEN -->|"未满，且管理员已开启全局征集"| PROJ_OPEN["教师打开项目级征集<br/>POST /api/flow/teacher/projects/{projectCode}/second-round-request<br/>project.secondRoundRequested=true"]
    TEACHER_OPEN -->|"已满"| NO_PROJ["不能打开征集"]

    PROJ_OPEN --> HALL["学生项目大厅切换征集模式<br/>只显示 AVAILABLE<br/>且 secondRoundRequested=true<br/>且 currentMembers < capacity 的项目"]

    HALL --> ELIG{"学生是否有资格？"}
    ELIG -->|"无 ProjectMember<br/>且没有提交过征集志愿"| SR_APPLY["学生提交征集志愿<br/>POST /api/flow/student/applications"]
    ELIG -->|"已 accepted / 已是成员 / 已用过征集机会"| BLOCK["不能提交征集志愿"]

    SR_APPLY --> SR_PENDING["status=PENDING<br/>phase=SUBMITTED<br/>secondRoundApplication=true"]
    SR_PENDING -->|"教师/委托审核人直接接受<br/>POST /api/flow/teacher/offers offerIds"| SR_ACCEPT["status=ACCEPTED<br/>直接创建 ProjectMember<br/>不走面试，不走 48h offer"]
    SR_PENDING -->|"教师/委托审核人拒绝<br/>POST /api/flow/teacher/offers rejectIds"| SR_REJECT["status=REJECTED"]
```

征集志愿和普通志愿的区别：

- 征集志愿不新增数据库状态码，而是用 `secondRoundApplication=true` 区分。
- 征集志愿 `PENDING` 展示为 `SUBMITTED`，不会被推导成面试阶段。
- 征集志愿被教师通过后直接 `ACCEPTED`，不会先变成 `PROVISIONAL_ACCEPTED`。
- 学生征集阶段只允许提交 1 个志愿。

## 5. 录取后退出与征集资格

这个流程解决的是：学生已经被普通志愿录取，但想在征集开放前退出原项目，重新进入未录取学生池。

```mermaid
flowchart TD
    AC["学生已录取<br/>Application=ACCEPTED<br/>ProjectMember=ACTIVE"] --> REQ{"征集是否已经全局开放？"}

    REQ -->|"未开放"| EXIT_REQ["学生在 Workspace 发起退出<br/>POST /api/flow/student/members/{memberId}/termination-request"]
    REQ -->|"已开放"| EXIT_BLOCK["禁止发起退出<br/>学生继续留在原项目<br/>不能参加本次征集"]

    EXIT_REQ --> PM_PENDING["ProjectMember.status=PENDING_TERMINATION<br/>Application 仍保持 ACCEPTED"]
    PM_PENDING --> DECIDE{"教师是否在征集开放前审批？"}

    DECIDE -->|"批准<br/>POST /api/flow/teacher/members/{memberId}/termination-decision approved=true"| EXIT_OK["Application=WITHDRAWN<br/>note=WITHDRAWN_AFTER_APPROVED_EXIT<br/>删除 ProjectMember<br/>同步 project.currentMembers--"]
    DECIDE -->|"拒绝"| EXIT_NO["ProjectMember=ACTIVE<br/>Application 保持 ACCEPTED<br/>学生不能参加征集"]
    DECIDE -->|"管理员先打开征集"| EXIT_EXPIRE["退出申请失效<br/>ProjectMember 回到 ACTIVE<br/>Application 保持 ACCEPTED<br/>学生不能参加本次征集"]

    EXIT_OK --> ELIGIBLE["学生重新成为无成员学生<br/>管理员已开征集后可进入征集模式"]
```

这个设计的核心点是：只有“申请退出”和“教师批准退出”都发生在征集开放前，学生才算真正退出原项目；只申请但没获批，不会被管理员打开征集这个动作自动释放。

## 6. 三端总览流程

```mermaid
flowchart TD
    subgraph Normal["普通阶段"]
        A1["教师发布 AVAILABLE 项目"]
        A2["学生提交最多 5 个普通志愿"]
        A3["教师面试 / offer / reject"]
        A4["学生确认 offer"]
        A5["确认后生成 ProjectMember"]
    end

    subgraph PreSecond["征集开放前准备"]
        B1["未满项目等待管理员全局开放"]
        B2["已录取学生如想退出<br/>必须在开放前申请并获教师批准"]
    end

    subgraph AdminSwitch["管理员切换阶段"]
        C1["管理员 initialize second round"]
        C2["系统关闭普通未完成申请"]
        C3["系统使未审批退出申请失效"]
    end

    subgraph SecondRound["征集阶段"]
        D1["教师为未满项目打开项目级征集"]
        D2["学生大厅只显示征集项目"]
        D3["符合条件学生提交 1 个征集志愿"]
        D4["教师直接接受或拒绝"]
        D5["接受后直接进入 ProjectMember"]
    end

    A1 --> A2 --> A3 --> A4 --> A5
    A3 -->|"未录取/滑档"| PreSecond
    A5 -->|"想退出重选"| B2
    PreSecond --> C1 --> C2 --> C3 --> SecondRound
    D4 -->|"accept"| D5
```

## 7. 角色与入口对照

| 角色 | 主要动作 | 入口/API | 影响的状态 |
|---|---|---|---|
| 学生 | 提交普通/征集志愿 | `POST /api/flow/student/applications` | 普通：`PENDING + secondRoundApplication=false`；征集：`PENDING + secondRoundApplication=true` |
| 学生 | 撤回普通待处理申请 | `POST /api/flow/student/applications/{id}/withdraw` | `PENDING -> WITHDRAWN`，`note=STUDENT_WITHDRAWN` |
| 学生 | 回应面试 | `POST /api/flow/student/applications/{id}/interview-response` | `PENDING` 不变，写入 `selectedInterviewSlot / interviewAccepted` |
| 学生 | 接受/拒绝普通 offer | `POST /api/flow/student/applications/{id}/offer-response` | 接受：`PROVISIONAL_ACCEPTED -> ACCEPTED`；拒绝：`PROVISIONAL_ACCEPTED -> REJECTED` |
| 学生 | 录取后申请退出 | `POST /api/flow/student/members/{memberId}/termination-request` | `ProjectMember ACTIVE -> PENDING_TERMINATION`，Application 暂不变 |
| 教师 | 发面试邀请 | `POST /api/flow/teacher/applications/{id}/interview` 或 `/teacher/schedule` | `PENDING` 不变，写入面试字段 |
| 教师 | 普通 offer / reject | `POST /api/flow/teacher/offers` | 普通 offer：`PENDING -> PROVISIONAL_ACCEPTED`；reject：`PENDING -> REJECTED` |
| 教师 | 征集直接录取 / reject | `POST /api/flow/teacher/offers` | 征集录取：`PENDING -> ACCEPTED`；reject：`PENDING -> REJECTED` |
| 教师 | 打开项目级征集 | `POST /api/flow/teacher/projects/{projectCode}/second-round-request` | `project.secondRoundRequested=true` |
| 教师 | 审批退出 | `POST /api/flow/teacher/members/{memberId}/termination-decision` | 批准：`Application -> WITHDRAWN` 并删除成员；拒绝：成员回到 `ACTIVE` |
| 管理员 | 打开全局征集 | `POST /api/admin/second-round/initialize` | `secondRoundEnabled=true`；关闭普通未完成申请；过期未审批退出请求 |

## 8. 代码依据

- `backend/src/main/java/com/cpt202/backend/enums/ApplicationStatus.java`
- `backend/src/main/java/com/cpt202/backend/enums/ApplicationPhase.java`
- `backend/src/main/java/com/cpt202/backend/shared/service/ApplicationPhaseResolver.java`
- `backend/src/main/java/com/cpt202/backend/module4/service/StudentApplicationService.java`
- `backend/src/main/java/com/cpt202/backend/module5/service/TeacherApplicationDecisionService.java`
- `backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundCollectionService.java`
- `backend/src/main/java/com/cpt202/backend/module8/service/WorkspaceService.java`
- `backend/src/main/java/com/cpt202/backend/module9/service/AdminPolicyService.java`
- `frontend/cpt202-frontend/src/composables/studentFlowShared.js`
