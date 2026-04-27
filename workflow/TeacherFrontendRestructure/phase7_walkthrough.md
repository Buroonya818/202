# Phase 7 Walkthrough - TeacherFrontendRestructure

## Purpose

This phase is a handoff-style explanation of:

- what was changed in this restructuring pass
- why the pages are now organized this way
- what the current page-jump logic is

This document is intentionally more explanatory than Phase 3 / Phase 4 / Phase 5 / Phase 6.

## 1. What was changed

## 1.1 Teacher-side navigation was split into stable first-level entries

The teacher shell now treats these as the main first-level pages:

- `/teacher/dashboard`
- `/teacher/applications`
- `/teacher/browse-projects`
- `/teacher/showcase`
- `/teacher/workspace`
- `/teacher/profile`
- `/teacher/settings`

This means the old mixed behavior where teacher project-processing logic was split across multiple unrelated teacher pages has been reduced.

The sidebar implementation now lives in:

- `frontend/cpt202-frontend/src/views/teacher/TeacherDashboard.vue`

## 1.2 Applications became the teacher processing home

The Applications page is now the teacher-side control center for:

- project-focused application filtering
- candidate processing list
- second-round request controls
- reviewer delegation
- grouped offer / reject actions

This was done in:

- `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`

This page also absorbs the old "Project Hall status / second-round control" responsibility that previously belonged to the legacy `/teacher/projects` path.

## 1.3 Publish / Interview / Candidate Profile were split into secondary pages

Instead of embedding every operation in one oversized page, the teacher flow now breaks out into:

- Publish Project page
- Interview page
- Candidate Profile page

Files:

- `frontend/cpt202-frontend/src/views/teacher/TeacherPublishProjectView.vue`
- `frontend/cpt202-frontend/src/views/teacher/TeacherInterviewView.vue`
- `frontend/cpt202-frontend/src/views/teacher/TeacherCandidateProfileView.vue`

This makes the jump chain more explicit:

- Applications decides what to operate on
- secondary pages execute the focused task
- return path comes back into Applications context

## 1.4 Legacy `/teacher/projects` no longer opens the old page

This is one of the key compatibility rules now enforced in router:

- old `/teacher/projects` remains present as a route entry
- but it no longer renders the old page
- it redirects to `/teacher/applications`
- query parameters are preserved

That means old links can still work, but they now land in the new Applications-based teacher processing flow.

This is implemented in:

- `frontend/cpt202-frontend/src/router/index.js`

## 1.5 Teacher Browse Projects was rebuilt to match the student hall pattern

This was the major correction after your feedback.

The teacher Browse Projects page is no longer a separate minimalist card page. It now:

- reuses the student hall layout pattern
- reuses the same project-fetching composable structure
- keeps search / department / tag filtering
- removes student-only actions
- enters teacher detail flow instead of student application flow

File:

- `frontend/cpt202-frontend/src/views/teacher/TeacherBrowseProjectsView.vue`

Important implementation detail:

- it uses `useStudentProjects('/flow/teacher/projects/browse')`
- it reuses `website_template/student_web/browse-projects.css`

What was intentionally removed from the teacher version:

- favorites
- apply dialog
- apply button
- student application quota text
- profile-completion gating

## 1.6 Profile and Settings were split

Teacher Profile is now separated from Teacher Settings.

Files:

- `frontend/cpt202-frontend/src/views/teacher/TeacherProfileView.vue`
- `frontend/cpt202-frontend/src/views/TeacherSettingsView.vue`

This avoids continuing to overload Settings with profile-editing responsibilities.

## 1.7 Candidate page now keeps the required PDF behavior and action order

The teacher candidate page now:

- embeds resume preview inside the page
- shows the required fallback message when there is no PDF:
  - `没有查找到学生的简历`
- keeps the required button order:
  - `Interview`
  - `Reject`
  - `Offer`

This is implemented in:

- `frontend/cpt202-frontend/src/views/teacher/TeacherCandidateProfileView.vue`

## 1.8 Project detail QV was split by role

The shared project detail page is still reused by both student and teacher routes, but the QV behavior now depends on identity:

- student:
  - can ask
  - cannot answer
- teacher:
  - can answer
  - cannot ask

File:

- `frontend/cpt202-frontend/src/views/StudentProjectDetailView.vue`

This means the route is shared, but the page behavior is no longer shared blindly.

## 1.9 Minimal backend was added only where frontend could not close the loop

Allowed minimal backend was used in exactly two places:

### Browse Projects teacher-readable endpoint

- `GET /api/flow/teacher/projects/browse`

### Teacher QV answer endpoint

- `POST /api/flow/teacher/projects/{projectCode}/questions/{questionId}/answer`

Files:

