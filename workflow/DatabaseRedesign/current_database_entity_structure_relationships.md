# Current Database Summary: Entity Structure & Relationships

Last verified: 2026-05-05

This document summarizes the current backend database for presentation and teammate handoff. It is based on the active JPA entities under `backend/src/main/java/com/cpt202/backend/entity/`, the repositories under `backend/src/main/java/com/cpt202/backend/repository/`, `backend/src/main/resources/application.yml`, and the current database handoff file `ai_memory/database_structure_current.md`.

If this document ever conflicts with active Java entities, trust the Java code first and then update this document.

## 1. Runtime Model

The backend uses an entity-led H2 file database:

- Database: H2 file database.
- Runtime URL: `jdbc:h2:file:./data/appdb;AUTO_SERVER=TRUE;MODE=MYSQL`.
- JPA schema mode: `spring.jpa.hibernate.ddl-auto=update`.
- Seed behavior: `app.seed.reset-on-startup=true`.
- Local runtime files: `backend/data/appdb.*`, ignored by Git.
- Legacy cleanup: `LegacySchemaPatch` runs startup migrations/backfills/drops for old local H2 files.

The current active entity-backed table set has 22 tables. The database is not a pure normalized SQL schema dump; several fields store JSON through `JpaConverterJson`, and a few audit/policy tables store actor ids as scalar ids instead of JPA relationships.

## 2. Big Picture

The database is organized around five stable anchors:

- `ACCOUNT`: login, role identity, credentials, email/phone contact storage.
- `STUDENT` and `TEACHER`: role-specific profile data.
- `PROJECT`: project identity, capacity, status, teacher owner, and second-round visibility.
- `APPLICATION`: central application identity/status/round/timing row.
- `PROJECT_MEMBER`: accepted team membership after an offer/direct acceptance.

Most feature-specific data is kept in extension tables rather than overloading the anchor tables. The most important example is `APPLICATION`: submission text, interview state, offer timing, and withdrawal reason are now split into separate one-to-one tables.

### Quick Overview ER Diagram

This diagram is the fastest way to understand the main business structure. It omits operational/policy tables so the project, application, Workspace, and showcase relationships are easier to see first.

```mermaid
erDiagram
    STUDENT ||--o{ ACCOUNT : "student account"
    TEACHER ||--o{ ACCOUNT : "teacher account"

    TEACHER ||--o{ PROJECT : "publishes"
    PROJECT ||--o{ APPLICATION : "receives"
    STUDENT ||--o{ APPLICATION : "submits"
    TEACHER ||--o{ APPLICATION : "reviews"

    APPLICATION ||--o| APPLICATION_SUBMISSION : "submission"
    APPLICATION ||--o| APPLICATION_INTERVIEW : "interview"
    APPLICATION ||--o| APPLICATION_OFFER : "offer"
    APPLICATION ||--o| APPLICATION_WITHDRAWAL : "withdrawal"

    PROJECT ||--o{ PROJECT_APPLICATION_QUESTION : "application questions"
    APPLICATION ||--o{ APPLICATION_QUESTION_ANSWER : "answers"
    PROJECT_APPLICATION_QUESTION ||--o{ APPLICATION_QUESTION_ANSWER : "question definition"

    PROJECT ||--o{ PROJECT_MEMBER : "accepted members"
    STUDENT ||--o{ PROJECT_MEMBER : "joins"
    PROJECT_MEMBER ||--o| EVALUATION : "evaluation"

    PROJECT ||--o| PROJECT_CLOSURE : "workspace outcome"
    PROJECT ||--o| PROJECT_SHOWCASE_PROFILE : "showcase profile"

    ACCOUNT ||--o{ FAVORITE_PROJECT : "favorites"
    PROJECT ||--o{ FAVORITE_PROJECT : "favorited"

    ACCOUNT ||--o{ PROJECT_LIKE : "likes"
    PROJECT ||--o{ PROJECT_LIKE : "liked"

    PROJECT ||--o{ PROJECT_QUESTION : "project Q&A"
    ACCOUNT ||--o{ PROJECT_QUESTION : "asks"
```

## 3. Table Groups

