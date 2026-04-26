# Current Task

Last updated: 2026-04-26

This is the primary live handoff file for sequential agent work.

## Task

- Name: Student dashboard decoupling plan
- Owner: Codex
- Status: planning ready

## Objective

- Separate the student hall, favorites, tracker, offer, and home overview from the oversized student dashboard aggregate API.
- Clarify that route nesting under `/student` is acceptable, but shared data coupling through one giant dashboard response is the main design problem.
- Prepare a fresh workflow so the next implementation pass can decouple the student-side data layer without mixing it into the existing long ApplicationFlow experiment.

## Key Files

- `workflow/StudentDashboardDecoupling/phase1_analysis.md`
- `workflow/StudentDashboardDecoupling/phase2_tasks.md`
- `frontend/cpt202-frontend/src/composables/useStudentDashboard.js`
- `frontend/cpt202-frontend/src/views/StudentDashboard.vue`
- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/StudentDashboardResponse.java`
- `backend/src/main/java/com/cpt202/backend/controller/SelectionFlowController.java`

## Current Findings

- Student pages are not only nested under the `/student` shell; they also reuse a shared composable that always calls `GET /api/flow/student/dashboard`.
- `StudentHomeView`, `StudentHallView`, `StudentFavoritesView`, `StudentTrackerView`, and `StudentOfferView` all read different slices of the same oversized `StudentDashboardResponse`.
- The real coupling problem is the data contract, not the router shell in `StudentDashboard.vue`.
- This aggregate API makes submit/withdraw/reapply bugs harder to isolate because project cards, application lists, counters, messages, and delegated review blocks are recomputed together.
- A fresh workflow has been created under `workflow/StudentDashboardDecoupling/` to plan an incremental split into smaller student-side endpoints and composables.

## Files Changed In This Task

- `CURRENT_TASK.md`
- `workflow/StudentDashboardDecoupling/phase1_analysis.md`
- `workflow/StudentDashboardDecoupling/phase2_tasks.md`

## Verification

- No compile/build run was needed for this planning-only pass.

## Blockers

- No code blocker was addressed in this pass because the work was intentionally scoped to planning.
- The next implementation pass still needs to decide whether to keep the old `/api/flow/student/dashboard` endpoint temporarily as a compatibility layer during migration.

## Next Step

- Start implementation from `workflow/StudentDashboardDecoupling/phase2_tasks.md`.
- First extract smaller backend query helpers from `SelectionFlowService.getStudentDashboard(...)`, then add dedicated student endpoints and frontend composables.

## Latest Planning Note

- The next implementation window should follow:
  - `workflow/StudentDashboardDecoupling/phase1_analysis.md`
  - `workflow/StudentDashboardDecoupling/phase2_tasks.md`
- Core direction confirmed by current analysis:
  - keep the `/student` route shell
  - decouple only the student-side data layer first
  - split the oversized dashboard payload by page responsibility
  - preserve backend-driven business rules as the single source of truth
