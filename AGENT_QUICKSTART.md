# Agent Quickstart

Last reviewed: 2026-04-26

This file is a fast onboarding guide for future agents working in this repository. It summarizes the executable code structure, the main business flows, and the most important implementation caveats discovered during a full source read of the backend and frontend application code.

Default working mode is now sequential:

1. one agent works at a time
2. the current task state is recorded in `CURRENT_TASK.md`
3. future agents should read this file first, then `CURRENT_TASK.md`, then check `git status`

## 1. Repo Shape

Runtime code is split into:

- `backend/`: Spring Boot backend
- `frontend/cpt202-frontend/`: Vue 3 frontend

Root-level files like `README.md`, `PROJECT_OVERVIEW.md`, `fixbug.md`, `workflow/`, and other Chinese-named folders are useful as context, but they are not the main runtime code path.

Root `package.json` is only a convenience launcher for starting backend and frontend together.

## 2. Tech Stack

### Backend

- Java 21
- Spring Boot 3.5
- Spring Web
- Spring Data JPA
- H2 file database
- JWT via `jjwt`
- Password hashing via `BCryptPasswordEncoder`

Key files:

- `backend/pom.xml`
- `backend/src/main/resources/application.yml`
- `backend/src/main/java/com/cpt202/backend/BackendApplication.java`

### Frontend

- Vue 3
- Vite
- Vue Router
- Pinia
- Element Plus
- Axios

Key files:

- `frontend/cpt202-frontend/package.json`
- `frontend/cpt202-frontend/vite.config.js`
- `frontend/cpt202-frontend/src/main.js`
- `frontend/cpt202-frontend/src/router/index.js`

## 3. Backend Architecture

The backend follows a conventional layered structure:

- `controller/`: REST endpoints
- `service/`: business logic
- `repository/`: JPA data access
- `entity/`: database entities
- `dto/`: API payloads
- `config/`: JWT interceptor, MVC config, converters
- `exception/`: global API exception handling
- `policy/`: lightweight state/action policy helpers
- `util/`: JWT helper

There are 119 Java source files under `backend/src/main/java/com/cpt202/backend`.

## 4. Backend Entry and Security

### App boot

- `BackendApplication.java` starts Spring Boot.
- `DataLoader.java` seeds accounts, students, teachers, projects, policies, and sample Q&A posts from `init-data.json`.
- `LegacySchemaPatch.java` patches older H2 schemas at startup.

### Authentication model

This project does not use full Spring Security request authorization.

Instead it uses:

- `SecurityConfig.java`: only provides `BCryptPasswordEncoder`
- `JwtUtils.java`: token generation and parsing
- `JwtInterceptor.java`: checks `Authorization: Bearer ...`
- `WebMvcConfig.java`: applies the interceptor to `/api/**`, except `/api/auth/**`

The interceptor writes these request attributes:

- `currentAccountId`
- `currentUsername`
- `currentIdentity`

Those attributes are consumed directly by controllers and services.

## 5. Core Backend Data Model

### Account and role model

- `Account`: top-level login identity
- `Student`: student profile
- `Teacher`: teacher profile

`Account.identity` must match linked entity state:

- `STUDENT` -> linked student only
- `TEACHER` -> linked teacher only
- `ADMIN` -> no linked student/teacher

### Main workflow entities

- `Project`: research/project topic published by teacher
- `Application`: student application to a project
- `ProjectMember`: accepted student formally joined to a project
- `FavoriteProject`: student favorites
- `ProjectQuestion`: student question on project detail page
- `SpecialProjectRequest`: special application request reviewed by admin
- `QaPost`: support/Q&A forum content
- `EmergencyNotice`: admin-published system notice
- `SystemPolicySettings`: global policy switches
- `OperationLog`: action/event log
- `ActionRateLimitRecord`: anti-repeat-click / anti-spam limits

Important enums:

- `ApplicationStatus`: `PENDING`, `PROVISIONAL_ACCEPTED`, `ACCEPTED`, `REJECTED`, `WITHDRAWN`
- `ProjectStatus`: `DRAFT`, `AVAILABLE`, `CLOSED`, `REQUESTED`, `AGREED`, `ARCHIVED`, `COMPLETED`
- `RecommendationPolicy`: `DEFAULT`, `INTERDISCIPLINARY_HORIZON_BROADENING`, `TECHNICAL_DEEP_DIVE`

## 6. Main Backend Service Responsibilities