| Group | Tables | Meaning |
| --- | --- | --- |
| Identity/profile | `ACCOUNT`, `STUDENT`, `TEACHER` | Login account plus role profile records. Contact email/phone lives only in `ACCOUNT`. |
| Project and application flow | `PROJECT`, `APPLICATION`, `APPLICATION_SUBMISSION`, `APPLICATION_INTERVIEW`, `APPLICATION_OFFER`, `APPLICATION_WITHDRAWAL`, `PROJECT_APPLICATION_QUESTION`, `APPLICATION_QUESTION_ANSWER`, `PROJECT_QUESTION` | Project publishing, application submission, interview/offer lifecycle, second-round applications, application form answers, and project-detail Q&A. |
| Workspace/accepted project flow | `PROJECT_MEMBER`, `PROJECT_CLOSURE`, `EVALUATION` | Accepted team membership, exit request state, final poster/summary, publication decision, and optional evaluation. |
| Browse/showcase extensions | `FAVORITE_PROJECT`, `PROJECT_SHOWCASE_PROFILE`, `PROJECT_LIKE` | Student favorites in project hall, public completed-project display profile, and showcase likes. |
| Operations/policy | `OPERATION_LOG`, `EMERGENCY_NOTICE`, `ACTION_RATE_LIMIT_RECORD`, `SYSTEM_POLICY_SETTINGS` | Audit events, emergency notices, rate limiting, and singleton admin policy settings. |

Retired tables are intentionally not active: `PROJECT_ARTIFACT`, `PROJECT_OUTCOME`, `PAST_SHOWCASE`, `SHOWCASE_ENTRY`, `QA_POST`, and `SPECIAL_PROJECT_REQUEST`.

## 4. Entity Structure & Relationships

