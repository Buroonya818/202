# Long-Term Memory

Last updated: 2026-05-05

This file stores stable project knowledge. It should not become a daily log.

## Project Shape

This is a full-stack CPT202 academic project collaboration platform.

Active runtime code:

- `backend/`: Spring Boot backend.
- `backend/src/main/java/com/cpt202/backend/`: controllers, services, entities, repositories, DTOs, policies, config.
- `backend/src/main/resources/`: backend config, schema, and seed data.
- `backend/src/test/`: backend tests.
- `frontend/cpt202-frontend/`: Vue frontend.
- `frontend/cpt202-frontend/src/`: active frontend source.
- `frontend/cpt202-frontend/public/posters/`: poster PDFs used by seed data and showcase/project screens.
- `frontend/cpt202-frontend/website_template/student_web/*.css` and `image.png`: still imported by Vue files. They look like template files, but are active dependencies.

Do not treat these as active runtime code:

- `_archive_candidates/`: deleted on 2026-05-01 after the user confirmed root `新版PBI/` keeps the wanted PBI/reference material. If this path reappears, treat it as reference-only, not active runtime code.
- `node_modules/`: generated dependencies; root `node_modules/` was removed from Git tracking on 2026-05-01 and is ignored by root `.gitignore`.
- `_local_artifacts/`: local-only ignored preservation area for generated logs, smoke outputs, screenshots, and temporary experiment artifacts. Do not put active source, active tests, runtime databases, or uploads there as a cleanup shortcut.
- `.claude/`: local agent/tool state; removed from Git tracking on 2026-05-01 and ignored. Do not rely on it as project documentation.
- Root `.vscode/`: local editor settings; removed from Git tracking on 2026-05-01 and ignored. `frontend/cpt202-frontend/.vscode/extensions.json` remains tracked as a frontend extension recommendation.
- `frontend/cpt202-frontend/dist/`: generated frontend build output.
- `backend/target/`: generated backend build output.
- historical workflow folders unless the user explicitly points to them.

Active AI workflow files:

- `工作流指挥文件/fixbug.md`
- `工作流指挥文件/开发AI任务单模板.md`

Stable module refactor convention:

- Database redesign/simplification is a Module-ownership clarity exercise, not a feature-deletion exercise by default. Preserve active frontend-visible behavior unless explicitly approved for removal. It is acceptable to split mixed fields out of a broad table into module-owned extension/profile tables, even if the physical table count does not decrease, when that makes ownership clearer for teammates.

- When splitting teammate/PBI-owned modules, discuss and agree the module's included/excluded features before moving code. Prefer one visible frontend folder such as `frontend/cpt202-frontend/src/views/moduleX/` and one visible backend package such as `backend/src/main/java/com/cpt202/backend/moduleX/` for code owned by that module. Keep shared entities/repositories/utilities in shared locations unless a separate refactor is approved.
- Current teammate ownership mapping: Module 1 = cj, Module 2 = 胡, Module 3 = 黄金龙, Module 4 = hao, Module 5 = 徐, Module 6 = lly, Module 7 = 黄金龙, Module 8 = 邹嘉豪, Module 9 = bce.

## Tech Stack

Backend:

- Java 21
- Spring Boot 3.5
- Spring Web
- Spring Data JPA
- H2 file database
- JWT
- BCrypt password hashing

Frontend:

- Vue 3
- Vite
- Vue Router
- Pinia
- Element Plus
- Axios

## Important Runtime Files

- Root launcher: `package.json`
- Backend dependencies: `backend/pom.xml`
- Backend config: `backend/src/main/resources/application.yml`
- Backend seed data: `backend/src/main/resources/init-data.json`
- Current backend database map: `ai_memory/database_structure_current.md`
- Frontend dependencies: `frontend/cpt202-frontend/package.json`
- Frontend router: `frontend/cpt202-frontend/src/router/index.js`

## Backend Map

Flow API entry points are now split by module ownership rather than routed through the old SelectionFlow shell:

- `backend/src/main/java/com/cpt202/backend/module2/controller/`, `module3/controller/`, `module4/controller/`, `module5/controller/`, `module6/controller/`, `module7/controller/`, `module8/controller/`, and `module9/controller/` own their public surfaces while preserving existing public API paths.
- Shared support lives under `backend/src/main/java/com/cpt202/backend/shared/`, with `shared/controller/` for shared consumer/support entry points and `shared/service/` for genuinely cross-module support such as notifications, application membership side effects, phase display, audit logging, and rate limiting.
- `StudentDashboardResponse.java` and split student response DTOs under `backend/src/main/java/com/cpt202/backend/dto/flow/` remain shared DTOs.
- The old `SelectionFlowController.java` and `SelectionFlowService.java` shell was retired on 2026-05-03 after the last delegated compatibility routes moved to module-owned controllers.

