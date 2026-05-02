# Module 2 Profile And Dashboard Refactor Execution Card

Last updated: 2026-05-02

## New Session Startup

Before doing any implementation, read these files in order:

1. `AGENTS.md`
2. `ai_memory/README.md`
3. `ai_memory/long_term.md`
4. `ai_memory/short_term.md`
5. `ai_memory/development_workflow.md`
6. `ai_memory/legacy_docs.md`
7. This file: `workflow/Module2ProfileDashboardRefactor/development_task_card.md`

Then run:

```powershell
git status --short
```

Expected known dirty state may include only:

```text
 M backend/data/appdb.lock.db
 M backend/data/appdb.mv.db
```

Do not stage, revert, delete, or commit those H2 runtime files unless the user explicitly asks.

## Goal

Refactor Module 2 ownership so student/teacher profile and dashboard code is easy to find, while preserving current behavior and public API paths.

This is a scoped module ownership pass, not a feature rewrite.

## Confirmed Module 2 Boundary

Module 2 owns profile management write behavior and dashboard read/display behavior.

Dashboard ownership is read-only aggregation. Module 2 may read application, interview, offer, project, and notification information from existing services or database-backed queries, but it must not own state transitions for those workflows.

### Included In Module 2

Student profile:

- Edit student name, student number, email, phone, department, major, grade, contact address.
- Required-field validation and visible completion progress.
- Phone/email/address format validation already present in the active frontend/backend.
- Save profile data through existing profile API behavior.
- Student avatar upload/crop/display.
- Student skills and profile summary.
- Student resume/document management: PDF upload, 5 MB limit, upload progress, file list, preview, delete, default resume.
- Keep current multi-resume behavior for this pass. Do not change it to single-resume replacement unless separately approved.

Student dashboard:

- Student dashboard shell/sidebar/topbar/notification entry.
- Student home/overview page.
- Read-only widgets for applications, messages/notifications, schedule/next action, and personal info completion.
- Dashboard buttons may navigate to the owning module pages, but must not implement application/interview/offer/workspace write behavior.

Teacher profile:

- Edit teacher name, department, email, phone, profile summary.
- Teacher avatar upload/crop/delete/display.
- Save profile data through existing profile API behavior.

Teacher dashboard:

- Teacher dashboard shell/sidebar/topbar/notification entry.
- Teacher welcome/overview page.
- Read-only widgets for project/application/offer/accepted counts, recent activity, and interview schedule summaries.
- Dashboard buttons may navigate to teacher application/workspace pages, but must not own those workflows.

Backend profile entry points:

- `POST /api/auth/profile`
- `POST /api/auth/profile/avatar`
- `POST /api/auth/profile/resume`
- `DELETE /api/auth/profile/resumes/{resumeId}`
- `POST /api/auth/profile/resumes/{resumeId}/default`

Backend dashboard read entry points:

- `GET /api/flow/student/overview`
- `GET /api/flow/student/dashboard` as legacy compatibility.
- `GET /api/flow/student/messages`
- `GET /api/flow/teacher/dashboard`

### Excluded From Module 2

Do not move or redesign these as part of this pass:

- Module 1 authentication/session behavior, including `/auth/me`.
- Student settings and teacher settings, because they currently mainly manage preferred language/account preference.
- Teacher candidate profile, because it is part of application review.
- Project hall, favorites, quick apply, and BrowseProjects.
- Project detail and Q&A.
- Tracker, offer, interview, teacher applications, candidate decision, and application state machine.
- Workspace, Showcase, Admin pages, Admin APIs.
- Notification generation rules and operation-log semantics.
- Database structure, seed restructuring, runtime H2 files, and uploads cleanup.

## Current Active Code Map

Frontend active routes:

- `frontend/cpt202-frontend/src/router/index.js`
- Student shell: `frontend/cpt202-frontend/src/views/StudentDashboard.vue`
- Student dashboard page: `frontend/cpt202-frontend/src/views/StudentHomeView.vue`
- Student profile page: `frontend/cpt202-frontend/src/views/StudentProfileView.vue`
- Teacher shell: `frontend/cpt202-frontend/src/views/teacher/TeacherDashboard.vue`
- Teacher dashboard page: `frontend/cpt202-frontend/src/views/teacher/TeacherWelcomeView.vue`
- Teacher profile page: `frontend/cpt202-frontend/src/views/teacher/TeacherProfileView.vue`