### `SelectionFlowService`

This is the core business service and the most important file in the repo.

Path:

- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`

It drives most of the real system behavior:

- student dashboard
- teacher dashboard
- project browse/detail data for the main student flow
- application submission
- favorite apply-all
- withdraw single/all
- interview invite + response
- offer issue + student decision
- membership sync
- second-round request/delegation
- showcase data
- flow notifications

If a task changes student or teacher workflow behavior, this file is the first place to inspect.

### `AccountService`

Handles:

- register
- login
- `/auth/me`
- profile update
- avatar upload
- resume upload/delete/default selection
- security questions
- password reset

Important note:

- student resumes are stored as uploaded PDFs under `backend/uploads/resumes`
- avatars are stored under `backend/uploads/avatars`

### `AdminPolicyService`

Handles:

- admin dashboard summary
- delete account with cascade cleanup
- initialize second round
- blind recruiting toggle
- recommendation policy update
- Q&A moderation
- special request listing
- accepted-student CSV export

### `Module4StudentService`

This is a separate, cleaner student workflow implementation under:

- `/api/module4/student/*`

It supports:

- project search
- project detail
- request creation
- request listing
- request withdrawal

It has its own error contract via `Module4ErrorResponse` and `Module4ExceptionHandler`.

Important caveat:

- the current frontend mostly does not use this module
- the main running frontend instead uses `/api/flow/*`

### Smaller services

- `SpecialProjectRequestService`: special request submission and admin decision
- `EmergencyNoticeService`: active notice retrieval and acknowledgement
- `QaService`: forum post creation/reporting
- `OperationLogService`: system action logging
- `ActionRateLimitService`: frequency controls for repeated actions

## 7. Backend Controllers and API Groups

### `/api/auth`

Controller:

- `AuthController`

Covers:

- register
- login
- me
- profile update
- avatar/resume management
- security questions
- reset password
- logout

### `/api/flow`

Controller:

- `SelectionFlowController`

This is the main active business API used by the frontend.

Contains:

- student dashboard
- teacher dashboard
- notifications
- student applications
- teacher decisions
- project question APIs
- showcase
- favorites
- second round actions

### `/api/admin`

Controller:

- `AdminController`

Contains:

- admin dashboard
- delete account
- second-round initialization
- blind recruiting
- recommendation policy
- moderation
- notices
- logs
- special requests
- CSV export

### `/api/qa`

Controller:

- `QaController`

### `/api/notices`

Controller:

- `NoticeController`

### `/api/module4/student`

Controller:

- `Module4StudentController`

### `/api/flow/student/special-requests`

Controller:

- `SpecialProjectRequestController`

## 8. Frontend Architecture

There are 65 source files under `frontend/cpt202-frontend/src`.

The frontend is organized by:

- app entry
- shared store/composables/lib
- role-based route shells
- page views

### Entry

- `src/main.js`: creates app, Pinia, router, Element Plus
- `src/App.vue`: if token exists, calls `/auth/me` once on mount and refreshes user info

### Router

- `src/router/index.js`

The router splits pages by role:

- `/student/*`
- `/teacher/*`
- `/admin/*`

It also contains a student profile-completion guard:

- incomplete student profiles are blocked from most student child routes
- they get redirected back to `/student/dashboard`

### Store

- `src/stores/user.js`

Stores:

- token
- account identity
- display info
- preferred language
- profile completion flag

Persistence uses `localStorage` keys:

- `user-token`
- `user-info`

### API client

- `src/lib/api.js`

Behavior:

- adds bearer token automatically
- clears local auth state on 401
- redirects to `/login?redirect=...`

## 9. Frontend Role Shells

### Student shell

- `src/views/StudentDashboard.vue`

Responsibilities:

- left sidebar
- topbar/profile/logout
- profile completion dialog
- emergency notice dialog
- student notification drawer

It uses:

- `useEmergencyNotice`
- `useFlowNotifications`

### Teacher shell

- `src/views/teacher/TeacherDashboard.vue`

Responsibilities:

- teacher layout shell
- navigation
- logout
- profile completion dialog

### Admin shell

- `src/views/AdminDashboard.vue`

Responsibilities:

- admin layout shell
- navigation
- logout
- emergency notice dialog

## 10. Frontend Shared Composables

### `useStudentDashboard`

Path:

- `src/composables/useStudentDashboard.js`

Main role:

- calls `/flow/student/dashboard`
- stores the returned dashboard payload
- provides formatting helpers
- provides status labels and convenience checks

Important note:

- many student pages are thin wrappers around this single dashboard payload

### `useAdminDashboard`

Path:

- `src/composables/useAdminDashboard.js`

Main role:

- wraps `/api/admin/*` requests

### `useFlowNotifications`

Path:

- `src/composables/useFlowNotifications.js`

Main role:

- fetches student/teacher notification lists
- tracks unread state via localStorage timestamps

### `useEmergencyNotice`

Path:

- `src/composables/useEmergencyNotice.js`

Main role:

- load active notice
- acknowledge notice

## 11. Frontend Student Pages

Most complete student pages:

- `StudentHomeView.vue`
- `StudentHallView.vue`
- `StudentTrackerView.vue`
- `StudentOfferView.vue`
- `StudentProfileView.vue`
- `StudentSupportView.vue`
- `StudentFavoritesView.vue`
- `StudentProjectDetailView.vue`
- `SharedShowcaseView.vue`

### Student flow wiring

Main student workflow is built around `/flow/student/dashboard` plus a few direct action APIs.

Typical flow:

1. `StudentHallView.vue` browses projects from dashboard data
2. student submits application via `/flow/student/applications`
3. `StudentTrackerView.vue` shows application states
4. `StudentOfferView.vue` handles interview response and offer decisions
5. `StudentProfileView.vue` manages avatar, resume, and profile fields
6. `StudentSupportView.vue` handles Q&A posts and special requests

### Student detail page

- `StudentProjectDetailView.vue` directly calls:
  - `/flow/student/projects/{projectCode}`
  - `/flow/student/projects/{projectCode}/questions`

It also uses `sessionStorage` as a fallback cache.

## 12. Frontend Teacher Pages

Main teacher pages:

- `src/views/teacher/TeacherApplicationsView.vue`
- `src/views/TeacherProjectsView.vue`
- `src/views/TeacherSettingsView.vue`
- `src/views/TeacherSupportView.vue`

Teacher workflow is centered on:

- `/flow/teacher/dashboard`
- `/flow/teacher/offers`
- `/flow/teacher/schedule`
- `/flow/teacher/projects`
- second-round and delegation endpoints

`TeacherApplicationsView.vue` is the heaviest teacher page. It handles:

- filtering applications
- batch selection
- offer/reject decisions
- batch interview scheduling
- project publishing

## 13. Frontend Admin Pages

Main admin pages:

- `AdminWelcomeView.vue`
- `AdminAccountsView.vue`
- `AdminSecondRoundView.vue`
- `AdminBlindRecruitingView.vue`
- `AdminQaModerationView.vue`
- `AdminRecommendationView.vue`
- `AdminSpecialRequestsView.vue`
- `AdminOperationLogsView.vue`
- `AdminSettingsView.vue`

Admin pages consistently use `useAdminDashboard`.

## 14. Important Business Flows

### Authentication

Backend:

- `AccountService`
- `AuthController`

Frontend:

- `Login.vue`
- `Register.vue`
- `stores/user.js`
- `lib/api.js`

Flow:

1. login returns JWT
2. frontend stores token
3. app or login page calls `/auth/me`
4. role-based route redirect follows `identity`

### Student project application flow

Main files:

- backend `SelectionFlowService`
- frontend `StudentHallView.vue`, `StudentTrackerView.vue`, `StudentOfferView.vue`

Flow:

1. student browses available projects
2. student submits application
3. teacher invites interview
4. student accepts/declines slot
5. teacher issues provisional offers
6. student accepts/rejects offer
7. accepted application becomes `ProjectMember`
8. other applications are auto-rejected

### Second round flow

Main files:

- backend `AdminPolicyService`
- backend `SelectionFlowService`
- frontend `AdminSecondRoundView.vue`
- frontend `TeacherProjectsView.vue`
- frontend `StudentOfferView.vue` delegated actions

Flow:

1. teacher requests second round for underfilled project
2. admin initializes second round globally
3. unmatched students get notified
4. second-round requested projects become available to slided students
5. teacher can delegate review rights to an accepted student in the same project

### Special request flow

Main files:

- backend `SpecialProjectRequestService`
- frontend `StudentSupportView.vue`
- frontend `AdminSpecialRequestsView.vue`

Flow:

1. student submits special request with existing resume + reason + optional image evidence
2. admin approves or rejects
3. approval creates a normal pending `Application`

### Blind recruiting

Main files:

- backend `AdminPolicyService`
- backend `SelectionFlowService.toTeacherApplicationCard`
- frontend `AdminBlindRecruitingView.vue`
- frontend `teacher/TeacherApplicationsView.vue`

Effect:

- teacher-side student identity fields are hidden or masked
- resume and motivation become primary review inputs

## 15. Known Structural Caveats

These are the most important findings for future work.

### 1. Main workflow is duplicated conceptually

There are two student-flow API families:

- `/api/flow/*`
- `/api/module4/student/*`

The main frontend currently uses `/api/flow/*`.

Implication:

- changes to one flow do not automatically affect the other
- do not assume `Module4StudentService` powers the current UI

### 2. `SelectionFlowService` is a hotspot

This file is very large and mixes:

- dashboard assembly
- state transitions
- event logging
- filtering/sorting
- notification shaping
- second-round logic

Implication:

- any change here can have broad side effects
- verify both student and teacher dashboards after edits

### 3. Teacher view duplication exists

There are duplicate filenames across:

- `src/views/*`
- `src/views/teacher/*`

Examples:

- `TeacherProjectsView.vue`
- `TeacherSettingsView.vue`
- `TeacherWorkspaceView.vue`

Current router uses a mix of both directories.

Implication:

- always check the router before editing a teacher page
- do not assume the file with the obvious name is the one actually mounted

### 4. Workspace pages are not fully integrated

These pages still contain mock data and TODO integration notes:

- `src/views/StudentWorkspaceView.vue`
- `src/views/TeacherWorkspaceView.vue`

Implication:

- these are not fully connected to live backend workflow
- avoid assuming termination/evaluation APIs already exist

### 5. Frontend showcase likes appear local-only

`SharedShowcaseView.vue` mutates a local `liked` flag and `likes` count in memory.

Implication:

- liking showcase items is currently presentation logic, not durable backend state

### 6. Test coverage is thin

Backend tests are minimal:

- context load
- one project detail integration test

Frontend has no real source-level business tests in `src`.

Implication:

- manual verification matters after changes
- regression risk is non-trivial

## 16. Current Runtime Conventions

### Backend storage

- H2 database file: `backend/data`
- uploaded files: `backend/uploads`

### Frontend dev proxy

`vite.config.js` proxies:

- `/api` -> `http://127.0.0.1:8080`

### Student profile gate

A student is considered complete only when these exist:

- `name`
- `studentNo`
- `department`
- `major`
- `grade`

This logic is enforced in frontend route guarding and store state.

## 17. Suggested Reading Order For Future Agents

If you need to work on authentication:

1. `frontend/src/views/Login.vue`
2. `frontend/src/stores/user.js`
3. `frontend/src/lib/api.js`
4. `backend/service/AccountService.java`
5. `backend/controller/AuthController.java`
6. `backend/config/JwtInterceptor.java`

If you need to work on student application flow:

1. `frontend/src/composables/useStudentDashboard.js`
2. `frontend/src/views/StudentHallView.vue`
3. `frontend/src/views/StudentTrackerView.vue`
4. `frontend/src/views/StudentOfferView.vue`
5. `backend/service/SelectionFlowService.java`
6. `backend/controller/SelectionFlowController.java`
7. `backend/entity/Application.java`
8. `backend/entity/ProjectMember.java`

If you need to work on teacher review flow:

1. `frontend/src/views/teacher/TeacherApplicationsView.vue`
2. `frontend/src/views/TeacherProjectsView.vue`
3. `backend/service/SelectionFlowService.java`
4. `backend/dto/flow/*`

If you need to work on admin controls:

1. `frontend/src/composables/useAdminDashboard.js`
2. `frontend/src/views/AdminWelcomeView.vue`
3. `frontend/src/views/AdminSecondRoundView.vue`
4. `frontend/src/views/AdminBlindRecruitingView.vue`
5. `backend/service/AdminPolicyService.java`
6. `backend/controller/AdminController.java`

## 18. Bottom Line

For most real feature work in this repo:

- frontend entry point is the router and role shell
- backend entry point is usually `SelectionFlowService`
- admin behavior is centralized and relatively clean
- student and teacher main flow is implemented, but workspace/evaluation/termination areas are still partially mocked
- duplicated teacher views and dual student-flow APIs are the two biggest navigation traps
