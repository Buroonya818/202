# Workspace Redesign Phase 3 Handoff

Date: 2026-04-29

This file is a continuation handoff for the next implementation agent. It exists because the previous chat context became too long.

## User Instructions

Do not modify these files unless the user explicitly removes the restriction:

- `frontend/cpt202-frontend/src/components/ProfileCompletionDialog.vue`
- `frontend/cpt202-frontend/src/views/teacher/TeacherProfileView.vue`
- `frontend/cpt202-frontend/src/views/teacher/TeacherInterviewView.vue`
- `ai_memory/short_term.md`

If the normal workflow would require updating `ai_memory/short_term.md`, report that it was intentionally not changed because of the user restriction.

The root `vue/` folder is reference-only. Do not add routes to files under root `vue/`. Active Vue route targets must be under:

- `frontend/cpt202-frontend/src/views/...`

## Product Decisions To Preserve

The Workspace completion boundary includes both closure and evaluation:

- Teacher does not directly mark a project completed from Project Closure.
- Teacher finalization means: lock closure prerequisites and open the evaluation stage.
- `closureStatus` values are:
  - `OPEN`
  - `EVALUATION_OPEN`
  - `COMPLETED`
- A project becomes completed only after:
  - no pending exits remain
  - a final work artifact exists
  - a final poster artifact exists, or the teacher explicitly chooses not to publish a poster
  - the teacher has opened the evaluation stage
  - every active student has submitted required project evaluation:
    - teacher rating
    - written review
  - teacher has submitted required advice/evaluation for every active member
- Optional closure surveys remain optional.
- No member-to-member peer-review matrix in this MVP.
- Teacher Workspace home stays project-card based and simple:
  - project name
  - member count
  - light status/watermark only
  - no heavy member table on the first screen

## Current State

The previous agent already started Phase 3 implementation. The repository is dirty. Do not revert unrelated dirty files.

Backend files already added:

- `backend/src/main/java/com/cpt202/backend/enums/ProjectArtifactType.java`
- `backend/src/main/java/com/cpt202/backend/enums/ProjectArtifactStatus.java`
- `backend/src/main/java/com/cpt202/backend/enums/ProjectClosureStatus.java`
- `backend/src/main/java/com/cpt202/backend/entity/ProjectArtifact.java`
- `backend/src/main/java/com/cpt202/backend/entity/ProjectClosure.java`
- `backend/src/main/java/com/cpt202/backend/repository/ProjectArtifactRepository.java`
- `backend/src/main/java/com/cpt202/backend/repository/ProjectClosureRepository.java`
- `backend/src/main/java/com/cpt202/backend/repository/EvaluationRepository.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/WorkspaceArtifactResponse.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/WorkspaceEvaluationResponse.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/WorkspaceClosureResponse.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/TeacherWorkspaceProjectResponse.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/PosterPublicationRequest.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/ClosureSurveyRequest.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/StudentProjectEvaluationRequest.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/TeacherProjectEvaluationRequest.java`

Backend files already modified:

