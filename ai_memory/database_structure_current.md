# Current Database Structure

Last verified: 2026-05-03

This file captures the current backend database shape after the recent Workspace/outcome database changes. It is an agent handoff map, not a generated schema dump. If this conflicts with active Java entities or the H2 database, trust code and re-check the database.

## Sources Of Truth

- Entity definitions: `backend/src/main/java/com/cpt202/backend/entity/`
- Enums: `backend/src/main/java/com/cpt202/backend/enums/`
- Flow logic: module-owned controllers/services under `backend/src/main/java/com/cpt202/backend/module*/`, plus TRUE_SHARED support services under `backend/src/main/java/com/cpt202/backend/service/`
- Runtime database: `backend/data/appdb.mv.db`
- Config: `backend/src/main/resources/application.yml`

Root `database.md` and `database_schema.md` are historical references. They are not authoritative for the current table set, constraints, or status semantics.

## Runtime Database Settings

- H2 file database URL: `jdbc:h2:file:./data/appdb;AUTO_SERVER=TRUE;MODE=MYSQL`
- JPA mode: `spring.jpa.hibernate.ddl-auto=update`
- Seed reset: `app.seed.reset-on-startup=true`
- Legacy patches run at startup in `LegacySchemaPatch`.

Important reset caution: `DataLoader.RESET_TABLES` currently clears many seed/runtime tables, but does not include `PROJECT_CLOSURE` or `PROJECT_ARTIFACT`. The current local H2 snapshot has zero rows in both tables, but future Workspace uploads can create rows there. If seed reset is used after that, check these two tables carefully to avoid stale Workspace/outcome rows.

## Current Tables

The local H2 database currently has 18 public tables:

- Identity/profile: `ACCOUNT`, `STUDENT`, `TEACHER`
- Project/application flow: `PROJECT`, `APPLICATION`, `SPECIAL_PROJECT_REQUEST`, `PROJECT_QUESTION`
- Workspace/accepted project flow: `PROJECT_MEMBER`, `PROJECT_CLOSURE`, `PROJECT_ARTIFACT`, `EVALUATION`
- Engagement/showcase/support: `FAVORITE_PROJECT`, `PROJECT_LIKE`, `QA_POST`
- Operations/policy: `OPERATION_LOG`, `EMERGENCY_NOTICE`, `ACTION_RATE_LIMIT_RECORD`, `SYSTEM_POLICY_SETTINGS`

There is no active `PROJECT_OUTCOME`, `PAST_SHOWCASE`, or `SHOWCASE_ENTRY` table.

## Core Relationships

- `ACCOUNT` optionally points to either `STUDENT` or `TEACHER`; admins have neither.
- `PROJECT.teacher_id` points to `TEACHER`.
- `APPLICATION` points to `PROJECT`, `STUDENT`, and `TEACHER`.
- `PROJECT_MEMBER` points to `PROJECT` and `STUDENT`, with a unique constraint on `(student_id, project_code)`.
- `PROJECT_CLOSURE.project_code` is both primary key and foreign key to `PROJECT.project_code`, so it is one closure row per project.
- `PROJECT_ARTIFACT` points to `PROJECT` and the uploading `ACCOUNT`.
- `EVALUATION` points one-to-one to `PROJECT_MEMBER` through unique `member_id`.
- `FAVORITE_PROJECT` and `PROJECT_LIKE` both use unique `(account_id, project_code)` constraints.

The old unique constraint on `APPLICATION(student_id, project_code)` is intentionally dropped by `LegacySchemaPatch`, because the flow now needs separate historical/current applications such as withdrawn records and second-round records.

## Project Detail Q&A Contract

`PROJECT_QUESTION` is the approved project-detail Q&A table. Students ask questions from a concrete project detail page, the project supervisor answers, and normal student/teacher project-detail reads return only non-hidden rows.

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

`QA_POST` is still the separate legacy Support/forum-style table and should not be treated as the official project-detail Q&A model.

## Workspace Outcome Contract

The current completed design is the simple single-outcome model:

