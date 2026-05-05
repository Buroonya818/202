# Current Database Structure

Last verified: 2026-05-05

This file captures the current backend database shape after the Pass 9 final audit of the application/profile clarity work. It is an agent handoff map, not a generated schema dump. If this conflicts with active Java entities or the H2 database, trust code and re-check the database.

## Sources Of Truth

- Entity definitions: `backend/src/main/java/com/cpt202/backend/entity/`
- Enums: `backend/src/main/java/com/cpt202/backend/enums/`
- Flow logic: module-owned controllers/services under `backend/src/main/java/com/cpt202/backend/module*/`, plus TRUE_SHARED support services under `backend/src/main/java/com/cpt202/backend/shared/service/`
- Runtime database path: `backend/data/appdb.mv.db` when the backend is run locally. This file is generated runtime data and is ignored by Git.
- Config: `backend/src/main/resources/application.yml`

Root `database.md` and `database_schema.md` are historical references. They are not authoritative for the current table set, constraints, or status semantics.

## Final Application/Profile Clarity Audit

The 2026-05-05 Pass 9 source audit re-read the active entity/repository set and searched active backend/frontend source for retired profile/application fields.

- `Application` now contains only application identity, round, status, timing, project/student/teacher links, and audit/version fields. Submission, interview, offer, and withdrawal lifecycle data live in the extension entities below.
- `Student` has `resumeMetadata` only; old `resumeLinks` storage is absent from the entity. `Teacher` has no duplicate email/phone fields; contact data lives in `Account`.
- `waitingRank` / `waiting_rank` and `resumeLinks` / `resume_links` remain only in `LegacySchemaPatch` old-column drops/backfills and negative regression tests.
- `secondRoundApplication` remains only as a derived JSON compatibility field in DTO/frontend paths. There is no active persisted boolean, and old `second_round_application` appears only in `LegacySchemaPatch` migration logic.
- `selectedResumeUrl`, `selectedResumeLabel`, interview fields, `offerExpireAt`, and `withdrawnAt` are absent from `Application`; they live in `ApplicationSubmission`, `ApplicationInterview`, `ApplicationOffer`, or `ApplicationWithdrawal` respectively, plus DTO/frontend compatibility names.
- `Application.note` is retired. The remaining `note` matches in active source are either old-column migration logic in `LegacySchemaPatch` or unrelated UI wording/classes.

## Runtime Database Settings

- H2 file database URL: `jdbc:h2:file:./data/appdb;AUTO_SERVER=TRUE;MODE=MYSQL`
- JPA mode: `spring.jpa.hibernate.ddl-auto=update`
- Seed reset: `app.seed.reset-on-startup=true`
- Legacy patches run at startup in `LegacySchemaPatch`.
- `backend/data/.gitkeep` preserves the data directory in Git; `backend/data/appdb.*` files are local generated state.

Current cleanup behavior:

- `LegacySchemaPatch` backfills `PROJECT_SHOWCASE_PROFILE` from old local H2 `PROJECT.poster_url`, `PROJECT.academic_year`, `PROJECT.likes_count`, and `PROJECT.is_excellent` columns when they still exist, then drops those old `PROJECT` showcase columns.
- `LegacySchemaPatch` drops old Workspace final-work storage if it is still present in a local H2 file: `PROJECT_ARTIFACT`, `PROJECT_CLOSURE.final_work_artifact_id`, `PROJECT_CLOSURE.final_poster_artifact_id`, `PROJECT_CLOSURE.teacher_survey`, and `PROJECT.final_outcome_pdf`.
- `LegacySchemaPatch` backfills `PROJECT_CLOSURE.poster_publication_state` from old local H2 `PROJECT_CLOSURE.poster_publish_decision` and `PROJECT_CLOSURE.poster_published` columns when they still exist, then drops those old double-boolean publication columns.
- `LegacySchemaPatch` drops the retired Support / Special Request storage if it is still present in a local H2 file: `QA_POST`, `SPECIAL_PROJECT_REQUEST`, `APPLICATION.special_approval`, and `APPLICATION.special_request_id`.
- `LegacySchemaPatch` drops retired local H2 application columns if they are still present: `APPLICATION.selected_resume_ref` and `APPLICATION.motivation`.
- `LegacySchemaPatch` drops retired waitlist storage if it is still present in a local H2 file: `APPLICATION.waiting_rank`.
- `LegacySchemaPatch` backfills `APPLICATION.application_round` from old local H2 `APPLICATION.second_round_application`, defaults null/false values to `NORMAL`, maps true values to `SECOND_ROUND`, then drops the old boolean column.
- `LegacySchemaPatch` backfills `APPLICATION_SUBMISSION` from old local H2 `APPLICATION.cover_letter`, `APPLICATION.selected_resume_url`, `APPLICATION.selected_resume_label`, `APPLICATION.is_group_leader_request`, and `APPLICATION.assigned_role`, then drops those old `APPLICATION` submission columns.
- `LegacySchemaPatch` backfills `APPLICATION_INTERVIEW` from old local H2 `APPLICATION.interview_slots`, `APPLICATION.selected_interview_slot`, `APPLICATION.interview_accepted`, `APPLICATION.interview_mode`, and `APPLICATION.interview_location_or_link`, then drops those old `APPLICATION` interview columns.
- `LegacySchemaPatch` backfills `APPLICATION_OFFER` from old local H2 `APPLICATION.offer_expire_at`, then drops the old `APPLICATION` offer timing column.
- `LegacySchemaPatch` backfills `APPLICATION_WITHDRAWAL` from old local H2 `APPLICATION.withdrawn_at` and `APPLICATION.note`, maps old hidden note codes to explicit `ApplicationWithdrawalReason`, then drops the old `APPLICATION` withdrawal columns.
- `LegacySchemaPatch` drops retired teacher contact duplicates if they are still present in a local H2 file: `TEACHER.email` and `TEACHER.phone`.
- `LegacySchemaPatch` drops retired student resume-link storage if it is still present in a local H2 file: `STUDENT.resume_links`.
- `LegacySchemaPatch` drops the retired delegated-reviewer project column if it is still present in a local H2 file: `PROJECT.delegated_reviewer_account_id`.
- `DataLoader.RESET_TABLES` includes `APPLICATION_QUESTION_ANSWER`, `PROJECT_APPLICATION_QUESTION`, `APPLICATION_OFFER`, `APPLICATION_WITHDRAWAL`, `APPLICATION_INTERVIEW`, `APPLICATION_SUBMISSION`, `PROJECT_CLOSURE`, and `PROJECT_SHOWCASE_PROFILE`, so seed reset does not leave orphan question/answer/offer/withdrawal/interview/submission/closure/profile rows behind.

## Current Tables

The active entity-backed table set is now 22 tables:

- Identity/profile: `ACCOUNT`, `STUDENT`, `TEACHER`
- Project/application flow: `PROJECT`, `APPLICATION`, `APPLICATION_SUBMISSION`, `APPLICATION_INTERVIEW`, `APPLICATION_OFFER`, `APPLICATION_WITHDRAWAL`, `PROJECT_APPLICATION_QUESTION`, `APPLICATION_QUESTION_ANSWER`, `PROJECT_QUESTION`
- Workspace/accepted project flow: `PROJECT_MEMBER`, `PROJECT_CLOSURE`, `EVALUATION`
- Browse/showcase extensions: `FAVORITE_PROJECT`, `PROJECT_SHOWCASE_PROFILE`, `PROJECT_LIKE`
- Operations/policy: `OPERATION_LOG`, `EMERGENCY_NOTICE`, `ACTION_RATE_LIMIT_RECORD`, `SYSTEM_POLICY_SETTINGS`

There is no active `PROJECT_ARTIFACT`, `PROJECT_OUTCOME`, `PAST_SHOWCASE`, `SHOWCASE_ENTRY`, `QA_POST`, or `SPECIAL_PROJECT_REQUEST` table.

## Core Relationships