Other important areas:

- `module1/`: Module 1 authentication/account-entry boundary. It owns registration, login/logout, `/auth/me`, password hint behavior, security-question password recovery, and role-routing data returned from login. Public paths still use `/api/auth/...`.
- `module2/controller/AccountProfileController.java` and `module2/service/ProfileService.java`: logged-in student/teacher profile update, avatar upload, current-user profile assembly, and student resume behavior. This is Module 2 profile ownership even though the public path still starts with `/api/auth/profile...`, and Module 1 `/auth/me` may call this owned profile read method.
- `module2/controller/DashboardController.java`, `module2/controller/StudentDelegatedReviewController.java`, `module2/service/DashboardQueryService.java`, `module2/service/StudentDashboardQueryService.java`, and `module2/service/TeacherDashboardQueryService.java`: Module 2 dashboard read ownership for the unchanged `/api/flow/student/dashboard`, `/api/flow/student/overview`, `/api/flow/student/messages`, `/api/flow/teacher/dashboard`, and legacy `/api/flow/student/delegated-reviews` paths. Student messages reuse shared `FlowNotificationService`. Dashboard remains read-only; application/interview/offer state changes stay with their owner modules/shared flow area, and Workspace state changes stay in Module 8.
- `shared/controller/FlowNotificationController.java` and `shared/service/FlowNotificationService.java`: TRUE_SHARED flow-notification ownership for `/api/flow/student/notifications`, `/api/flow/teacher/notifications`, and student dashboard message mapping. Notifications are read models over `OperationLog` events produced by multiple modules; they are not owned by Module 4, 5, or 8 individually.
- `module9/controller/AdminController.java` plus `module9/service/AdminPolicyService.java`, `module9/service/AdminSecondRoundInitializationService.java`, and `module9/service/EmergencyNoticeService.java`: Module 9 admin console ownership for `/api/admin/...` dashboard, accounts, policies, second-round admin entry, project-level Q&A hide-only management, operation-log view, emergency-notice publish, emergency-notice state, and CSV export entry points. Public API paths stay under `/api/admin/...`. The admin second-round initialize endpoint stays Module 9-owned as an admin route and Module 9 performs the global second-round initialization state changes. The old admin `QA_POST` moderation and Special Request approval surfaces were retired on 2026-05-03. `shared/controller/NoticeController.java` remains a shared consumer entry point for `/api/notices/...` but calls the Module 9-owned notice service. `shared/service/OperationLogService.java` remains a shared audit writer used by multiple flows.
- `module3/controller/` and `module3/service/`: Module 3 BrowseProjects/search-hall ownership for student hall, student favorites, and teacher browse-projects public entry points. Public paths stay under `/api/browse-projects/...`; legacy `/api/flow/student/projects`, `/api/flow/student/favorites*`, and `/api/flow/teacher/projects/browse` compatibility paths are also served from Module 3. `BrowseProjectsQuerySupport` is `MODULE_OWNED` for project-hall read/query behavior, while second-round project visibility/eligibility checks use the shared `SecondRoundPolicyService`. `BrowseProjectsFavoriteService` is `MODULE_OWNED` for favorite/unfavorite writes and the old apply-all 410 compatibility behavior. BrowseProjects quick apply delegates to Module 4 application ownership.
- The old `/api/module4/student/...` compatibility controller/service/DTO/exception/policy family was retired on 2026-05-02 after the user confirmed it is legacy and no compatibility is required.
- `module4/controller/StudentApplicationController.java`, `module4/service/StudentApplicationService.java`, and `module4/service/StudentSecondRoundApplicationService.java`: Module 4 student application ownership. Public paths still stay under `/api/flow/student/...`: applications list, application summary, submit application, withdraw one/all, interview response, and offer response. Module 4 owns normal student-triggered application transitions and student-side second-round submission rules/application creation for the unchanged `POST /api/flow/student/applications` entry point. Accepted-offer membership side effects still call shared `ApplicationMembershipSupportService`. BrowseProjects quick apply remains a Module 3 page/API surface but delegates application creation to Module 4.
- `module5/controller/TeacherApplicationDecisionController.java`, `module5/controller/DelegatedOfferDecisionController.java`, `module5/controller/TeacherSecondRoundController.java`, `module5/service/TeacherApplicationDecisionService.java`, and `module5/service/TeacherSecondRoundService.java`: Module 5 teacher application ownership for teacher-triggered application state transitions. It owns normal offer/reject decisions through `POST /api/flow/teacher/offers`, teacher-triggered interview invitation/scheduling state writes reused by Module 6's public tool entry points, teacher project-level second-round opening through `POST /api/flow/teacher/projects/{projectCode}/second-round-request`, and teacher direct acceptance of second-round applications. Public paths stay unchanged. The legacy delegated-offer compatibility path `POST /api/flow/student/delegated/offers` now lives in the Module 5 controller package and reuses the same decision service. Teacher application list aggregation (`GET /api/flow/teacher/dashboard`) is still a shared/Module 2 dashboard facade because Module 2 welcome, Module 5 applications page, and Module 6 candidate/interview pages all consume it.
- `BrowseProjects` is the active project-hall feature family. Keep browse/search/filter/sort/pagination, quick-apply, and favorite/unfavorite split into separate role-specific controllers/services with shared helpers only where they are truly reusable. Do not merge student/teacher/admin behavior into one branchy service. Project detail/Q&A stays outside BrowseProjects in the flow/detail path, though BrowseProjects pages may navigate to those existing detail routes.
- `module6/controller/` and `module6/service/`: Module 6 teacher application secondary tools/page ownership for publish-project, interview scheduling page entry points, and candidate resume/profile page route targets. Public paths still stay under `/api/flow/...`: `POST /teacher/projects`, `POST /teacher/schedule`, and the compatible single invite path `POST /teacher/applications/{applicationId}/interview`. `TeacherProjectPublishService` is `MODULE_OWNED` for publish-project writes; interview invitation/scheduling delegates to Module 5 because those are teacher-triggered normal application state transitions.
- `module7/controller/` and `module7/service/`: Module 7 display ownership only: Past Showcase, student/teacher project detail, and project Q&A. Public paths stay unchanged. It owns `/api/flow/showcase` dashboard/like/unlike behavior and student/teacher project-detail Q&A entry points. Supplementary Round / second-round behavior was moved out of Module 7 on 2026-05-06: student-side submission belongs to Module 4, teacher-side opening/direct acceptance belongs to Module 5, admin global initialization belongs to Module 9, and reusable eligibility/vacancy checks live in shared `SecondRoundPolicyService`. The old teacher role-assignment endpoint and teacher delegated-reviewer setter endpoint were retired on 2026-05-03 after the user confirmed they should be deleted.
- `module8/controller/` and `module8/service/`: Module 8 ownership for Workspace only. Public paths still stay under `/api/flow/...`. Workspace backend entry points are split into student and teacher controllers, while services are split by Workspace business area: student/teacher reads, outcome poster/summary/publication, optional evaluation, accepted-member termination, and small Workspace support services for access, closure state, file storage, and DTO mapping. Teacher `Publish` / `Keep Private` is the Workspace completion point and sets project/closure completion; evaluation is no longer a completion gate. Workspace still calls the TRUE_SHARED `ApplicationMembershipSupportService` for accepted-member termination approval side effects such as `ProjectMember` count sync. Admin second-round initialization and admin Project Q&A hide-only management are external/admin-owned behavior, not Module 8 ownership.
- `WebMvcConfig.java`: JWT interceptor and `/uploads/**` static resource mapping.
- Avatar uploads use the backend `uploads/avatars/` root with role subfolders: `students/` and `teachers/`. The database stores the resulting `/uploads/avatars/{students|teachers}/...` URL string in `Student.avatarUrl` or `Teacher.avatarUrl`.
- Database structure is entity-led with H2 `ddl-auto=update`. The local H2 database files are generated under `backend/data/appdb.*`, ignored by Git, and the tracked `backend/data/.gitkeep` only preserves the directory. `ProjectClosure` currently owns the single shared Workspace outcome poster and 300-character summary; the old `ProjectArtifact` final-work/generic-upload model has been retired.
- Admin second-round settings are stored in `SYSTEM_POLICY_SETTINGS`; the admin route and global second-round initialization state mutation are Module 9-owned. Module 8 Workspace reads the resulting `policy.secondRoundEnabled` state; it does not own or initialize that policy.
- `shared/service/ApplicationMembershipSupportService.java` is a shared support service for membership side effects that cross normal offers, second-round direct acceptance, Workspace membership visibility, and admin cleanup. It owns `ProjectMember` create/update, rejecting other applications after acceptance, and `Project.currentMembers` sync; it is `TRUE_SHARED`, not a module feature surface.
- `shared/service/ApplicationPhaseResolver.java` is a shared display-phase resolver that maps coarse `ApplicationStatus` plus interview fields to `ApplicationPhase` (`SUBMITTED`, `INTERVIEW_INVITED`, `INTERVIEW_CONFIRMED`, `INTERVIEW_DECLINED`, `OFFER_SENT`, terminal phases). The database status enum remains coarse; do not add detailed DB statuses as part of module splits without a separate approved state-model migration.