```mermaid
erDiagram
    ACCOUNT {
        long account_id PK
        string username UK
        string password
        string phone
        string email UK
        string identity
        long student_id FK
        long teacher_id FK
        json security_questions
        boolean is_active
        string preferred_language
        long last_acknowledged_notice_id
        datetime created_at
        datetime updated_at
        long version
    }

    STUDENT {
        long student_id PK
        string name
        string department
        string major
        string grade
        string student_no
        string contact_address
        json skills
        string avatar_url
        string profile_summary
        json resume_metadata
        datetime created_at
        datetime updated_at
        long version
    }

    TEACHER {
        long teacher_id PK
        string name
        string department
        string avatar_url
        string profile_summary
        string resume_url
        json privacy_settings
        datetime created_at
        datetime updated_at
        long version
    }

    PROJECT {
        string project_code PK
        string title
        string description
        string keywords
        string topic_area
        string cycle_code
        json required_skills
        int capacity
        int current_members
        int ra_positions
        json tags
        string status
        boolean second_round_requested
        datetime second_round_requested_at
        long teacher_id FK
        datetime created_at
        datetime updated_at
        long version
    }

    APPLICATION {
        long application_id PK
        datetime apply_time
        string status
        string application_round
        string project_code FK
        long student_id FK
        long teacher_id FK
        datetime created_at
        datetime updated_at
        long version
    }

    APPLICATION_SUBMISSION {
        long application_id PK_FK
        string cover_letter
        string selected_resume_url
        string selected_resume_label
        boolean group_leader_request
        string requested_role
        datetime created_at
        datetime updated_at
    }

    APPLICATION_INTERVIEW {
        long application_id PK_FK
        json interview_slots
        string selected_interview_slot
        boolean interview_accepted
        string interview_mode
        string interview_location_or_link
        datetime invited_at
        datetime responded_at
        datetime updated_at
    }

    APPLICATION_OFFER {
        long application_id PK_FK
        datetime offer_expire_at
        datetime offered_at
        datetime responded_at
        datetime updated_at
    }

    APPLICATION_WITHDRAWAL {
        long application_id PK_FK
        datetime withdrawn_at
        string withdrawn_reason
        datetime created_at
        datetime updated_at
    }

    PROJECT_APPLICATION_QUESTION {
        long question_id PK
        string project_code FK
        string question_text
        int sort_order
        boolean required
        datetime created_at
        datetime updated_at
    }

    APPLICATION_QUESTION_ANSWER {
        long answer_id PK
        long application_id FK
        long question_id FK
        string answer_text
        datetime created_at
        datetime updated_at
    }

    PROJECT_QUESTION {
        long question_id PK
        string project_code
        long student_account_id
        string student_name
        string question
        string answer
        string teacher_name
        boolean hidden
        datetime created_at
        datetime answered_at
    }

    PROJECT_MEMBER {
        long member_id PK
        datetime join_time
        string role
        string status
        string termination_reason
        string teacher_feedback
        int performance_score
        string project_code FK
        long student_id FK
        datetime created_at
        long version
    }

    PROJECT_CLOSURE {
        string project_code PK_FK
        string poster_url
        string poster_original_filename
        long poster_updated_by_account_id FK
        datetime poster_updated_at
        string poster_publication_state
        string project_summary
        long summary_updated_by_account_id FK
        datetime summary_updated_at
        string closure_status
        datetime evaluation_opened_at
        datetime finalized_at
        long finalized_by_account_id FK
        datetime updated_at
    }

    EVALUATION {
        long evaluation_id PK
        long member_id FK_UK
        int student_rating
        string student_review
        string teacher_advice
        json student_survey
        json teacher_survey
        boolean is_student_evaluated
        boolean is_teacher_evaluated
    }

    FAVORITE_PROJECT {
        long favorite_id PK
        long account_id FK
        string project_code FK
        datetime created_at
    }

    PROJECT_SHOWCASE_PROFILE {
        string project_code PK_FK
        string poster_url
        int academic_year
        int likes_count
        boolean is_excellent
        datetime updated_at
    }

    PROJECT_LIKE {
        long like_id PK
        long account_id FK
        string project_code FK
        datetime created_at
    }

    OPERATION_LOG {
        long log_id PK
        long account_id
        string username
        string display_name
        string identity
        string action_type
        string action_target
        string description
        string ip_address
        boolean success
        json metadata
        datetime created_at
    }

    EMERGENCY_NOTICE {
        long notice_id PK
        string title
        string content
        string severity
        long published_by_account_id
        boolean active
        datetime expires_at
        datetime published_at
        datetime updated_at
    }

    ACTION_RATE_LIMIT_RECORD {
        long record_id PK
        long account_id
        string action_type
        string target_key
        string window_key
        int hit_count
        datetime expires_at
        datetime created_at
        datetime updated_at
    }

    SYSTEM_POLICY_SETTINGS {
        long settings_id PK
        boolean blind_recruiting
        boolean second_round_enabled
        string recommendation_policy
        datetime second_round_initialized_at
        int student_population_target
        datetime updated_at
    }

    STUDENT ||--o{ ACCOUNT : "student identity"
    TEACHER ||--o{ ACCOUNT : "teacher identity"
    TEACHER ||--o{ PROJECT : "publishes"

    PROJECT ||--o{ APPLICATION : "receives"
    STUDENT ||--o{ APPLICATION : "submits"
    TEACHER ||--o{ APPLICATION : "supervises"

    APPLICATION ||--o| APPLICATION_SUBMISSION : "submission snapshot"
    APPLICATION ||--o| APPLICATION_INTERVIEW : "normal-round interview"
    APPLICATION ||--o| APPLICATION_OFFER : "normal-round offer"
    APPLICATION ||--o| APPLICATION_WITHDRAWAL : "withdrawal reason"

    PROJECT ||--o{ PROJECT_APPLICATION_QUESTION : "application form"
    APPLICATION ||--o{ APPLICATION_QUESTION_ANSWER : "answers"
    PROJECT_APPLICATION_QUESTION ||--o{ APPLICATION_QUESTION_ANSWER : "question answered"

    PROJECT ||--o{ PROJECT_QUESTION : "project detail Q&A"
    ACCOUNT ||--o{ PROJECT_QUESTION : "asks question"

    PROJECT ||--o{ PROJECT_MEMBER : "accepted team"
    STUDENT ||--o{ PROJECT_MEMBER : "joins"
    PROJECT_MEMBER ||--o| EVALUATION : "optional evaluation"

    PROJECT ||--o| PROJECT_CLOSURE : "workspace outcome"
    ACCOUNT ||--o{ PROJECT_CLOSURE : "updates or finalizes"

    PROJECT ||--o| PROJECT_SHOWCASE_PROFILE : "public display profile"
    ACCOUNT ||--o{ FAVORITE_PROJECT : "favorites"
    PROJECT ||--o{ FAVORITE_PROJECT : "favorited"
    ACCOUNT ||--o{ PROJECT_LIKE : "likes"
    PROJECT ||--o{ PROJECT_LIKE : "liked"

    ACCOUNT ||--o{ OPERATION_LOG : "actor id"
    ACCOUNT ||--o{ EMERGENCY_NOTICE : "publisher id"
    ACCOUNT ||--o{ ACTION_RATE_LIMIT_RECORD : "rate-limited actor"
```