Frontend helpers to inspect:

- `frontend/cpt202-frontend/src/composables/useStudentOverview.js`
- `frontend/cpt202-frontend/src/composables/useStudentDashboard.js`
- `frontend/cpt202-frontend/src/composables/studentFlowShared.js`
- `frontend/cpt202-frontend/src/composables/useFlowNotifications.js`
- `frontend/cpt202-frontend/src/lib/avatar.js`
- `frontend/cpt202-frontend/src/lib/api.js`
- `frontend/cpt202-frontend/src/stores/user.js`

Backend active entry points:

- `backend/src/main/java/com/cpt202/backend/controller/AccountProfileController.java`
- `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`
- `backend/src/main/java/com/cpt202/backend/service/AccountService.java`
- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`

Backend DTOs to keep shared for this pass:

- `backend/src/main/java/com/cpt202/backend/dto/auth/ProfileUpdateRequestDTO.java`
- `backend/src/main/java/com/cpt202/backend/dto/auth/UserInfoResponseDTO.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/StudentDashboardResponse.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/StudentOverviewResponse.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/StudentMessagesResponse.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/TeacherDashboardResponse.java`

Do not move shared entities/repositories/utilities in this pass.

## Proposed Target Layout

Frontend:

```text
frontend/cpt202-frontend/src/views/module2/
  student/
    StudentDashboard.vue
    StudentHomeView.vue
    StudentProfileView.vue
  teacher/
    TeacherDashboard.vue
    TeacherWelcomeView.vue
    TeacherProfileView.vue
```

Backend:

```text
backend/src/main/java/com/cpt202/backend/module2/
  controller/
    AccountProfileController.java
    DashboardController.java