- `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`
- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/AnswerProjectQuestionRequest.java`

No schema / migration / enum changes were introduced.

## 2. Current page jump logic

## 2.1 Teacher first-level navigation

From the teacher sidebar:

- `Applications` -> `/teacher/applications`
- `Browse Projects` -> `/teacher/browse-projects`
- `Past Showcase` -> `/teacher/showcase`
- `Workspace` -> `/teacher/workspace`
- `Profile` -> `/teacher/profile`
- `Settings` -> `/teacher/settings`

This is the current top-level teacher navigation model.

## 2.2 Legacy teacher projects path

### Old entry

- `/teacher/projects`

### Current behavior

- immediately redirects to `/teacher/applications`

### Query behavior

- if old links include query such as `projectCode`, that query is preserved

Example:

- `/teacher/projects?projectCode=PRJ001`
- becomes `/teacher/applications?projectCode=PRJ001`

This is how old links still land on the new Applications-centered teacher flow.

## 2.3 Applications page internal routing

Inside `TeacherApplicationsView.vue`:

### Publish Project

- `Publish Project` button
- pushes to:
  - `/teacher/applications/publish`

### Interview from selected rows

- `Interview` button on Applications
- requires selected rows
- pushes to:
  - `/teacher/applications/interview`

Query parameters passed:

- `applicationIds`
- `projectCode` when there is an active project filter

So the interview page knows which candidates it is scheduling for and which project context it should return to.

### Candidate Profile

- candidate row click / profile action
- pushes to:
  - `/teacher/applications/candidates/:applicationId`

Query parameters passed:

- `projectCode` when available

That keeps the return path anchored to the currently active project context in Applications.

### Project filter chips

- clicking `All Applications`
  - navigates to `/teacher/applications`
- clicking a project chip
  - navigates to `/teacher/applications?projectCode=...`

This makes the project filter URL-driven instead of being local-only UI state.

### View Project Detail

- when a project is active
- `View Project Detail`
- pushes to:
  - `/teacher/projects/:projectCode`

That route renders the shared project detail page in teacher mode.

## 2.4 Publish Project page routing

File:

- `TeacherPublishProjectView.vue`

### Enter path

- from Applications:
  - `/teacher/applications/publish`

### Back behavior

- `Back to Applications`
  - pushes to `/teacher/applications`

### Submit success behavior

- after successful publish
  - pushes to `/teacher/applications?projectCode=<newProjectCode>`

This means publish success returns directly to the newly created project context inside Applications.

## 2.5 Candidate Profile page routing

File:

- `TeacherCandidateProfileView.vue`

### Enter path

- `/teacher/applications/candidates/:applicationId`

### Back behavior

- `Back`
- `Back to Applications`
- both push to:
  - `/teacher/applications`
  - with `projectCode` query preserved when present

### Interview action

- `Interview`
- pushes to:
  - `/teacher/applications/interview`

Query parameters passed:

- `applicationId`
- `projectCode` when available
- `returnTarget=candidate`

This flag tells the Interview page that after scheduling it should return to the candidate page instead of Applications.

### Reject / Offer action

- stays on the candidate page
- sends grouped-offer API payload for that single application
- then refreshes current candidate data

So:

- `Interview` changes page
- `Reject` and `Offer` stay in place

## 2.6 Interview page routing

File:

- `TeacherInterviewView.vue`

### Enter path from Applications

- `/teacher/applications/interview?applicationIds=1,2,3&projectCode=PRJ001`

### Enter path from Candidate page

- `/teacher/applications/interview?applicationId=1&projectCode=PRJ001&returnTarget=candidate`

### Target parsing behavior

The page accepts both:

- `applicationIds`
- `applicationId`

and merges them into the target application list.

### Back behavior

- if `returnTarget=candidate` and there is exactly one target application
  - go back to:
    - `/teacher/applications/candidates/:applicationId`
    - preserving `projectCode`

- otherwise
  - go back to:
    - `/teacher/applications`
    - preserving `projectCode`

### Submit success behavior

- after successful scheduling
  - calls the same `goBack()`

So the Interview page has a context-aware return path instead of a hardcoded single destination.

## 2.7 Browse Projects page routing

File:

- `TeacherBrowseProjectsView.vue`

### Enter path

- `/teacher/browse-projects`

### Detail behavior

- clicking `View Details & Answer Q&A`
  - writes a lightweight project cache into session
  - pushes to:
    - `/teacher/projects/:projectCode`

### Why cache is used

The cache is only used for immediate render convenience.
The detail page still performs the real project-detail fetch, so partial browse-card data does not become the final source of truth.

## 2.8 Shared project detail routing

File:

- `StudentProjectDetailView.vue`

### Student entry

- `/student/projects/:projectCode`

### Teacher entry

- `/teacher/projects/:projectCode`

### QV behavior

- student route enters ask-only behavior
- teacher route enters answer-only behavior

### Back behavior

- if teacher mode:
  - fallback back target is `/teacher/browse-projects`
- if student mode:
  - fallback back target is `/student/hall`

This makes the shared page safe to use from both portals without reintroducing student-only operations into the teacher path.

## 2.9 Profile / Settings routing

### Profile

- sidebar entry -> `/teacher/profile`

### Settings

- sidebar entry -> `/teacher/settings`

These are now separate destinations and no longer share one overloaded page.

## 3. Important invariants after this refactor

- The effective router file is:
  - `frontend/cpt202-frontend/src/router/index.js`
- Old `/teacher/projects` must never reopen the old teacher project page
- Teacher Browse Projects should stay aligned with the student hall layout pattern unless product requirements explicitly diverge
- Candidate action order must remain:
  - `Interview`
  - `Reject`
  - `Offer`
- Missing resume fallback text must remain:
  - `没有查找到学生的简历`
- Teacher QV stays answer-only
- Student QV stays ask-only

## 4. Relationship with earlier phases

- Phase 3 records the implementation changes
- Phase 4 records the minimal validation that was actually executed
- Phase 5 / Phase 6 record integration checks and residual risks
- Phase 7 explains the final architecture and the page-jump model in a developer-handoff format