Notes:

- Relationships using scalar ids only, such as `PROJECT_QUESTION.student_account_id`, `OPERATION_LOG.account_id`, `EMERGENCY_NOTICE.published_by_account_id`, and `ACTION_RATE_LIMIT_RECORD.account_id`, are logical relationships rather than JPA `@ManyToOne` fields.
- `APPLICATION_SUBMISSION`, `APPLICATION_INTERVIEW`, `APPLICATION_OFFER`, `APPLICATION_WITHDRAWAL`, `PROJECT_CLOSURE`, and `PROJECT_SHOWCASE_PROFILE` use their parent id as both primary key and foreign key.
- `FAVORITE_PROJECT`, `PROJECT_LIKE`, and `PROJECT_MEMBER` have uniqueness constraints to prevent duplicate account/project or student/project rows for their own lifecycle.

## 5. Identity And Profile Domain

| Table | Main purpose | Important fields | Relationships |
| --- | --- | --- | --- |
| `ACCOUNT` | Login account and role identity. | `username`, `password`, `email`, `phone`, `identity`, `security_questions`, `is_active`, `preferred_language`. | Optionally links to one `STUDENT` or one `TEACHER`; admin accounts link to neither. |
| `STUDENT` | Student profile. | `name`, `department`, `major`, `grade`, `student_no`, `skills`, `avatar_url`, `profile_summary`, `resume_metadata`. | Referenced by `ACCOUNT`, `APPLICATION`, and `PROJECT_MEMBER`. |
| `TEACHER` | Teacher profile. | `name`, `department`, `avatar_url`, `profile_summary`, `resume_url`, `privacy_settings`. | Referenced by `ACCOUNT`, `PROJECT`, and `APPLICATION`. |

Contact storage rule: `ACCOUNT.email` and `ACCOUNT.phone` are the only active contact fields. `STUDENT` and `TEACHER` do not duplicate contact columns.

Resume storage rule: `STUDENT.resume_metadata` is the only active student resume source. Applications store a selected resume snapshot in `APPLICATION_SUBMISSION`, but the source list belongs to `STUDENT`.

## 6. Project And Application Domain

```mermaid
erDiagram
    TEACHER ||--o{ PROJECT : "owns"
    PROJECT ||--o{ APPLICATION : "has"
    STUDENT ||--o{ APPLICATION : "submits"
    TEACHER ||--o{ APPLICATION : "reviews"
    APPLICATION ||--o| APPLICATION_SUBMISSION : "snapshot"
    APPLICATION ||--o| APPLICATION_INTERVIEW : "interview"
    APPLICATION ||--o| APPLICATION_OFFER : "offer"
    APPLICATION ||--o| APPLICATION_WITHDRAWAL : "withdrawal"
    PROJECT ||--o{ PROJECT_APPLICATION_QUESTION : "form questions"
    APPLICATION ||--o{ APPLICATION_QUESTION_ANSWER : "answers"
    PROJECT_APPLICATION_QUESTION ||--o{ APPLICATION_QUESTION_ANSWER : "definition"
```

`PROJECT` is the project body table. It stores the project code, title, description, topic/search metadata, capacity/current members, RA positions, tags/skills, status, second-round open flag, and teacher owner.

`APPLICATION` is intentionally small. It stores identity and state only:

- `application_id`
- `apply_time`
- `status`
- `application_round`
- `project_code`
- `student_id`
- `teacher_id`
- audit/version columns

Application lifecycle details are split out:

