# Phase 5 / Phase 6 Integration and Inspection - TeacherFrontendRestructure

## Phase 5 Integration check

## Checked areas

### 1. Teacher sidebar routing

- `TeacherDashboard.vue` still exposes:
  - Applications
  - Browse Projects
  - Past Showcase
  - Workspace
  - Profile
  - Settings
- Smoke assertions passed for all required navigation entries

### 2. Legacy `/teacher/projects` redirect

- `frontend/cpt202-frontend/src/router/index.js`
  - Legacy route still exists
  - Redirect target remains `/teacher/applications`
  - Query parameters are preserved

### 3. Applications and project focus

- Existing Applications route structure remains intact
- The legacy redirect still supports forwarding query parameters, including `projectCode`, into the Applications view
- No regression was introduced in the teacher secondary pages under `/teacher/applications/*`

### 4. Browse Projects to detail flow

- Teacher Browse Projects now uses the teacher-readable browse endpoint:
  - `/api/flow/teacher/projects/browse`
- Teacher Browse Projects now follows the student hall layout pattern instead of the temporary simplified card list
- Project cards navigate to `teacher-project-detail`
- A lightweight session cache is written before navigation, while the detail page still fetches the full project detail so partial card data does not become the final render

### 5. Candidate page pathing

- Candidate page route remains:
  - `/teacher/applications/candidates/:applicationId`
- Candidate action order remains:
  - `Interview`
  - `Reject`
  - `Offer`
- Candidate page still keeps embedded PDF preview and missing-resume fallback text

### 6. QV student/teacher role split

- Student detail behavior:
  - asks questions through `POST /api/flow/student/projects/{projectCode}/questions`
  - cannot answer

- Teacher detail behavior:
  - answers questions through `POST /api/flow/teacher/projects/{projectCode}/questions/{questionId}/answer`
  - cannot ask

- Shared detail page refreshes the QV list after either submission path

## Phase 6 Residual inspection

## Residual risks

- No browser-driven manual click-through was executed against a live frontend/backend pair, so integration confidence is based on code-path inspection plus build/compile/smoke results rather than DOM-level interaction replay
- Shared teacher project detail still reads project metadata through the existing `/api/flow/student/projects/{projectCode}` detail endpoint; this is acceptable for current scope, but if teacher-only detail fields or permissions diverge later, a dedicated teacher detail read endpoint will be cleaner
- Teacher QV answer submission currently behaves as last-write-wins for the same question; there is no edit lock or revision history
- Frontend build still emits a large bundle warning from Vite; this is pre-existing/performance-related and not a functional blocker for this task

## TODO_CONFIRM

- None unresolved in this pass

## TODO_SCOPE

- If teacher-specific project-detail fields, permissions, or analytics are needed later, split the shared detail read path instead of continuing to reuse the student detail endpoint
- If QV needs stronger moderation or auditability later, add edit history / overwrite policy rather than relying on the minimal answer endpoint introduced here
