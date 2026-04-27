# Phase 3 Code Changes - TeacherFrontendRestructure

## Final scope implemented in this pass

- Teacher-side navigation restructure
- Applications main page restructure
- Publish Project / Interview / Candidate Profile secondary pages
- Legacy `/teacher/projects` redirect to `/teacher/applications`
- Profile / Settings split
- Candidate PDF embedded preview
- Teacher/student QV role split on project detail
- Teacher Browse Projects rebuilt to reuse the student hall layout pattern

## Frontend updates

### Routing and teacher shell

- `frontend/cpt202-frontend/src/router/index.js`
  - Added teacher secondary routes:
    - `/teacher/applications/publish`
    - `/teacher/applications/interview`
    - `/teacher/applications/candidates/:applicationId`
    - `/teacher/browse-projects`
    - `/teacher/profile`
  - Kept legacy `/teacher/projects`
  - Redirected legacy `/teacher/projects` to `/teacher/applications` and preserved query parameters
  - Kept `/teacher/projects/:projectCode` mapped to the shared project-detail page

- `frontend/cpt202-frontend/src/views/teacher/TeacherDashboard.vue`
  - Sidebar now exposes:
    - Applications
    - Browse Projects
    - Past Showcase
    - Workspace
    - Profile
    - Settings

### Applications / secondary pages

- `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`
  - Reduced to the teacher application-management home
  - Keeps project selection, application lists, second-round controls, and reviewer delegation in the Applications area

- Added teacher secondary views:
  - `frontend/cpt202-frontend/src/views/teacher/TeacherPublishProjectView.vue`
  - `frontend/cpt202-frontend/src/views/teacher/TeacherInterviewView.vue`
  - `frontend/cpt202-frontend/src/views/teacher/TeacherCandidateProfileView.vue`
  - `frontend/cpt202-frontend/src/views/teacher/TeacherProfileView.vue`

- `frontend/cpt202-frontend/src/views/TeacherSettingsView.vue`
  - Left as the settings-only page after the Profile split

### Teacher Browse Projects

- `frontend/cpt202-frontend/src/views/teacher/TeacherBrowseProjectsView.vue`
  - Rebuilt to reuse the student hall interaction pattern instead of the temporary simplified card page
  - Reuses the existing student-project composable:
    - `useStudentProjects('/flow/teacher/projects/browse')`
  - Reuses the student hall stylesheet:
    - `website_template/student_web/browse-projects.css`
  - Removes student-only actions:
    - favorites
    - apply dialog
    - apply button
    - application-slot messaging
    - profile-completion gating
  - Sends teachers to `teacher-project-detail`
  - Stores a lightweight session cache so detail pages can render immediately before the full fetch completes

### Shared project detail / QV split

- `frontend/cpt202-frontend/src/views/StudentProjectDetailView.vue`
  - Kept shared for both student and teacher route entries
  - Student role:
    - can submit new questions only
    - can view existing answers
  - Teacher role:
    - cannot ask questions
    - can answer unanswered student questions inline
    - posts answer through a teacher-only endpoint
  - Keeps poster embedded preview
  - Back navigation now falls back by role:
    - teacher -> `/teacher/browse-projects`
    - student -> `/student/hall`

## Backend updates

### Minimal backend already added for Browse Projects

- `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`
- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
  - Existing minimal teacher-readable browse endpoint retained:
    - `GET /api/flow/teacher/projects/browse`

### Minimal backend added in this pass for teacher QV answers

- Added DTO:
  - `backend/src/main/java/com/cpt202/backend/dto/flow/AnswerProjectQuestionRequest.java`

- Updated controller:
  - `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`
  - Added:
    - `POST /api/flow/teacher/projects/{projectCode}/questions/{questionId}/answer`

- Updated service:
  - `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
  - Added `answerProjectQuestion(...)`
  - Enforces:
    - teacher account required
    - teacher must own the project
    - question must belong to the same project
    - non-blank answer

## Files touched in the final Browse/QV correction

- `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/AnswerProjectQuestionRequest.java`
- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
- `frontend/cpt202-frontend/src/views/StudentProjectDetailView.vue`
- `frontend/cpt202-frontend/src/views/teacher/TeacherBrowseProjectsView.vue`
- `workflow/TeacherFrontendRestructure/phase4_smoke_test.ps1`