| Extension table | Cardinality | Meaning |
| --- | --- | --- |
| `APPLICATION_SUBMISSION` | Zero/one per `APPLICATION`. | Submit-time cover letter, selected resume URL/label, group-leader request, requested role. |
| `APPLICATION_INTERVIEW` | Zero/one per `APPLICATION`. | Normal-round interview invitation slots, selected slot, accept/decline flag, meeting mode/location/link, invited/responded timestamps. |
| `APPLICATION_OFFER` | Zero/one per `APPLICATION`. | Normal-round provisional offer expiry, offered timestamp, responded timestamp. |
| `APPLICATION_WITHDRAWAL` | Zero/one per withdrawn `APPLICATION`. | Withdrawal timestamp and explicit withdrawal reason. |

Application form questions are also separated:

- `PROJECT_APPLICATION_QUESTION`: teacher-defined project application form questions.
- `APPLICATION_QUESTION_ANSWER`: submitted answer rows, unique by `(application_id, question_id)`.

This split is the current main database simplification: the application identity/status row remains stable, while each workflow stage owns its own fields.

## 7. Project Detail Q&A

`PROJECT_QUESTION` stores project-detail Q&A, not a generic support forum.

Important fields:

- `project_code`: the project page where the question was asked.
- `student_account_id` and `student_name`: asker snapshot.
- `question` and `answer`: content.
- `teacher_name`: answerer display name.
- `hidden`: admin hide flag.
- `created_at` and `answered_at`: timestamps.

Admin hide keeps the row in the database but removes it from normal student/teacher project-detail Q&A reads.

## 8. Workspace And Accepted Membership Domain

```mermaid
erDiagram
    PROJECT ||--o{ PROJECT_MEMBER : "accepted members"
    STUDENT ||--o{ PROJECT_MEMBER : "member profile"
    PROJECT_MEMBER ||--o| EVALUATION : "optional evaluation"
    PROJECT ||--o| PROJECT_CLOSURE : "single closure row"
    ACCOUNT ||--o{ PROJECT_CLOSURE : "poster/summary/finalize actor"
```

`PROJECT_MEMBER` is created after normal offer acceptance or second-round direct acceptance. It stores:

- `join_time`
- `role`: `MEMBER` or `GROUP_LEADER`
- `status`: `ACTIVE` or `PENDING_TERMINATION`
- `termination_reason` and `teacher_feedback`
- `performance_score`
- links to `PROJECT` and `STUDENT`

`PROJECT_CLOSURE` is the current Workspace outcome table. It stores one shared poster and one shared 300-character summary per project:

- Poster: `poster_url`, `poster_original_filename`, `poster_updated_by_account_id`, `poster_updated_at`.
- Summary: `project_summary`, `summary_updated_by_account_id`, `summary_updated_at`.
- Publication decision: `poster_publication_state` with `UNDECIDED`, `PUBLISHED`, or `PRIVATE`.
- Closure state: `closure_status`, `evaluation_opened_at`, `finalized_at`, `finalized_by_account_id`.

Teacher `Publish` or `Keep Private` is the completion point. Evaluation is optional and no longer drives project completion.

`EVALUATION` is one optional row per `PROJECT_MEMBER`, storing student and teacher evaluation fields plus JSON survey payloads.

## 9. Browse, Favorites, Showcase, And Likes

```mermaid
erDiagram
    ACCOUNT ||--o{ FAVORITE_PROJECT : "student bookmark"
    PROJECT ||--o{ FAVORITE_PROJECT : "bookmarked project"
    PROJECT ||--o| PROJECT_SHOWCASE_PROFILE : "completed display profile"
    ACCOUNT ||--o{ PROJECT_LIKE : "showcase like"
    PROJECT ||--o{ PROJECT_LIKE : "liked showcase project"
```

`FAVORITE_PROJECT` is for Module 3 project-hall bookmarks. It has a unique `(account_id, project_code)` constraint.

`PROJECT_SHOWCASE_PROFILE` is the Module 7 display extension for completed/past showcase projects. It stores poster fallback, academic year, display likes total, and excellent flag.

`PROJECT_LIKE` stores real account-to-project like state for showcase likes. It also has a unique `(account_id, project_code)` constraint.