## Frontend Map

Student side:

- `frontend/cpt202-frontend/src/views/module2/student/`: Module 2 student dashboard shell, home overview, and profile page.
- `frontend/cpt202-frontend/src/views/module3/student/`: Module 3 student search-hall and favorites route targets.
- `frontend/cpt202-frontend/src/views/module4/student/`: Module 4 student normal-application route targets: `StudentTrackerView.vue` and `StudentOfferView.vue`. Public routes stay `/student/tracker` and `/student/offer`.
- `frontend/cpt202-frontend/src/views/module8/student/StudentWorkspaceView.vue`: Module 8 student Workspace route target.
- `frontend/cpt202-frontend/src/views/module7/shared/StudentProjectDetailView.vue`: Module 7 shared project detail/Q&A route target used by student and teacher project-detail routes.
- `frontend/cpt202-frontend/src/views/module7/shared/SharedShowcaseView.vue`: Module 7 shared Past Showcase route target used by student and teacher showcase routes.
- student composables under `frontend/cpt202-frontend/src/composables/`.
- `frontend/cpt202-frontend/src/views/module1/`: Module 1 frontend entry area for login, registration, password recovery dialog, and auth API helpers.

Teacher side:

- `frontend/cpt202-frontend/src/views/module2/teacher/`: Module 2 teacher dashboard shell, welcome overview, and profile page.
- `frontend/cpt202-frontend/src/views/module3/teacher/`: Module 3 teacher BrowseProjects route target.
- `frontend/cpt202-frontend/src/views/module5/teacher/TeacherApplicationsView.vue`: Module 5 teacher main applications route target. Public route stays `/teacher/applications`.
- `frontend/cpt202-frontend/src/views/module6/teacher/`: Module 6 teacher application secondary tool route targets for publish project, interview scheduling, and candidate profile/resume review. Public frontend routes stay under `/teacher/applications/...`.
- `frontend/cpt202-frontend/src/views/module8/teacher/`: Module 8 teacher Workspace route targets.
- `frontend/cpt202-frontend/src/views/module7/shared/`: Module 7 shared project detail/Q&A and Past Showcase route targets used by teacher routes.
- newer non-Module-2 teacher pages live under `frontend/cpt202-frontend/src/views/teacher/`.
- some older teacher files still exist under `frontend/cpt202-frontend/src/views/`; verify router usage before editing.

