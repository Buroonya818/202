# Phase 2 Tasks - Student Dashboard Decoupling

Last updated: 2026-04-26

Status: waiting for implementation approval

## Objective

Decouple student pages from the oversized `/api/flow/student/dashboard` aggregate API without changing the visible `/student/*` route structure.

## Implementation Principles

1. Keep `/student/dashboard`, `/student/hall`, `/student/tracker`, `/student/favorites`, `/student/offer` routes unchanged.
2. Split data contracts by page responsibility, not by current DTO shape.
3. Keep backend business rules centralized.
4. Migrate incrementally so current pages can keep working during the transition.

## Work Packages

### WP1. Split Backend Read Models

Target:

- extract smaller query methods from `SelectionFlowService.getStudentDashboard(...)`

Planned outputs:

- overview query model
- projects query model
- applications query model
- summary query model
- messages query model
- delegated reviews query model

Acceptance:

- each query can be built independently
- no page needs the full giant response except temporary compatibility paths

### WP2. Add Dedicated Student Endpoints

Target file:

- [SelectionFlowController.java](/D:/01_Workspace/code/CPT202-Group-Work/backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java:39)

Planned endpoints:

- `GET /api/flow/student/overview`
- `GET /api/flow/student/projects`
- `GET /api/flow/student/favorites`
- `GET /api/flow/student/applications`
- `GET /api/flow/student/application-summary`
- `GET /api/flow/student/messages`
- `GET /api/flow/student/delegated-reviews`

Acceptance:

- endpoints expose only data needed by their page
- filters for hall stay on `projects`

### WP3. Introduce New Frontend Composables

Target folder:

- `frontend/cpt202-frontend/src/composables/`

Planned files:

- `useStudentOverview.js`
- `useStudentProjects.js`
- `useStudentApplications.js`
- `useStudentApplicationSummary.js`
- `useStudentMessages.js`
- `useStudentDelegatedReviews.js`

Acceptance:

- new composables do not import `useStudentDashboard`
- each composable owns exactly one data responsibility

### WP4. Migrate Pages One By One

Order:

1. `StudentHomeView.vue`
2. `StudentHallView.vue`
3. `StudentFavoritesView.vue`
4. `StudentTrackerView.vue`
5. `StudentOfferView.vue`

Reason:

- home is easiest and least risky
- hall/favorites share project-card logic
- tracker/offer share application logic

Acceptance:

- each page stops calling the giant dashboard API directly
- page-level refresh only reloads its own required resources

### WP5. Preserve Shared Business Rules In One Place

Must remain centralized on backend:

- current active application selection
- reapply eligibility
- slot counting
- second-round mode
- accepted-offer lock
- teacher visibility rules

Acceptance:

- frontend only renders server-returned state
- no page invents its own application-state rule

### WP6. Add Transitional Compatibility Layer

Transitional behavior:

- keep `useStudentDashboard.js` during migration
- once all student pages are moved, restrict old `/student/dashboard` aggregate usage to home overview only
- then remove or shrink the old endpoint

Acceptance:

- migration can happen in multiple commits without breaking the app

### WP7. Regression Verification

Required smoke scenarios:

1. hall loads without fetching tracker/messages/delegated-review data
2. tracker loads without fetching hall project catalog
3. favorites uses favorite-specific project source
4. offer page reads only application and delegated-review data
5. submit -> withdraw -> reapply flow still works after endpoint split
6. second-round mode remains backend-driven

## Risks

### Risk 1

Duplicating logic while splitting endpoints.

Mitigation:

- extract private backend helper methods before adding controllers

### Risk 2

Hall and tracker drifting on current application state.

Mitigation:

- both must read from backend-generated current-state rules, not recompute locally

### Risk 3

Frontend migration introduces inconsistent loading states.

Mitigation:

- give each composable explicit `loading`, `error`, `refresh`

## Suggested Execution Order

1. Extract backend read helpers from `getStudentDashboard`
2. Add new DTOs and endpoints
3. Build new composables
4. Migrate `StudentHomeView`
5. Migrate `StudentHallView` and `StudentFavoritesView`
6. Migrate `StudentTrackerView` and `StudentOfferView`
7. Run build/compile and smoke tests
8. Retire oversized dashboard dependency

## Approval Question For The Next Implementation Window

Recommended direction:

- keep the current `/student` route shell
- decouple only the data layer first
- do not combine this pass with UI redesign or teacher-side refactor

If approved, the next coding pass should start from this workflow folder.