- `ACCOUNT` optionally points to either `STUDENT` or `TEACHER`; admins have neither.
- `PROJECT.teacher_id` points to `TEACHER`.
- `APPLICATION` points to `PROJECT`, `STUDENT`, and `TEACHER`.
- `APPLICATION_SUBMISSION.application_id` is both primary key and foreign key to `APPLICATION.application_id`, so it is one submission snapshot row per application.
- `APPLICATION_INTERVIEW.application_id` is both primary key and foreign key to `APPLICATION.application_id`, so it is one interview-stage row per normal application that has been invited to interview.
- `APPLICATION_OFFER.application_id` is both primary key and foreign key to `APPLICATION.application_id`, so it is one offer-timing row per normal application that has received a provisional offer.
- `APPLICATION_WITHDRAWAL.application_id` is both primary key and foreign key to `APPLICATION.application_id`, so it is one withdrawal reason/timestamp row per application whose `APPLICATION.status` is `WITHDRAWN`.
- `PROJECT_APPLICATION_QUESTION` points to `PROJECT`; these rows configure the teacher-defined application form for that project.
- `APPLICATION_QUESTION_ANSWER` points to `APPLICATION` and `PROJECT_APPLICATION_QUESTION`, with a unique constraint on `(application_id, question_id)`.
- `PROJECT_MEMBER` points to `PROJECT` and `STUDENT`, with a unique constraint on `(student_id, project_code)`.
- `PROJECT_CLOSURE.project_code` is both primary key and foreign key to `PROJECT.project_code`, so it is one closure row per project.
- `PROJECT_SHOWCASE_PROFILE.project_code` is both primary key and foreign key to `PROJECT.project_code`, so it is one Module 7 public-display profile row per project when needed.
- `EVALUATION` points one-to-one to `PROJECT_MEMBER` through unique `member_id`.
- `FAVORITE_PROJECT` and `PROJECT_LIKE` both use unique `(account_id, project_code)` constraints.

The old unique constraint on `APPLICATION(student_id, project_code)` is intentionally dropped by `LegacySchemaPatch`, because the flow needs separate historical/current applications such as withdrawn records and second-round records.

## Profile Contact Contract

`ACCOUNT.email` and `ACCOUNT.phone` are the only active contact storage for all identities.

- `STUDENT` stores student profile data only and has no duplicate email/phone fields.
- `TEACHER` stores teacher profile data only and has no duplicate email/phone fields.
- Teacher profile, teacher dashboard, student project cards, project detail, and Workspace contact reads resolve teacher email/phone through the owning `ACCOUNT` row.

Retired local H2 columns:

- `TEACHER.email`
- `TEACHER.phone`

## Student Resume Source Contract

`STUDENT.resume_metadata` is the only active resume source for student-owned resume files.

Each metadata item is a JSON object with:

- `resumeId`: stable id used by delete/default APIs.
- `name`: display filename.
- `url`: stored resume URL; application submit validation accepts only URLs present in normalized `resume_metadata`.
- `uploadedAt`
- `size`
- `isDefault`

Profile reads, student dashboard reads, BrowseProjects/Favorites quick-apply options, and normal/second-round application submission validation all use `resume_metadata` only. There is no compatibility fallback to old link lists.

Retired local H2 columns:

- `STUDENT.resume_links`

## Application Submission Snapshot Contract

`APPLICATION` remains the central application identity and status table. It now stores:

- `application_round`: enum/string `NORMAL` or `SECOND_ROUND`; this is the only active persisted round marker.
- `status`
- `apply_time`
- project/student/teacher foreign keys and audit/version columns

`APPLICATION_SUBMISSION` stores the immutable-at-submit application snapshot owned by the application submission flow:

- `application_id`
- `cover_letter`: application reason/motivation text.
- `selected_resume_url`: application-time snapshot of the selected resume file URL used for preview/download. Submit flows require this URL to exist in `STUDENT.resume_metadata` at submission time.
- `selected_resume_label`: human-readable resume filename/name shown in student application cards and teacher candidate review. Submit flows prefer the request label and fall back to a URL-derived filename.
- `group_leader_request`
- `requested_role`: `MEMBER` or `GROUP_LEADER`; accepted-membership creation reads this value, not an `APPLICATION` field.
- `created_at`
- `updated_at`

The frontend/backend request transport still uses a field named `motivation`, but it is persisted as `APPLICATION_SUBMISSION.cover_letter`.

DTO response JSON may still expose `secondRoundApplication` as a temporary compatibility field, but it is derived from `application_round`; there is no active database boolean.

Student/teacher/BrowseProjects DTOs may still expose `selectedResumeUrl`, `selectedResumeLabel`, `coverLetter`, `groupLeaderRequest`, and `assignedRole` for compatibility, but these values are read from `APPLICATION_SUBMISSION`.

## Application Interview Contract

`APPLICATION_INTERVIEW` stores normal-round interview-stage state owned by the teacher scheduling and student interview-response flows:

- `application_id`
- `interview_slots`: teacher-provided candidate slots in normalized text form.
- `selected_interview_slot`: the student-selected slot after accepting.
- `interview_accepted`: `true`, `false`, or `null` while waiting for student response.
- `interview_mode`: currently `online` or `offline` for batch scheduling.
- `interview_location_or_link`: meeting link or room/location depending on mode.
- `invited_at`
- `responded_at`
- `updated_at`

Teacher invite/schedule creates or updates this row and resets the selected slot, accepted flag, and response timestamp. Student interview response updates the same row. `ApplicationPhaseResolver` now resolves pending phases from `APPLICATION` plus the optional `APPLICATION_INTERVIEW` row; second-round pending applications still display as submitted and do not create interview rows through skipped scheduling paths.

## Application Offer Contract

`APPLICATION_OFFER` stores normal-round offer timing owned by teacher offer issuance and student offer-response flows:

- `application_id`
- `offer_expire_at`: the provisional offer expiry timestamp, currently set to 48 hours after teacher issuance.
- `offered_at`: timestamp when the teacher issued or reissued the provisional offer.
- `responded_at`: timestamp when the student accepted or rejected the offer; null while waiting.
- `updated_at`

Teacher offer issuance creates or updates this row for normal applications and sets `APPLICATION.status=PROVISIONAL_ACCEPTED`. Student offer accept/reject records `responded_at` and updates `APPLICATION.status`. Expiry checks in student/dashboard/BrowseProjects/teacher offer reads use `APPLICATION_OFFER.offer_expire_at`; overdue provisional offers become `REJECTED`. Second-round direct acceptance does not create an `APPLICATION_OFFER` row because it bypasses the provisional offer stage. Student/teacher/BrowseProjects DTOs may still expose `offerExpireAt` for compatibility, but it is read from `APPLICATION_OFFER`.

## Application Withdrawal Contract

`APPLICATION_WITHDRAWAL` stores withdrawal timing and explicit reason codes owned by the application lifecycle flows:

- `application_id`
- `withdrawn_at`: timestamp when the application became withdrawn.
- `withdrawn_reason`: enum/string `STUDENT_WITHDRAWN`, `WITHDRAWN_BY_SECOND_ROUND_OPEN`, or `WITHDRAWN_AFTER_APPROVED_EXIT`.
- `created_at`
- `updated_at`

Student single/bulk withdrawal and admin student-account cleanup write `STUDENT_WITHDRAWN`. Admin second-round initialization delegates ordinary unfinished application closure to Module 7 and writes `WITHDRAWN_BY_SECOND_ROUND_OPEN`. Workspace approved exit writes `WITHDRAWN_AFTER_APPROVED_EXIT`. Student dashboard, student application tracker, BrowseProjects cards, and teacher dashboard derive `withdrawnDisplayType` from this table; the old hidden `APPLICATION.note` code is no longer active storage, and teacher dashboard no longer exposes a `note` field.

Retired local H2 columns:

- `APPLICATION.selected_resume_ref`
- `APPLICATION.motivation`
- `APPLICATION.waiting_rank`
- `APPLICATION.second_round_application`
- `APPLICATION.cover_letter`
- `APPLICATION.selected_resume_url`
- `APPLICATION.selected_resume_label`
- `APPLICATION.is_group_leader_request`
- `APPLICATION.assigned_role`
- `APPLICATION.interview_slots`
- `APPLICATION.selected_interview_slot`
- `APPLICATION.interview_accepted`
- `APPLICATION.interview_mode`
- `APPLICATION.interview_location_or_link`
- `APPLICATION.offer_expire_at`
- `APPLICATION.withdrawn_at`
- `APPLICATION.note`

## Retired Waitlist Contract

The old waiting-list feature is retired. `APPLICATION.waiting_rank` is no longer an active entity field or DTO field. Teacher batch decision requests that include `waitlistApplicationIds` are still rejected with `Waiting list is not supported in the current workflow` so old clients receive a clear failure instead of silently changing application state.

## Application Form Question Contract

Teacher-defined publish-project `additionalQuestions` are active application-form configuration, not project skills.

`PROJECT_APPLICATION_QUESTION` is Module 6 publish-project application-form configuration:

- `question_id`
- `project_code`
- `question_text`
- `sort_order`
- `required`
- `created_at`
- `updated_at`

`APPLICATION_QUESTION_ANSWER` is Module 4 submitted application data tied to each application and question:

- `answer_id`
- `application_id`
- `question_id`
- `answer_text`
- `created_at`
- `updated_at`

Normal and second-round application submissions validate that required project questions have nonblank answers, reject answers for question ids outside the project, and store trimmed answers up to 1000 characters. Teacher dashboard application cards expose these rows as `additionalQuestionAnswers` for candidate review.

## Project Detail Q&A Contract

`PROJECT_QUESTION` is the approved Module 7 project-detail Q&A table. Students ask questions from a concrete project detail page, the project supervisor answers, and normal student/teacher project-detail reads return only non-hidden rows.

Important `PROJECT_QUESTION` fields:

- `question_id`
- `project_code`
- `student_account_id`
- `student_name`
- `question`
- `answer`
- `teacher_name`
- `hidden`: boolean admin-hide flag, default `false`; when `true`, the row remains stored and visible to admin project-Q&A management but disappears from normal project-detail Q&A lists.
- `created_at`
- `answered_at`

The old `QA_POST` Support/forum-style table and `/api/qa/posts` endpoints are retired. Do not reintroduce them as project-detail Q&A; use `PROJECT_QUESTION`.

## Retired Special Request Contract

The old Special Request flow is retired:

- Student `/api/flow/student/special-requests` endpoints are removed.
- Admin `/api/admin/special-requests` endpoints are removed.
- `SPECIAL_PROJECT_REQUEST` is no longer an active entity-backed table.
- `APPLICATION.special_approval` and `APPLICATION.special_request_id` are retired local H2 columns dropped by `LegacySchemaPatch`.

Normal application and second-round submission flows remain on `APPLICATION` without special-approval exceptions.

## Workspace Contract

Module 8 Workspace now owns only:

- Accepted-member exit request and teacher decision.
- Final outcome submission as one shared poster plus one shared 300-character project summary.
- Evaluation/questionnaire after the poster publication/private decision opens the evaluation stage.

Approved exits delete the `PROJECT_MEMBER` row and sync `PROJECT.current_members`; they do not preserve a historical member row or use a `TERMINATED` member status.

Retired Workspace backend contracts:

- Student/teacher generic artifact upload endpoints.
- Teacher final-artifact selection endpoint.
- Teacher closure-survey endpoint.
- Manual teacher finalize/open-evaluation endpoint.
- `ProjectArtifact` entity/repository/enums/DTO.
- `PROJECT_ARTIFACT` table and related final-work columns.

## Workspace Outcome Storage

`PROJECT_CLOSURE` owns the shared final outcome poster and the shared 300-character project summary.

Students and teachers can both overwrite the same poster and same summary while closure status is `OPEN`. When the teacher chooses `Publish` or `Keep Private`, closure status moves directly to `COMPLETED`, `PROJECT.status` is also set to `COMPLETED`, the outcome locks, and optional evaluation entry points remain open. `EVALUATION_OPEN` is retained for old local data and frontend compatibility, but evaluation completion no longer drives project completion.

Important `PROJECT_CLOSURE` fields:

- `poster_url`
- `poster_original_filename`
- `poster_updated_by_account_id`
- `poster_updated_at`
- `poster_publication_state`: enum/string `UNDECIDED`, `PUBLISHED`, or `PRIVATE`
- `project_summary`
- `summary_updated_by_account_id`
- `summary_updated_at`
- `closure_status`
- `evaluation_opened_at`
- `finalized_at`
- `finalized_by_account_id`

Display behavior:

- Direct poster upload writes `PROJECT_CLOSURE.poster_url` and resets `poster_publication_state` to `UNDECIDED`.
- Publishing a poster sets `PROJECT_CLOSURE.poster_publication_state=PUBLISHED` and creates/updates `PROJECT_SHOWCASE_PROFILE.poster_url` for the public Showcase/detail fallback.
- Keeping a poster private sets `PROJECT_CLOSURE.poster_publication_state=PRIVATE`. Normal project-detail and Showcase reads treat an explicit private closure decision as a public-display blocker, even if a profile poster exists from seed/demo data.
- Project detail reads the published closure poster/summary when available, otherwise falls back to `PROJECT_SHOWCASE_PROFILE.poster_url` only when Workspace has not explicitly kept the outcome private.
- Showcase lists completed projects with either a published closure poster or a fallback `PROJECT_SHOWCASE_PROFILE.poster_url`, again excluding projects whose Workspace closure decision is explicitly private.
- Workspace response DTOs still expose the legacy JSON fields `posterPublishDecision` and `posterPublished` for frontend compatibility. They are derived from `poster_publication_state`, not stored as separate database fields.