- `PROJECT_CLOSURE` owns the shared final outcome poster and the shared 300-character project summary.
- `PROJECT_ARTIFACT` remains for final work/generic uploaded files and old compatibility paths. It is not the main model for the final outcome poster.
- Students and teachers can both overwrite the same poster and the same summary while closure status is `OPEN`.
- When closure status becomes `EVALUATION_OPEN` or `COMPLETED`, poster/artifact/summary changes are locked.

Important `PROJECT_CLOSURE` fields:

- `poster_url`
- `poster_original_filename`
- `poster_updated_by_account_id`
- `poster_updated_at`
- `poster_publish_decision`
- `poster_published`
- `project_summary`
- `summary_updated_by_account_id`
- `summary_updated_at`
- `final_work_artifact_id`
- `final_poster_artifact_id`
- `closure_status`
- `evaluation_opened_at`
- `finalized_at`
- `finalized_by_account_id`

Subtle compatibility behavior:

- Direct poster upload writes `PROJECT_CLOSURE.poster_url` and clears `final_poster_artifact_id`.
- The old teacher final-artifact route can still select a `POSTER` artifact, copy its URL into `PROJECT_CLOSURE.poster_url`, and set `final_poster_artifact_id`.
- Publishing a poster sets `PROJECT_CLOSURE.poster_published=true` and copies the poster URL into `PROJECT.poster_url`.
- Keeping a poster private sets `PROJECT_CLOSURE.poster_published=false` and clears `PROJECT.poster_url`.
- Project detail reads the published closure poster/summary when available, otherwise falls back to `PROJECT.poster_url`.
- Showcase lists completed projects with either a published closure poster or a fallback `PROJECT.poster_url`.

## Project And Showcase Fields

`PROJECT` remains the project body table:

- Identity/content: `project_code`, `title`, `description`, `keywords`, `topic_area`, `cycle_code`
- Requirements/tags: `required_skills`, `tags`
- Capacity/status: `capacity`, `current_members`, `ra_positions`, `status`
- Second round: `second_round_requested`, `second_round_requested_at`
- Showcase compatibility: `poster_url`, `academic_year`, `likes_count`, `is_excellent`, `final_outcome_pdf`
- Owner/audit: `teacher_id`, `created_at`, `updated_at`, `version`

Do not put future completed-project display fields into `PROJECT` by default. If the user later asks for richer completed outcomes such as `technologiesUsed`, GitHub URL, or video URL, first discuss whether they belong in a future `ProjectOutcome` model. The current approved model does not include that table.

## Status Enums To Preserve

- `ApplicationStatus`: `PENDING`, `PROVISIONAL_ACCEPTED`, `ACCEPTED`, `REJECTED`, `WITHDRAWN`
- `ProjectMemberStatus`: `ACTIVE`, `PENDING_TERMINATION`, `TERMINATED`
- `ProjectClosureStatus`: `OPEN`, `EVALUATION_OPEN`, `COMPLETED`
- `ProjectArtifactType`: `WORK`, `POSTER`
- `ProjectArtifactStatus`: `CANDIDATE`, `SELECTED`, `PUBLISHED`, `REJECTED`
- `ProjectStatus`: `DRAFT`, `AVAILABLE`, `CLOSED`, `REQUESTED`, `AGREED`, `ARCHIVED`, `COMPLETED`

For second-round application display, keep using `ApplicationStatus.WITHDRAWN` in the database and derive frontend display types in DTOs.

## Local H2 Snapshot On 2026-05-01

The current local `backend/data/appdb` snapshot was queried directly through H2:

- `ACCOUNT`: 57
- `STUDENT`: 50
- `TEACHER`: 6
- `PROJECT`: 28 total, with 8 `AVAILABLE` and 20 `COMPLETED`
- `APPLICATION`: 1 `PENDING`
- `PROJECT_MEMBER`: 0
- `PROJECT_CLOSURE`: 0
- `PROJECT_ARTIFACT`: 0
- `EVALUATION`: 0
- `SYSTEM_POLICY_SETTINGS`: 1

This snapshot is mutable runtime data. Do not treat these counts as seed contracts.

## Development Guardrails

- Before changing outcome/storage behavior, read `workflow/WorkspaceRedesign/workspace_outcome_database_discussion.md`.
- Do not add `ProjectOutcome`, `PastShowcase`, or `ShowcaseEntry` unless the user explicitly reopens that database direction.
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