```

Keep these shared for now:

- `backend/src/main/java/com/cpt202/backend/service/AccountService.java`
- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
- `backend/src/main/java/com/cpt202/backend/dto/**`
- `backend/src/main/java/com/cpt202/backend/entity/**`
- `backend/src/main/java/com/cpt202/backend/repository/**`

Reason: `AccountService` is still used by Module 1 session current-user behavior, and `SelectionFlowService` still owns many cross-module application/workspace/showcase flows. Splitting them safely requires a separate service extraction pass.

## Execution Plan

### Task 1: Move Module 2 Frontend Route Targets

Files:

- Move: `frontend/cpt202-frontend/src/views/StudentDashboard.vue`
- Move: `frontend/cpt202-frontend/src/views/StudentHomeView.vue`
- Move: `frontend/cpt202-frontend/src/views/StudentProfileView.vue`
- Move: `frontend/cpt202-frontend/src/views/teacher/TeacherDashboard.vue`
- Move: `frontend/cpt202-frontend/src/views/teacher/TeacherWelcomeView.vue`
- Move: `frontend/cpt202-frontend/src/views/teacher/TeacherProfileView.vue`
- Modify: `frontend/cpt202-frontend/src/router/index.js`

Required behavior:

- Keep route URLs unchanged:
  - `/student`
  - `/student/dashboard`
  - `/student/profile`
  - `/teacher`
  - `/teacher/dashboard`
  - `/teacher/profile`
- Update router imports to point to `views/module2/...`.
- Update moved student files' scoped CSS paths from `../../website_template/...` to the correct new relative path from `src/views/module2/student/`.
- Do not move `StudentSettingsView.vue` or `TeacherSettingsView.vue`.
- Do not move teacher application pages or candidate profile.

Suggested CSS path after moving student files:

```vue
<style scoped src="../../../../website_template/student_web/dashboard.css"></style>
<style scoped src="../../../../website_template/student_web/index.css"></style>
<style scoped src="../../../../website_template/student_web/profile.css"></style>
```

Verification after Task 1:

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

Expected: build passes. Existing large chunk warning is acceptable.

### Task 2: Move Module 2 Backend Controllers

Files:

- Move: `backend/src/main/java/com/cpt202/backend/controller/AccountProfileController.java`
- Create or move into: `backend/src/main/java/com/cpt202/backend/module2/controller/AccountProfileController.java`
- Create: `backend/src/main/java/com/cpt202/backend/module2/controller/DashboardController.java`
- Modify: `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`

Required behavior:

- Preserve all public API paths.
- `AccountProfileController` may keep `@RequestMapping("/api/auth")`.
- Move only profile endpoints into Module 2 package.
- Extract only these dashboard read endpoints from `SelectionFlowController` into the new Module 2 dashboard controller:
  - `GET /api/flow/student/dashboard`
  - `GET /api/flow/student/overview`
  - `GET /api/flow/student/messages`
  - `GET /api/flow/teacher/dashboard`
- Keep notification endpoints in `SelectionFlowController` for now unless the user separately approves moving them. Notifications are used by dashboard, but their generation and seen state are cross-flow.
- Keep application, interview, offer, workspace, showcase, project detail, Q&A endpoints in their current controllers.
- Keep `AccountService` and `SelectionFlowService` in shared service package for this pass.

Implementation notes:

- New `DashboardController` should use the same `getCurrentAccountId(HttpServletRequest request)` helper pattern as `SelectionFlowController`.
- Remove the moved methods and now-unused imports from `SelectionFlowController`.
- If moving `AccountProfileController` keeps its existing `AuthenticationService` dependency, treat that as token-resolution plumbing only. Do not move `/auth/me` into Module 2.

Verification after Task 2:

```powershell
cd backend
.\mvnw.cmd "-Dtest=AvatarUploadStorageIntegrationTest,ApplicationInterviewFlowFixIntegrationTest" test
.\mvnw.cmd -DskipTests compile
```

Expected:

- Avatar upload tests pass, proving profile avatar behavior still works.
- Application interview flow tests pass, proving teacher dashboard data still reaches application flow pages.
- Compile passes.

### Task 3: Audit Low-Risk Cleanup Candidates Without Deleting

Files to inspect only:

- `frontend/cpt202-frontend/src/components/ProfileCompletionDialog.vue`
- `frontend/cpt202-frontend/src/composables/useStudentDashboard.js`

Classification guidance:

- `ProfileCompletionDialog.vue`: likely unused after Module 1 removed forced profile dialog from dashboard shells. If active imports remain absent after Task 1, classify as `B_ARCHIVE_OR_DELETE_LATER` or ask the user before deleting. Do not delete in this pass unless the user explicitly approves it as a separate cleanup.
- `useStudentDashboard.js`: still used by non-Module-2 pages such as project detail/support and by student profile before or during migration. Classify as `C_KEEP_REFACTOR`. Do not delete in this pass.

Required searches:

```powershell
git grep -n -I "ProfileCompletionDialog" -- frontend/cpt202-frontend/src
git grep -n -I "useStudentDashboard" -- frontend/cpt202-frontend/src
```

### Task 4: Update Memory

Modify:

- `ai_memory/short_term.md`

Record:

- Module 2 confirmed boundary.
- Files moved.
- Backend controllers moved.
- Verification commands and results.
- Deferred items:
  - service extraction from `AccountService`
  - dashboard query extraction from `SelectionFlowService`
  - `ProfileCompletionDialog.vue` cleanup decision
  - old `useStudentDashboard.js` compatibility/debt

Only update `ai_memory/long_term.md` if the final committed structure changes stable project layout.

## Do Not Do In This Pass

- Do not change public route paths or API paths.
- Do not change profile PBI behavior.
- Do not convert multi-resume behavior to single-resume replacement.
- Do not move `/auth/me`.
- Do not move settings pages.
- Do not move teacher candidate profile.
- Do not move or delete runtime H2 DB files.
- Do not move or delete backend uploads.
- Do not move shared entities/repositories/DTOs/utilities.
- Do not split `SelectionFlowService` deeply in the same pass.
- Do not commit `backend/data/appdb.*`.

## Final Verification For New Session

Run:

```powershell
cd backend
.\mvnw.cmd "-Dtest=AvatarUploadStorageIntegrationTest,ApplicationInterviewFlowFixIntegrationTest" test
.\mvnw.cmd -DskipTests compile

cd ..\frontend\cpt202-frontend
npm.cmd run build

cd ..\..
git diff --check
git status --short
```

Report:

- impacted flow: Module 2 profile/dashboard ownership.
- verification result.
- remaining dirty files.
- any deferred cleanup classifications.

Commit only after verification passes, and stage only Module 2 refactor files plus memory updates. Do not stage `backend/data/appdb.*`.