## Project And Showcase Fields

`PROJECT` remains the project body table:

- Identity/content: `project_code`, `title`, `description`, `keywords`, `topic_area`, `cycle_code`
- Requirements/tags: `required_skills`, `tags`; `required_skills` is project requirements/skills only and must not store teacher-defined application questions.
- Capacity/status: `capacity`, `current_members`, `ra_positions`, `status`
- Second round: `second_round_requested`, `second_round_requested_at`
- Owner/audit: `teacher_id`, `created_at`, `updated_at`, `version`

Retired delegated reviewer behavior:

- `PROJECT.delegated_reviewer_account_id` is no longer an active entity field or database contract.
- Teacher application decisions are owner-only: only the project supervisor can issue offers/rejections through Module 5.
- Module 2 teacher dashboard project cards and Module 9 admin vacancy project cards no longer expose delegated reviewer fields. The old student delegated-review compatibility response remains empty because there is no delegated reviewer source field.

`PROJECT_SHOWCASE_PROFILE` is the Module 7 Past Showcase display extension:

- Primary key: `project_code`
- Display fields: `poster_url`, `academic_year`, `likes_count`, `is_excellent`
- Audit: `updated_at`

`PROJECT_SHOWCASE_PROFILE.likes_count` is the display/sort total. Seed data may provide initial demo totals. `PROJECT_LIKE` stores only real account-to-project liked state. Like/unlike writes insert/delete `PROJECT_LIKE` for the current account and increment/decrement the display total without creating fake `PROJECT_LIKE` rows.

`FAVORITE_PROJECT` remains Module 3 BrowseProjects/Favorites bookmark data. Do not merge it with `PROJECT_LIKE`; they belong to different visible product surfaces and have different users/meaning.

Do not put future completed-project display fields into `PROJECT` by default. If the user later asks for richer completed outcomes such as `technologiesUsed`, GitHub URL, video URL, or formal work files, first discuss whether they belong in Workspace closure source data, a Showcase profile/display extension, or a separate outcome model. The current approved Workspace source model remains one poster plus one summary.

## Status Enums To Preserve

- `ApplicationRound`: `NORMAL`, `SECOND_ROUND`
- `ApplicationStatus`: `PENDING`, `PROVISIONAL_ACCEPTED`, `ACCEPTED`, `REJECTED`, `WITHDRAWN`
- `ApplicationWithdrawalReason`: `STUDENT_WITHDRAWN`, `WITHDRAWN_BY_SECOND_ROUND_OPEN`, `WITHDRAWN_AFTER_APPROVED_EXIT`
- `ProjectMemberStatus`: `ACTIVE`, `PENDING_TERMINATION`
- `ProjectClosureStatus`: `OPEN`, `EVALUATION_OPEN`, `COMPLETED`
- `PosterPublicationState`: `UNDECIDED`, `PUBLISHED`, `PRIVATE`
- `ProjectStatus`: `DRAFT`, `AVAILABLE`, `CLOSED`, `REQUESTED`, `AGREED`, `ARCHIVED`, `COMPLETED`

For second-round application display, keep using `ApplicationStatus.WITHDRAWN` in the database and derive frontend display types in DTOs.

## Development Guardrails

- Do not re-add `ProjectArtifact`, final-work upload, or final-work selection unless the user explicitly reopens formal final work files.
- Do not add `ProjectOutcome`, `PastShowcase`, or `ShowcaseEntry` unless the user explicitly reopens that database direction; the current approved Showcase display extension is `PROJECT_SHOWCASE_PROFILE`.
- If adding any new table, update `DataLoader.RESET_TABLES` and this memory file.
- If modifying Workspace outcome fields or APIs, run:

```powershell
cd backend
.\mvnw.cmd -Dtest=WorkspaceOutcomeIntegrationTest test
```

- If modifying frontend consumers of outcome/project detail/showcase data, also run:

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```
