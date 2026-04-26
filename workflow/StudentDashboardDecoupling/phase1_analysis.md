# Phase 1 Analysis - Student Dashboard Decoupling

Last updated: 2026-04-26

## Goal

Separate the student hall, favorites, tracker, offer, and home overview so they no longer depend on one oversized dashboard payload for unrelated data.

This workflow is specifically about data coupling, not route nesting.

## What "Mounted Under Dashboard" Actually Means

There are two different layers in the current student side:

1. Route shell coupling
   - `/student/*` routes are mounted under [StudentDashboard.vue](/D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/views/StudentDashboard.vue:1)
   - This file is only the shared layout shell: sidebar, topbar, notification drawer, and `<router-view />`
   - This part is normal and does not itself cause the application-state bug

2. Data coupling
   - multiple student pages import the same composable [useStudentDashboard.js](/D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/composables/useStudentDashboard.js:1)
   - that composable always calls one endpoint: `GET /api/flow/student/dashboard`
   - that endpoint returns one large DTO: [StudentDashboardResponse.java](/D:/01_Workspace/code/CPT202-Group-Work/backend/src/main/java/com/cpt202/backend/dto/flow/StudentDashboardResponse.java:1)
   - so hall, favorites, tracker, offer, and home are all reading different slices from one shared response contract

The real problem is the second one.

## Current Coupling Map

### Frontend Pages Reusing One Composable

- [StudentHomeView.vue](/D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/views/StudentHomeView.vue:95)
  - reads `student`, `projects`, `applications`, `messages`
- [StudentHallView.vue](/D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/views/StudentHallView.vue:157)
  - reads `projects`, `departments`, `tags`, `student.resumeLinks`, `summary`
- [StudentFavoritesView.vue](/D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/views/StudentFavoritesView.vue:122)
  - reads `projects`, `student.resumeLinks`, `summary`
- [StudentTrackerView.vue](/D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/views/StudentTrackerView.vue:136)
  - reads `applications`, `messages`, `summary`
- [StudentOfferView.vue](/D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/views/StudentOfferView.vue:206)
  - reads `applications`, `delegatedReviews`

### Shared Backend Entry

- [SelectionFlowController.java](/D:/01_Workspace/code/CPT202-Group-Work/backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java:39)
  - `GET /api/flow/student/dashboard`

### Shared Backend Aggregation

- [SelectionFlowService.java](/D:/01_Workspace/code/CPT202-Group-Work/backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java:105)
  - loads student
  - loads all student applications
  - computes second-round mode
  - loads all visible projects
  - builds project cards
  - builds application cards
  - builds memberships
  - builds messages
  - builds delegated reviews
  - returns everything in one `StudentDashboardResponse`

## Why This Is Risky

### 1. One mutation refreshes too much unrelated state

After submit, withdraw, interview response, or favorite toggle, pages often call `fetchDashboard()` again.

That means a small action on one page re-derives:

- project card state
- application list
- message timeline
- second-round summary
- favorites projection
- delegated review block

all at once.

### 2. Bugs become hard to localize

When the hall card looks wrong, the root cause may be:

- `projects` mapping
- `applications` sorting
- summary slot counting
- filter logic
- project/application cross-linking

all inside the same response build.

### 3. Hall and tracker are implicitly coupled through backend projection

Hall uses `project.application`.
Tracker uses `applications`.

But both come from the same backend aggregate build. If the aggregate picks the wrong "current application", both pages can drift in confusing ways.

### 4. Payload size and refresh cost are unnecessary

Hall does not need full `applications + messages + delegatedReviews`.
Tracker does not need full hall project catalog.
Offer page does not need departments/tags filter metadata.

### 5. Home overview cannot evolve independently

Right now the "dashboard" endpoint is doing both:

- homepage overview API
- cross-page state API

Those should not be the same thing long-term.

## Bug Relation To The Current Application Problem

This coupling is not the only cause of the current apply/withdraw/reapply bug, but it amplifies it:

- hall button state depends on `project.application`
- tracker state depends on `applications`
- both are built inside the same giant response
- after mutation, pages fully reload the large aggregate again
- if "latest application" selection or state filtering is wrong, the bug appears across multiple pages at once

So decoupling will not magically solve the business rule bug by itself, but it will make the state flow much easier to reason about and test.

## Recommended Target Architecture

Keep route nesting under `/student` as-is.

Decouple the data layer into smaller resource-oriented endpoints and composables:

### Backend Query Boundaries

- `GET /api/flow/student/overview`
  - for home dashboard only
  - student profile summary
  - top messages
  - small featured project slice
  - high-level counters

- `GET /api/flow/student/projects`
  - for hall
  - filter params: keyword, department, tag, teacherName, quota
  - returns project list plus hall filter metadata

- `GET /api/flow/student/favorites`
  - for favorites page
  - either a dedicated endpoint or `projects?favoritedOnly=true`

- `GET /api/flow/student/applications`
  - for tracker and offer
  - returns only student application records

- `GET /api/flow/student/application-summary`
  - counts, slot usage, second-round mode, accepted-offer lock

- `GET /api/flow/student/messages`
  - recent updates / timeline

- `GET /api/flow/student/delegated-reviews`
  - delegated review block for offer page

### Frontend Composables

- `useStudentOverview`
- `useStudentProjects`
- `useStudentApplications`
- `useStudentApplicationSummary`
- `useStudentMessages`
- `useStudentDelegatedReviews`

Keep `useStudentDashboard` only as a temporary compatibility layer, then retire it.

## Compatibility Strategy

Use incremental migration, not a big bang rewrite.

### Transitional Rule

- Phase A: add new endpoints and composables
- Phase B: move pages one by one
- Phase C: keep old `/student/dashboard` only for home page or fallback
- Phase D: remove the oversized shared contract after smoke tests pass

## Constraints To Respect

- do not break current `/student` route structure unless there is a separate UX reason
- do not change teacher-side flow in this decoupling pass unless required by shared service extraction
- keep backend second-round mode as the single source of truth
- do not let frontend recompute business rules differently across pages

## Files Most Relevant To The Next Phase

- [StudentDashboard.vue](/D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/views/StudentDashboard.vue:1)
- [useStudentDashboard.js](/D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/composables/useStudentDashboard.js:1)
- [StudentHomeView.vue](/D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/views/StudentHomeView.vue:95)
- [StudentHallView.vue](/D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/views/StudentHallView.vue:157)
- [StudentFavoritesView.vue](/D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/views/StudentFavoritesView.vue:122)
- [StudentTrackerView.vue](/D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/views/StudentTrackerView.vue:136)
- [StudentOfferView.vue](/D:/01_Workspace/code/CPT202-Group-Work/frontend/cpt202-frontend/src/views/StudentOfferView.vue:206)
- [SelectionFlowController.java](/D:/01_Workspace/code/CPT202-Group-Work/backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java:39)
- [SelectionFlowService.java](/D:/01_Workspace/code/CPT202-Group-Work/backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java:105)
- [StudentDashboardResponse.java](/D:/01_Workspace/code/CPT202-Group-Work/backend/src/main/java/com/cpt202/backend/dto/flow/StudentDashboardResponse.java:1)