Do not merge `FAVORITE_PROJECT` and `PROJECT_LIKE`: they represent different user actions in different product surfaces.

## 10. Admin, Policy, And Operational Tables

| Table | Purpose | Notes |
| --- | --- | --- |
| `SYSTEM_POLICY_SETTINGS` | Singleton admin policy settings. | Stores blind recruiting, second-round global enabled flag, recommendation policy, initialized timestamp, and student population target. |
| `OPERATION_LOG` | Audit and notification source events. | Stores actor snapshot, action type, target, description, success, metadata JSON, timestamp. Notification drawers derive read models from this table. |
| `EMERGENCY_NOTICE` | Admin-published emergency notices. | Stores title, content, severity, publisher account id, active flag, expiry, published/updated timestamps. |
| `ACTION_RATE_LIMIT_RECORD` | Shared rate-limit tracking. | Unique by `(account_id, action_type, target_key, window_key)`. |

## 11. Current Status Enums

Important enum values to preserve:

- `ApplicationRound`: `NORMAL`, `SECOND_ROUND`
- `ApplicationStatus`: `PENDING`, `PROVISIONAL_ACCEPTED`, `ACCEPTED`, `REJECTED`, `WITHDRAWN`
- `ApplicationWithdrawalReason`: `STUDENT_WITHDRAWN`, `WITHDRAWN_BY_SECOND_ROUND_OPEN`, `WITHDRAWN_AFTER_APPROVED_EXIT`
- `ProjectMemberStatus`: `ACTIVE`, `PENDING_TERMINATION`
- `ProjectMemberRole`: `MEMBER`, `GROUP_LEADER`
- `ProjectClosureStatus`: `OPEN`, `EVALUATION_OPEN`, `COMPLETED`
- `PosterPublicationState`: `UNDECIDED`, `PUBLISHED`, `PRIVATE`
- `ProjectStatus`: `DRAFT`, `AVAILABLE`, `CLOSED`, `REQUESTED`, `AGREED`, `ARCHIVED`, `COMPLETED`

The database still uses coarse `ApplicationStatus` values. More detailed frontend display states, such as different kinds of `WITHDRAWN`, are derived from extension rows like `APPLICATION_WITHDRAWAL`.

## 12. Current Cleanup/Retirement Summary

The following storage is retired and should not be reintroduced without explicit product approval:

- Waitlist storage: `APPLICATION.waiting_rank`.
- Boolean second-round marker: `APPLICATION.second_round_application`; now `APPLICATION.application_round`.
- Application submission fields on `APPLICATION`: cover letter, selected resume, group-leader request, requested role.
- Application interview fields on `APPLICATION`: interview slots, selected slot, accepted flag, mode, location/link.
- Application offer expiry on `APPLICATION`; now `APPLICATION_OFFER`.
- Application withdrawal timestamp/note on `APPLICATION`; now `APPLICATION_WITHDRAWAL`.
- Special request flow: `SPECIAL_PROJECT_REQUEST`, `APPLICATION.special_approval`, `APPLICATION.special_request_id`.
- Support/forum Q&A: `QA_POST`; current project-detail Q&A is `PROJECT_QUESTION`.
- Workspace final-work/generic artifacts: `PROJECT_ARTIFACT` and old final-work columns.
- Showcase fields on `PROJECT`; current display extension is `PROJECT_SHOWCASE_PROFILE`.
- Teacher duplicate contact columns; contact is in `ACCOUNT`.
- Student old resume link list; resume source is `STUDENT.resume_metadata`.

## 13. How To Explain The Schema In One Minute

This database now uses small stable identity tables plus feature-owned extension tables.

`ACCOUNT`, `STUDENT`, `TEACHER`, `PROJECT`, and `APPLICATION` are the core anchors. `APPLICATION` no longer stores every stage of the workflow; it keeps the application identity, status, round, time, and links, while submission, interview, offer, and withdrawal data each live in their own one-to-one table. Once an application is accepted, `PROJECT_MEMBER` represents the actual team membership. Workspace completion uses `PROJECT_CLOSURE` for one final poster and one short summary, and public past-project display uses `PROJECT_SHOWCASE_PROFILE` plus `PROJECT_LIKE`. Admin settings and operational events are kept separately in policy/log tables.
