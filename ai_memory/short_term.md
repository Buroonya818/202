# Short-Term Memory

Last updated: 2026-04-29

This file is the current handoff board. Update it after meaningful work.

## Current State

- First cleanup pass has moved low-risk inactive material into `_archive_candidates/2026-04-28-safe-pass/`.
- Active source paths were preserved.
- Frontend build passed after cleanup.
- Backend compile passed after cleanup using cached Maven outside the sandbox.
- Root `AGENTS.md` now points to this `ai_memory/` folder.
- Phase 3 for `workflow/SecondRoundCollectionFlow/` is implemented: accepted-student exit requests now use `ProjectMember.status = PENDING_TERMINATION`; admin second-round initialization closes ordinary unfinished applications and expires pending exits; student/teacher workspace pages use real APIs.
- Follow-up refinement implemented: admin now initializes the global second-round collection window before teachers can open individual underfilled projects. `Project.secondRoundRequested` remains the project-level collection-open flag.

## Recent Changes

- 2026-04-29: Updated the active teacher applications page so the `Interview` toolbar action is hidden whenever `secondRoundEnabled=true`, and `openInterviewPage()` now guards against navigation during the 征集志愿 stage. This keeps second-round review to direct `Offer` / `Reject` actions as required. Verification: frontend `npm.cmd run build` passed.
- 2026-04-29: Updated the first three stat cards on the active teacher applications page. The former `Closed` card was replaced with `Total Applicants` as the first card, counting unique students who applied to the current project. `Pending` and `Accepted / Offer Sent` now also use current-project data independent of the table's Department/Major/Grade filters so the card metrics stay project-level. Verification: frontend `npm.cmd run build` passed.
- 2026-04-29: Adjusted the active teacher applications page `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue` so the fourth `征集志愿` stat card no longer grows taller when the project-open action is available. The action now renders only when it is actually clickable and is positioned as a compact top-right pill outside the card content flow. Verification: frontend `npm.cmd run build` passed.
- 2026-04-29: Refined Second Round Collection Flow project-level opening with minimal source changes. Backend changed `AdminPolicyService.initializeSecondRound` so global collection can be initialized even when no project has opened collection yet, and changed `SelectionFlowService.requestSecondRound` so teachers can open an underfilled project only after global `secondRoundEnabled=true`; the existing `Project.secondRoundRequested` flag is reused. Frontend changed only the active teacher applications page and admin second-round page: the teacher fourth card is locked in normal round, enabled only after admin global opening and project vacancy, and admin copy now explains that teachers must open each underfilled project before students can apply. Verification: backend compile passed, frontend `npm.cmd run build` passed, and focused PowerShell API smoke passed with 21 checks covering pre-admin teacher lock, admin global initialization with zero project openings, student hall hiding unopened projects, teacher project opening, student hall showing opened collection projects only, second-round application marking, and one-preference enforcement. Residual risk: `backend/data/appdb.*` appeared modified by local runtime state; source changes did not intentionally touch the default DB.
- 2026-04-29: Implemented Second Round Collection Flow Phase 3. Backend added `/api/flow/student/workspace`, `/api/flow/teacher/workspace`, `/api/flow/student/members/{memberId}/termination-request`, and `/api/flow/teacher/members/{memberId}/termination-decision`; reused existing `ApplicationStatus.WITHDRAWN` with DTO `withdrawnDisplayType` values `STUDENT_WITHDRAWN`, `WITHDRAWN_BY_SECOND_ROUND_OPEN`, and `WITHDRAWN_AFTER_APPROVED_EXIT`; admin initialization now sets `secondRoundEnabled`, `secondRoundInitializedAt`, withdraws ordinary `PENDING/PROVISIONAL_ACCEPTED`, and expires pending termination requests without deleting accepted memberships. Frontend replaced Workspace mock data with real APIs, updated student hall/tracker/offer wording and display types, and added admin pending-exit impact visibility. Verification: backend compile passed with cached Maven; frontend `npm.cmd run build` passed; PowerShell API smoke ran against a temporary H2 database on port 8081 with 23 PASS checks covering normal flow, accepted exit approval, unapproved exit expiry, second-round hall filtering, one-preference enforcement, direct second-round acceptance, three withdrawn display types, and special request separation. Note: default `backend/data/appdb.lock.db` can contain a stale H2 AUTO_SERVER address, so smoke used `SPRING_APPLICATION_JSON` to point Spring Boot at `target/phase3-smoke-db-*`.
- 2026-04-29: Resolved the user's Q2 follow-up for the second-round accepted-student exit flow. Confirmed `/student/workspace` and `/teacher/workspace` have termination UI shells but use frontend Mock Data/TODO API comments; backend has `ProjectMember.status`, `terminationReason`, `teacherFeedback`, and `ProjectMemberStatus.PENDING_TERMINATION`, but no real termination endpoints. Updated `workflow/SecondRoundCollectionFlow/phase1_analysis.md`, `phase2_tasks.md`, `development_task_card.md`, and `ai_memory/second_round_preference_flow_understanding.md` to move the exit mechanism to Workspace/member semantic APIs and leave Q2 pending human approval. No source code changes were made.
- 2026-04-29: User clarified the Workspace topic is a product-design discussion in Chinese, not a request to write a design document or implementation draft. Removed the accidentally created Workspace redesign draft file. Do not use `workflow/SecondRoundCollectionFlow/*` as references for this discussion. No source code changes were made.
- 2026-04-29: Located active development planning files related to Workspace/accepted-student exit inside the second-round flow: `workflow/SecondRoundCollectionFlow/phase1_analysis.md`, `workflow/SecondRoundCollectionFlow/phase2_tasks.md`, and `workflow/SecondRoundCollectionFlow/development_task_card.md`. User later clarified these are not the intended references for the Workspace UI redesign, so do not use them for that design discussion. No source code changes were made.
- 2026-04-29: Located prior Workspace adjustment notes for the user's next discussion. Primary source: `_archive_candidates/2026-04-28-safe-pass/对项目的了解/现有的问题v2.md`; supporting reference docs: `_archive_candidates/2026-04-28-safe-pass/对项目的了解/当前对话上下文交接.md`, `_archive_candidates/2026-04-28-safe-pass/新版PBI/master_logic_plan.md`, `_archive_candidates/2026-04-28-safe-pass/新版PBI/PBI_学生端_全新版.md`, and `_archive_candidates/2026-04-28-safe-pass/新版PBI/PBI_教师与管理端_全新版.md`. These files are reference-only because they live under `_archive_candidates/`. No source code changes were made.
- 2026-04-29: Created workflow handoff docs for the second-round / 征集志愿 feature under `workflow/SecondRoundCollectionFlow/`: `phase1_analysis.md`, `phase2_tasks.md`, and `development_task_card.md`. These establish requirements, decisions, task plan, and the manual `[x]` gate for a future development AI. No business code changes were made in this documentation step.
- 2026-04-29: Replaced the active routed teacher applications page at `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue` with the teammate-style layout: project capsule rail, inline project context, stat cards, applicant filters, and table actions. Supplementary Recruitment now calls the existing backend second-round request endpoint and no longer uses local fake open state. Verification: `npm.cmd run build` passed in `frontend/cpt202-frontend`; Vite dev server was started at `http://127.0.0.1:5175/`.
- 2026-04-29: User confirmed `WITHDRAWN` should be split into different frontend display types while keeping the database status unchanged. Updated status/reference docs accordingly. No source code changes were made.
- 2026-04-29: Added `ai_memory/application_status_transition_reference.md` to document existing database status codes, human-readable display types, and normal/second-round/accepted-exit transitions. User decided to reuse `WITHDRAWN` instead of adding new application status codes. No source code changes were made.
- 2026-04-29: Folded user confirmations into `ai_memory/second_round_preference_flow_understanding.md`: admin opening second round closes ordinary unfinished applications, teacher active lists hide them, accepted-student exits must be requested and approved before opening, and application status options are explained. No source code changes were made.
- 2026-04-29: Revised `ai_memory/second_round_preference_flow_understanding.md` from a user-perspective flow, adding admin impacts, accepted-offer exit-before-second-round rules, and project hall filtering expectations. No source code changes were made.
- 2026-04-29: Added `ai_memory/second_round_preference_flow_understanding.md` as a human-readable discussion draft for normal applications vs second-round / supplementary recruitment preferences. No source code changes were made.
- 2026-04-29: Captured student dashboard redesign idea in `ai_memory/student_dashboard_design_draft.md`. The exploratory `StudentHomeView.vue` implementation was reverted at user request; no active source-code change is intended from that experiment. Earlier verification before revert: `npm.cmd run build` passed in `frontend/cpt202-frontend`.
- 2026-04-29: Reviewed current application / second-round / special request flow for a planned "my second-round preferences" UI. No source code changes were made.
- 2026-04-28: Created `ai_memory/` with long-term memory, short-term memory, development workflow, and legacy document status.
- 2026-04-28: Replaced root `AGENTS.md` with a short entry point that tells agents what to read first.
- 2026-04-28: Confirmed `工作流指挥文件/fixbug.md` and `工作流指挥文件/开发AI任务单模板.md` are active workflow documents.
- 2026-04-28: User moved the active workflow files into `工作流指挥文件/`; memory paths were updated to match.
- 2026-04-28: Confirmed `CURRENT_TASK.md` is stale for Student Dashboard Decoupling; split endpoints and composables already exist.
- 2026-04-28: Moved archive candidates into `_archive_candidates/2026-04-28-safe-pass/`.

## Open Work

- Decide whether to keep or delete `_archive_candidates/2026-04-28-safe-pass/`.
- Decide whether old root agent files should be moved to an archive folder after the new memory system is accepted.
- Decide whether to remove tracked `node_modules/`, `dist/`, and `target/` in a second cleanup pass.
- Review remaining usage of `useStudentDashboard.js` before shrinking or deleting the old dashboard aggregate endpoint.

## Known Dirty/Generated State

- `backend/data/appdb.mv.db` and `backend/data/appdb.lock.db` may be modified by local backend runs.
- Git status currently includes many deletions from cleanup and new files under `_archive_candidates/`.
- The user manually moved some files after cleanup; always re-check actual paths before editing.

## Next Recommended Step

Phase 3 is implemented. Have a reviewer inspect the Phase 3 diff and rerun the backend/frontend checks from a clean working tree. If local backend startup uses the default file DB and H2 times out on a stale `AUTO_SERVER` lock, either close the old H2 owner process or use a temporary datasource override for smoke testing.

