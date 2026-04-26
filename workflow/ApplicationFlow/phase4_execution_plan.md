# Phase 4 Execution Plan - ApplicationFlow Mode Switch

Last updated: 2026-04-26

## Goal

Use one unified rule to decide whether the student side is in normal selection mode or second-round selection mode.

If the second-round activation condition is satisfied:

- the application-related pages switch to second-round behavior
- the project hall switches to second-round behavior
- second-round project badges become visible
- second-round application restrictions take effect

If the condition is not satisfied:

- the system stays in normal selection mode
- no second-round project badge should appear in the hall
- normal application counting, withdrawal, favorites, and tracking rules remain active

## Single Source Of Truth

The mode switch must be decided by backend first, not inferred separately by each frontend page.

Recommended canonical rule:

`secondRoundMode = secondRoundEnabled && secondRoundInitializedAt != null && secondRoundInitializedAt <= now && slided`

Business meaning:

- admin has explicitly opened second round
- second round start time has actually arrived
- the student has already become an unmatched/slided student

## Intended User Flow

### Normal Selection Mode

When `secondRoundMode = false`:

- student hall shows normal available projects
- no second-round badge is shown in the hall
- student can apply under the normal workflow
- tracker page shows normal application states and normal withdrawal logic
- favorites page behaves like a filtered view of the hall

### Second-Round Selection Mode

When `secondRoundMode = true`:

- student hall switches to second-round view automatically
- only eligible second-round projects are shown
- second-round badges become visible
- student application page shows second-round banner and restrictions
- student follows second-round rules instead of normal rules

## Scope For Next Implementation

### 1. Backend Must Expose Mode Explicitly

Target file:

- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`

Planned changes:

- keep `isSecondRoundActive(...)` as the canonical backend rule
- expose a direct mode flag in student dashboard response instead of forcing frontend pages to recalculate with weaker logic
- make hall, tracker, favorites, and offer pages all consume the same returned mode flag

Recommended response additions:

- `summary.secondRoundMode`
- optional phase label such as `NORMAL` / `SECOND_ROUND`

Reason:

- current frontend logic is looser than backend logic
- this causes premature second-round UI state and premature badge display

### 2. Project Hall Mode Switch

Target files:

- `frontend/cpt202-frontend/src/views/StudentHallView.vue`
- `frontend/cpt202-frontend/src/composables/useStudentDashboard.js`

Planned behavior:

- when normal mode: hide second-round badge and normal hall logic stays active
- when second-round mode: show second-round badge and second-round banner, and only render second-round-eligible projects

Important rule:

- `project.secondRoundRequested = true` alone is not enough to show a badge in normal mode
- badge visibility must depend on actual second-round mode

### 3. Application / Tracker Page Mode Switch

Target file:

- `frontend/cpt202-frontend/src/views/StudentTrackerView.vue`

Planned behavior:

- normal mode uses normal application workflow copy and actions
- second-round mode switches to second-round workflow copy and actions
- application count must show current occupied slots, not historical total count
- withdrawing a normal pending application must immediately release one slot

Planned backend support:

- change active application count to count current slot-occupying records only
- recommended occupied statuses in normal mode:
  - `PENDING`
  - `PROVISIONAL_ACCEPTED`
- recommended released statuses:
  - `WITHDRAWN`
  - `REJECTED`
- `ACCEPTED` should still block further applications as a separate final-state rule

### 4. Favorites Page Should Reuse Hall Logic

Target file:

- `frontend/cpt202-frontend/src/views/StudentFavoritesView.vue`

Planned behavior:

- remove "apply all favorites"
- convert favorites page into a hall-filtered view
- card style, apply button logic, badge logic, and mode switch behavior should follow the hall page

Reason:

- favorites should not carry a separate workflow model
- this reduces divergence between normal mode and second-round mode

### 5. Notifications And Recent Updates Must Follow Real Events

Target files:

- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
- `frontend/cpt202-frontend/src/views/StudentTrackerView.vue`
- optionally `frontend/cpt202-frontend/src/views/StudentHomeView.vue`

Planned behavior:

- `Recent Updates` must come from real operation logs / notifications
- do not synthesize updates from the current application list
- include withdrawal events for students

Reason:

- current implementation only slices the first 3 applications
- this causes missing updates when the student applies to and withdraws from multiple projects

### 6. Teacher Side Must Preserve Withdrawn Records

Target file:

- `frontend/cpt202-frontend/src/views/teacher/TeacherApplicationsView.vue`

Verification focus:

- withdrawn records should remain visible to teachers as history
- if runtime behavior still hides them, inspect whether another route or another page is being used
- confirm `/flow/teacher/dashboard` still returns `WITHDRAWN` records after withdrawal

### 7. Data Reset For Current Second-Round Flags

Requested by user:

- clear current project second-round marks in database

Expected data reset:

- `project.second_round_requested = false`
- `project.second_round_requested_at = null`

Potential companion reset if the environment must return fully to normal mode:

- `system_policy_settings.second_round_enabled = false`
- `system_policy_settings.second_round_initialized_at = null`

Note:

- no clean admin reset endpoint has been confirmed yet
- likely options are:
  - add an admin reset action
  - or run a one-time DB correction

## Implementation Order

1. Lock backend mode rule and expose explicit dashboard mode fields.
2. Fix normal-mode counting and withdrawal slot release.
3. Align hall badge logic with actual second-round mode.
4. Rebuild favorites page as a hall-filtered page and remove apply-all.
5. Replace fake `Recent Updates` with real notification/event data.
6. Verify teacher visibility for withdrawn applications.
7. Reset current second-round DB flags.
8. Run compile/build verification and then smoke-test both normal mode and second-round mode.

## Acceptance Scenarios

### Normal Mode

1. Student applies to 5 normal projects and sees `5 / 5`.
2. Student withdraws 1 pending application and sees `4 / 5`.
3. Project hall does not show second-round badges.
4. Favorites page behaves exactly like the hall, but only for favorited projects.
5. Student withdrawal events appear in recent updates / notifications.
6. Teacher still sees withdrawn records with `WITHDRAWN` status.

### Second-Round Mode

1. Admin enables second round.
2. Current time is past `secondRoundInitializedAt`.
3. Student is slided/unmatched.
4. Student hall switches to second-round mode automatically.
5. Second-round badges appear only now.
6. Student application pages show second-round flow and restrictions.

## Files To Read First In The Next Session

- `CURRENT_TASK.md`
- `workflow/ApplicationFlow/handoff_note.md`
- `workflow/ApplicationFlow/phase4_execution_plan.md`
- `backend/src/main/java/com/cpt202/backend/service/SelectionFlowService.java`
- `frontend/cpt202-frontend/src/composables/useStudentDashboard.js`
- `frontend/cpt202-frontend/src/views/StudentHallView.vue`
- `frontend/cpt202-frontend/src/views/StudentFavoritesView.vue`
- `frontend/cpt202-frontend/src/views/StudentTrackerView.vue`
