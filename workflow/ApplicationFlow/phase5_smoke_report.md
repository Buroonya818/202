# Phase 5 Smoke Report - Application Phase Refinement

Last updated: 2026-04-27

## Goal

Verify that the new backend-derived `phase` field is exposed correctly and follows the intended workflow transitions without replacing the existing `ApplicationStatus` business rules.

## Verification Strategy

Two runtime environments were observed:

1. Existing local service on `http://localhost:8080`
2. Temporary isolated verification service on `http://localhost:8082`

Why `8082` was used for the real smoke test:

- The existing `8080` service was an older running instance and still returned `phase = null`
- A second process could not safely attach to the live `appdb` file for writeable verification
- An isolated H2 database was started on `8082` so the updated code could be tested without touching the live data file

Temporary isolated startup settings:

- `SERVER_PORT=8082`
- `SPRING_DATASOURCE_URL=jdbc:h2:file:./data/appdb_smoke_phase;AUTO_SERVER=FALSE;MODE=MYSQL`

The temporary `8082` process was stopped after verification.

## Build Verification

- Backend compile: PASS
  - `mvn -q -DskipTests compile`
- Frontend build: PASS
  - `npm.cmd run build`

## Runtime Findings

### Existing `8080` instance

- Student login succeeded
- Student and teacher flow APIs were reachable
- Returned `phase` values were still `null`
- Conclusion: `8080` was not running the newly updated backend code, so it was not suitable for phase validation

### Isolated `8082` instance

- Startup succeeded
- `DataLoader` imported seed teachers, students, and projects into the isolated H2 database
- Student and teacher login both succeeded
- Student and teacher flow APIs returned non-null `phase` values

## Real Workflow Smoke Test

Student account:

- `kanon.zhang24 / Password123!`

Teacher account:

- `prof.sun / Password123!`

Projects used:

- `PROJ-006A-28A0`
- `PROJ-4BF6-6338`
- `PROJ-14B5-F729`

### Transition Coverage

The following transitions were verified against real API calls:

1. `submit application` -> `SUBMITTED`
2. `withdraw application` -> `WITHDRAWN`
3. `teacher invite interview` -> `INTERVIEW_INVITED`
4. `student decline interview` -> `INTERVIEW_DECLINED`
5. `student accept interview slot` -> `INTERVIEW_CONFIRMED`
6. `teacher issue offer` -> `OFFER_SENT`
7. `student accept offer` -> `ACCEPTED`
8. `other active application auto-cleanup after accepted offer` -> `REJECTED`

### Smoke Result Summary

- PASS: 27
- FAIL: 0

## Key Assertions Confirmed

- Student-side `/api/flow/student/applications` returns `phase`
- Teacher-side `/api/flow/teacher/dashboard` returns `phase`
- `PENDING` is now split correctly by backend into:
  - `SUBMITTED`
  - `INTERVIEW_INVITED`
  - `INTERVIEW_CONFIRMED`
  - `INTERVIEW_DECLINED`
- Offer flow maps correctly:
  - `PROVISIONAL_ACCEPTED` -> `OFFER_SENT`
  - accepted offer -> `ACCEPTED`
- Terminal states remain stable:
  - `REJECTED`
  - `WITHDRAWN`
- Existing business logic still behaves correctly:
  - withdraw keeps status-based rule
  - interview response keeps status-based rule
  - offer acceptance still rejects other active applications

## Residual Risks

- The existing long-running local `8080` service can still mask backend changes during manual testing if it is not restarted after code updates
- This smoke run covered the normal interview-offer path, but did not exercise:
  - second-round direct acceptance path
  - offer expiry path
  - teacher batch scheduling path

## Recommended Next Checks

1. Restart the normal local backend instance from the updated code before any browser-based manual QA.
2. Add a focused smoke case for second-round applications.
3. Add a focused smoke case for expired provisional offers mapping back to `REJECTED`.