Showcase:

- `frontend/cpt202-frontend/src/views/module7/shared/SharedShowcaseView.vue` is the current route target for student and teacher showcase pages. Student and teacher accounts may like showcase projects; admin has no UI for this and direct API calls should remain rejected.

Admin side:

- `frontend/cpt202-frontend/src/views/module9/admin/`: Module 9 admin shell and routed admin pages for overview, accounts, second-round, blind recruiting, project Q&A hide-only management, recommendation, and operation logs. The old admin Special Requests page was retired on 2026-05-03, and standalone Settings pages/routes were retired on 2026-05-05. The admin-only API composable `useAdminDashboard.js` lives beside these pages. Public frontend routes stay under `/admin/...`.
- The frontend is English-only as of 2026-05-05. Standalone student/teacher/admin Settings routes are removed; backend/store `preferredLanguage` compatibility remains but no active UI exposes a language switch.

## Stable Cautions

- Do not move `frontend/cpt202-frontend/website_template/student_web/*.css` or `image.png` until imports are migrated and frontend build passes.
- Do not commit `backend/data/appdb.*` or `backend/uploads/` runtime data. Deleting local generated DB/upload data can reset demos, so only clean them when the user explicitly approves the exact target.
- Root `database.md` and `database_schema.md` are historical references. For current database behavior, read `ai_memory/database_structure_current.md` and active entities.
- `CURRENT_TASK.md` is stale for Student Dashboard Decoupling. Verify current code instead.
- `_archive_candidates/2026-04-28-safe-pass/` was removed on 2026-05-01. Do not reference it in new plans; use active code, `workflow/`, `project_introduction_for_teammates/`, `ai_memory/`, or root `新版PBI/` when explicitly discussing preserved PBI/reference material.

## Verification Commands

Frontend:

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

Backend:

```powershell
cd backend
mvn -DskipTests compile
```

If `mvnw.cmd` fails in PowerShell, use the locally cached Maven wrapper distribution if available.
