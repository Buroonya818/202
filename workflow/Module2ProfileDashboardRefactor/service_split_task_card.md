# Module 2 Profile And Dashboard Service Split Task Card

Last updated: 2026-05-02

## Startup

Before implementation, read:

1. `AGENTS.md`
2. `ai_memory/README.md`
3. `ai_memory/long_term.md`
4. `ai_memory/short_term.md`
5. `ai_memory/development_workflow.md`
6. `workflow/Module2ProfileDashboardRefactor/development_task_card.md`
7. This file

Then run:

```powershell
git status --short
```

Do not stage, revert, delete, or commit `backend/data/appdb.*`.

## Goal

Complete the second Module 2 ownership pass by moving clearly owned backend service logic under `backend/src/main/java/com/cpt202/backend/module2/service/`, while preserving public routes, public API paths, database structure, and runtime behavior.

This pass exists because Module 2 controller entry points have already moved, but profile/dashboard service logic still lives in shared `AccountService` and `SelectionFlowService`.

## Confirmed Principle

Use frontend-first tracing as the default discovery method:

```text
Vue route/page -> composable/API call -> public API path -> controller method -> service method -> dependencies
```

Then run global reference checks only to prove a method is safe to move or should remain shared.

Business-owned services may live under their owner module even when other modules call them. Only truly ownerless infrastructure/cross-flow logic should remain in shared service packages.

## Target Ownership

Module 2 should own:

- student/teacher profile update behavior;
- student/teacher avatar upload/delete behavior;
- student resume upload/delete/default behavior;
- resume metadata compatibility for legacy `resumeLinks`;
- student dashboard/home overview read aggregation;
- student dashboard legacy read endpoint compatibility;
- student messages summary read endpoint;
- teacher dashboard read aggregation.

Module 2 must not own:

- Module 1 auth/session behavior, especially `/api/auth/me`;
- login/register/logout/password recovery;
- application submission/withdrawal state changes;
- interview scheduling/response;
- offer issuing/decision;
- workspace state changes;
- showcase, admin, BrowseProjects, project detail/Q&A;
- notification generation or seen-state mutation;
- database schema changes or runtime H2/upload cleanup.

## Target Backend Layout

```text
backend/src/main/java/com/cpt202/backend/module2/
  controller/
    AccountProfileController.java
    DashboardController.java
  service/
    ProfileService.java
    DashboardQueryService.java
```

Allowed cross-module calls:

- Module 1 `/auth/me` may call a Module 2 profile read method if needed to assemble current-user profile information.
- Module 2 dashboard read services may read flow/application/interview/offer data through repositories or a shared read helper, but must not perform state transitions.

## Task 1: Trace Frontend Calls

Start from active Module 2 frontend files:

- `frontend/cpt202-frontend/src/views/module2/student/StudentDashboard.vue`
- `frontend/cpt202-frontend/src/views/module2/student/StudentHomeView.vue`
- `frontend/cpt202-frontend/src/views/module2/student/StudentProfileView.vue`
- `frontend/cpt202-frontend/src/views/module2/teacher/TeacherDashboard.vue`
- `frontend/cpt202-frontend/src/views/module2/teacher/TeacherWelcomeView.vue`
- `frontend/cpt202-frontend/src/views/module2/teacher/TeacherProfileView.vue`

Map their API calls through:

- `frontend/cpt202-frontend/src/composables/useStudentOverview.js`
- `frontend/cpt202-frontend/src/composables/useStudentDashboard.js`
- `frontend/cpt202-frontend/src/composables/useFlowNotifications.js`
- `frontend/cpt202-frontend/src/lib/api.js`
- `frontend/cpt202-frontend/src/stores/user.js`

Expected Module 2 API paths:

- `POST /api/auth/profile`
- `POST /api/auth/profile/avatar`
- `POST /api/auth/profile/resume`
- `DELETE /api/auth/profile/resumes/{resumeId}`
- `POST /api/auth/profile/resumes/{resumeId}/default`
- `GET /api/flow/student/dashboard`
- `GET /api/flow/student/overview`
- `GET /api/flow/student/messages`
- `GET /api/flow/teacher/dashboard`

## Task 2: Extract ProfileService

Create:

- `backend/src/main/java/com/cpt202/backend/module2/service/ProfileService.java`

Move profile-owned behavior out of shared `AccountService`:

- current user profile assembly needed by profile APIs;
- `updateProfile`;
- `uploadAvatar`;
- `uploadStudentResume`;
- `deleteResume`;
- `setDefaultResume`;
- helper behavior that only exists for profile/avatar/resume management.

Keep or create a small shared/account-facing method only if Module 1 `/auth/me` still needs profile-enriched user info. If Module 1 calls a Module 2 read method, document that Module 2 owns profile details.

Keep shared:

- auth token resolution in Module 1 `AuthenticationService`;
- account login/session/password behavior;
- `Account`, `Student`, `Teacher` entities and repositories unless separately approved.

## Task 3: Extract DashboardQueryService

Create:

- `backend/src/main/java/com/cpt202/backend/module2/service/DashboardQueryService.java`

Move only read aggregation out of shared `SelectionFlowService`:

- `getStudentDashboard`
- `getStudentOverview`
- `getStudentMessages`
- `getTeacherDashboard`
- private helper methods that are only used by those dashboard reads, if moving them does not pull state-change workflows into Module 2.

If a helper is shared by application/interview/offer/workspace transitions, leave it shared for now and call it through a narrow method or duplicate a small pure read helper only when safer.

Dashboard query service must not:

- submit, withdraw, or mutate applications;
- schedule or respond to interviews;
- issue or decide offers;
- mutate workspace, showcase, notification seen state, or admin state.

## Task 4: Update Controllers

Update Module 2 controllers to use the new services:

- `AccountProfileController` should call `ProfileService`.
- `DashboardController` should call `DashboardQueryService`.

Public API paths must remain unchanged.

## Task 5: Reference Safety Check

After extraction, run targeted reference checks:

```powershell
git grep -n -I "getCurrentUserInfo\|updateProfile\|uploadAvatar\|uploadStudentResume\|deleteResume\|setDefaultResume" -- backend/src/main/java backend/src/test
git grep -n -I "getStudentDashboard\|getStudentOverview\|getStudentMessages\|getTeacherDashboard" -- backend/src/main/java backend/src/test
```

Classify any remaining shared service method:

- `MODULE_OWNED`: move now.
- `MODULE_FACADE`: leave a delegating wrapper temporarily and document why.
- `TRUE_SHARED`: keep shared and document why.

## Verification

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

Expected:

- profile avatar/resume tests pass, including legacy resume deletion;
- application/interview flow test still passes, proving dashboard extraction did not break flow data visibility;
- backend compile passes;
- frontend build passes with only the existing large chunk warning;
- `backend/data/appdb.*` may remain dirty but must not be staged.

## Memory Update

After implementation, update `ai_memory/short_term.md` with:

- services moved;
- any `MODULE_FACADE` or `TRUE_SHARED` methods left behind;
- verification results;
- remaining risks and next recommended module split.

Update `ai_memory/long_term.md` if Module 2 service paths become stable after verification.
