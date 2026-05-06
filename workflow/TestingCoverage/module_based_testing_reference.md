# Module-Based Testing Reference

This note is a report-writing reference for the current testing coverage. It is not an implementation task card.

## Testing Types Used

| Type | Meaning in this project | Examples |
| --- | --- | --- |
| Unit Testing | Checks small helper logic without starting the full app. | Favorite star state, student profile form state, candidate route helpers, showcase cover mapping. |
| Integration Testing | Checks controller, service, repository, and H2 database behavior together. | Login, project browsing, application submission, teacher decisions, Q&A, Workspace outcome, admin policy. |
| Acceptance Testing | Checks complete user workflows against the expected business requirement. | Admin opens second round, teacher opens a project, student applies, teacher accepts, membership is created. |
| Defect Tracking and Iterative Improvement | Records a found issue, fixes or updates the relevant path, then reruns the related check. | The second-round smoke script was updated from retired `resumeLinks` to current `resumeMetadata`, then rerun successfully. |

## Module Coverage Matrix

| Module | Main Responsibility | Existing / New Test Coverage | Main Verification Points |
| --- | --- | --- | --- |
| Module 1 | Authentication and account entry | `Module1AuthIntegrationTest`, `AvatarUploadStorageIntegrationTest` | Registration, login, password recovery, current user/profile identity. |
| Module 2 | Dashboard and profile read ownership | `DashboardReadModelIntegrationTest`, profile/avatar/resume tests | Student dashboard, overview, messages, teacher dashboard read models, profile/resume metadata. |
| Module 3 | Browse Projects hall and favorites | `BrowseProjectsSmokeIntegrationTest`, `favoriteStarState.test.mjs` | Project list, favorites, unfavorites, quick apply, compatibility paths, favorite visual state. |
| Module 4 | Student application ownership | `StudentApplicationServiceSecondRoundDelegationTest`, application flow tests | Student normal submission, withdrawal, second-round submission delegation, application read cards. |
| Module 5 | Teacher application decisions | `TeacherSecondRoundDecisionIntegrationTest`, `ApplicationInterviewFlowFixIntegrationTest` | Offer/reject decisions, second-round project opening, direct second-round acceptance, membership side effects. |
| Module 6 | Teacher application tools | `TeacherApplicationToolsIntegrationTest`, `teacherCandidateProfileNavigation.test.mjs` | Project publishing, interview invitation, batch scheduling, candidate profile navigation. |
| Module 7 | Project detail, Q&A, Past Showcase | Project detail/Q&A integration tests, showcase tests, `Module7OwnershipBoundaryTest`, `showcaseCover.test.mjs` | Detail visibility, Q&A authorization/admin hide, showcase profile/likes, display-only ownership boundary. |
| Module 8 | Workspace | `WorkspaceOutcomeIntegrationTest` | Workspace membership, outcome poster/summary, publish/private decision, evaluation behavior. |
| Module 9 | Admin console and policies | `AdminPolicyIntegrationTest`, `ProjectQaAdminHideIntegrationTest` | Admin account cleanup, policy changes, second-round initialization, Q&A hide management. |

## Acceptance Workflow Evidence

The latest second-round API workflow check was run with an isolated H2 database through `workflow/SecondRoundCollectionFlow/phase4_smoke_test.ps1`.

Result:

```text
PASS: 29 | FAIL: 0
```

Covered workflow:

1. Admin, teacher, and student test accounts log in.
2. Teacher cannot open project-level second-round collection before admin initialization.
3. Admin initializes the global second-round collection.
4. Student project hall enters second-round mode and hides unopened projects.
5. Teacher opens underfilled projects for second-round collection.
6. Student submits one second-round application using resume metadata.
7. A second second-round preference is rejected.
8. Teacher directly accepts the second-round application.
9. The accepted application and Workspace membership are created.

## Useful Commands

Focused module completion tests:

```powershell
cd backend
.\mvnw.cmd "-Dtest=DashboardReadModelIntegrationTest,TeacherSecondRoundDecisionIntegrationTest,TeacherApplicationToolsIntegrationTest" test
```

Core regression tests:

```powershell
cd backend
.\mvnw.cmd "-Dtest=ApplicationQuestionFlowIntegrationTest,ApplicationInterviewFlowFixIntegrationTest,AdminPolicyIntegrationTest,Module7OwnershipBoundaryTest" test
```

Compile check:

```powershell
cd backend
.\mvnw.cmd -DskipTests compile
```