- `backend/src/main/java/com/cpt202/backend/dto/flow/StudentWorkspaceResponse.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/TeacherWorkspaceResponse.java`
- `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`
- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`

Important: `SelectionFlowService.java` is mid-edit and likely does not compile yet. Imports were added, but repository fields, constructor wiring, and method implementations are not finished.

## Backend Controller Contract Already Added

`SelectionFlowController.java` already expects these service methods:

- `uploadStudentWorkspaceArtifact(Long accountId, String projectCode, ProjectArtifactType artifactType, MultipartFile file, HttpServletRequest request)`
- `submitStudentProjectEvaluation(Long accountId, String projectCode, StudentProjectEvaluationRequest body, HttpServletRequest request)`
- `getTeacherWorkspaceProject(Long accountId, String projectCode)`
- `uploadTeacherWorkspaceArtifact(Long accountId, String projectCode, ProjectArtifactType artifactType, MultipartFile file, HttpServletRequest request)`
- `selectFinalWorkspaceArtifact(Long accountId, String projectCode, Long artifactId, HttpServletRequest request)`
- `decideWorkspacePosterPublication(Long accountId, String projectCode, PosterPublicationRequest body, HttpServletRequest request)`
- `saveWorkspaceClosureSurvey(Long accountId, String projectCode, ClosureSurveyRequest body, HttpServletRequest request)`
- `openWorkspaceEvaluationStage(Long accountId, String projectCode, HttpServletRequest request)`
- `submitTeacherProjectEvaluation(Long accountId, String projectCode, Long memberId, TeacherProjectEvaluationRequest body, HttpServletRequest request)`

## Backend Implementation Tasks

First finish `SelectionFlowService.java`.

Add fields:

```java
private final EvaluationRepository evaluationRepository;
private final ProjectArtifactRepository projectArtifactRepository;
private final ProjectClosureRepository projectClosureRepository;
```

Add these repositories to the constructor parameters and assignments.

Then implement the controller-called methods listed above.

Suggested behavior:

- Uploads:
  - Save files under `uploads/workspace/{projectCode}/...`.
  - Return a web URL under `/uploads/workspace/...`.
  - Use the existing upload style from `AccountService` as a reference.
  - Block artifact upload if closure is `EVALUATION_OPEN` or `COMPLETED`.
  - Student upload requires membership in that project.
  - Teacher upload requires owning the project.
- Closure helper:
  - Find `ProjectClosure` by project code or create one with `OPEN`.
  - Do not create a duplicate closure per project.
- Final artifact selection:
  - Artifact must belong to the project.
  - If type is `WORK`, set `finalWorkArtifact`.
  - If type is `POSTER`, set `finalPosterArtifact`.
  - Mark the selected artifact `SELECTED`.
  - Reset same-type previously selected artifacts to `CANDIDATE`.
- Poster publication:
  - `publish=true` requires a final poster.
  - If publishing, set closure `posterPublished=true`, project `posterUrl=finalPoster.fileUrl`, and final poster status `PUBLISHED`.
  - If not publishing, set closure `posterPublishDecision=false` and `posterPublished=false`.
- Open evaluation stage:
  - Require no `PENDING_TERMINATION` members.
  - Require final work.
  - Require final poster or explicit no-publish decision.
  - Set closure status to `EVALUATION_OPEN`.
  - Set `evaluationOpenedAt` if that field exists in the entity; otherwise use the available closure timestamp fields.
  - Do not mark completed here.
- Student evaluation:
  - Project must be in `EVALUATION_OPEN`.
  - Current student must be an active member of the project.
  - Required: teacher rating and written review.
  - Optional survey fields can be stored if DTO/entity supports them.
  - Set `Evaluation.isStudentEvaluated=true`.
  - Call a completion helper afterward.
- Teacher member evaluation:
  - Teacher must own the project.
  - Member must belong to the project.
  - Project must be in `EVALUATION_OPEN`.
  - Required: teacher advice.
  - Set `Evaluation.isTeacherEvaluated=true`.
  - Call a completion helper afterward.
- Completion helper:
  - For every active member in the project, there must be an `Evaluation` row with:
    - `isStudentEvaluated=true`
    - `isTeacherEvaluated=true`
  - Then set closure status to `COMPLETED`, set finalized timestamp/by account, set project status to `COMPLETED`, and set `Project.finalOutcomePdf` from final work file URL.

Use existing `Result.success(...)` and `IllegalArgumentException` patterns from `SelectionFlowService`.

## Backend DTO Mapping Tasks

Review the currently added DTOs and entities before coding because exact field names may differ.

Add mapping helpers in `SelectionFlowService`:

- `toWorkspaceArtifactResponse(ProjectArtifact artifact)`
- `toWorkspaceClosureResponse(ProjectClosure closure)`
- `toWorkspaceEvaluationResponse(ProjectMember member)`
- Project-level teacher response mapper for `TeacherWorkspaceProjectResponse`

Update existing workspace card mappers:

- Student workspace cards should include:
  - teacher info
  - project status
  - closure response
  - evaluation response
  - artifact lists if DTO supports them
- Teacher workspace response should include:
  - `projects`
  - summary counts: project count, evaluation-open count, completed-project count
  - existing active member cards remain backward-compatible

## Frontend Implementation Tasks

Only edit active frontend files under `frontend/cpt202-frontend/src/...`.

Suggested active frontend changes:

- `frontend/cpt202-frontend/src/router/index.js`
  - Add teacher child route:
    - `workspace/projects/:projectCode`
    - component: active `src/views/TeacherWorkspaceProjectView.vue`
  - Do not route to root `vue/`.
- `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue`
  - Redesign home as simple project cards using `workspace.projects`.
  - `Manage Project` navigates to `/teacher/workspace/projects/{projectCode}`.
  - Keep existing member/pending-exit behavior only if still needed for backward compatibility, but first screen should be project-level.
- Add:
  - `frontend/cpt202-frontend/src/views/TeacherWorkspaceProjectView.vue`
  - Tabs:
    - `Team Members`
    - `Project Closure`
  - Preserve member cards and pending termination decision UI.
  - Add artifact upload, final selection, poster publication decision, closure survey, open evaluation, and teacher member evaluation.
- `frontend/cpt202-frontend/src/views/StudentWorkspaceView.vue`
  - Single page; no second-level student route.
  - Show light status bar:
    - Project
    - Submission
    - Poster
    - Exit
  - Show teacher info, artifact upload, exit section, and evaluation section when `closureStatus=EVALUATION_OPEN`.
  - Use real APIs; remove mock/TODO evaluation behavior.

## Existing Relevant Code To Inspect

Backend:

- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
  - Current workspace service methods are near the existing `getStudentWorkspace` and `getTeacherWorkspace`.
  - Mapping helpers are near the lower half of the file.
  - Termination logic is already implemented and should be preserved.
- `backend/src/main/java/com/cpt202/backend/service/AccountService.java`
  - Existing file upload pattern.
- `backend/src/main/java/com/cpt202/backend/config/WebMvcConfig.java`
  - `/uploads/**` static resource mapping.

Frontend:

- `frontend/cpt202-frontend/src/router/index.js`
- `frontend/cpt202-frontend/src/views/StudentWorkspaceView.vue`
- `frontend/cpt202-frontend/src/views/TeacherWorkspaceView.vue`
- `frontend/cpt202-frontend/src/api` or local axios usage in existing views, depending on current app pattern.

## Verification

After implementation:

Backend compile:

```powershell
cd backend
mvn -DskipTests compile
```

If standard Maven is unavailable, use the locally cached Maven command that has worked previously:

```powershell
& "C:\Users\Administrator\.m2\wrapper\dists\apache-maven-3.9.12\59fe215c0ad6947fea90184bf7add084544567b927287592651fda3782e0e798\bin\mvn.cmd" -DskipTests compile
```

Frontend build:

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

Do not start or modify the default H2 database unless needed. Prior sessions observed local runtime DB files can become dirty.

## Final Report Expectations

The next agent should report:

- Files changed.
- Verification commands run and results.
- That the four protected files were not modified.
- That `ai_memory/short_term.md` was intentionally not updated because the user requested it.
- Any backend/frontend behavior that remains out of scope or unverified.
