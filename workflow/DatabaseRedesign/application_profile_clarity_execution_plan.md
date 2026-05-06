# Application / Profile Database Clarity Execution Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:executing-plans` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Clarify profile/contact/resume ownership and split the overloaded `APPLICATION` table into stable, module-friendly lifecycle tables without removing approved user-visible application behavior.

**Architecture:** Keep `APPLICATION` as the central application identity and main status table. Move data with different lifecycles into extension tables: profile contact data stays in `ACCOUNT`, student resume source data stays in `STUDENT.resume_metadata`, submitted application snapshot data moves to `APPLICATION_SUBMISSION`, interview data moves to `APPLICATION_INTERVIEW`, offer timing data moves to `APPLICATION_OFFER`, and withdrawal reason data moves to `APPLICATION_WITHDRAWAL`. Remove confirmed dead legacy fields such as `waiting_rank` and `resume_links` without compatibility shims.

**Tech Stack:** Spring Boot 3.5, Java 21, Spring Data JPA, H2 with `ddl-auto=update`, Vue 3/Vite, Element Plus.

---

## Non-Negotiable Execution Rules

- Execute one Pass at a time.
- For each Pass:
  - Read the Pass scope and file list before touching code.
  - Write or update tests first, run them to observe RED where behavior/schema is not implemented yet.
  - Implement the minimal code for the Pass.
  - Run the Pass verification commands.
  - If the Pass crosses frontend/backend/database boundaries, run the focused smoke or explain why the listed integration tests are the focused smoke.
  - Update `ai_memory/short_term.md`.
  - If schema/entity/table meaning changes, update `ai_memory/database_structure_current.md`.
  - Stage only the current Pass files.
  - Commit the current Pass before starting the next Pass.
- Do not modify `workflow/DatabaseRedesign/database_audit_matrix.md`.
- Do not clean unrelated dirty/generated files such as `.obsidian/`, `backend/uploads/`, `test-results/`, old workflow reference files, or the mojibake `workspace...` directory.
- Do not combine Passes. In particular, do not combine resume cleanup with `APPLICATION_SUBMISSION` extraction.

## Confirmed Business Decisions

- `ACCOUNT.email` and `ACCOUNT.phone` are the single source of contact information.
- `STUDENT` stores student profile data only; it should not store duplicate email/phone fields.
- `TEACHER` stores teacher profile data only; `TEACHER.email` and `TEACHER.phone` are old compatibility fields and should be removed.
- `STUDENT.resume_metadata` is the only active resume source.
- `STUDENT.resume_links` should be removed; do not keep compatibility fallback logic.
- Application submission history still stores the selected resume URL and selected resume label because a teacher must see the resume name chosen at application time.
- `APPLICATION.waiting_rank` belongs to a removed waitlist feature and should be deleted.
- `APPLICATION.note` is not a free-form note in current behavior; it is a hidden withdrawal reason code and should be replaced by explicit withdrawal reason storage.
- `APPLICATION.second_round_application` should become an explicit application round enum: `NORMAL` / `SECOND_ROUND`.
- The frontend bug where resume upload overwrote unsaved profile edits was already fixed in commit `fc5ae44`; do not include it in these schema passes.

## Current Relevant Files

Backend entities:

- `backend/src/main/java/com/cpt202/backend/entity/Account.java`
- `backend/src/main/java/com/cpt202/backend/entity/Student.java`
- `backend/src/main/java/com/cpt202/backend/entity/Teacher.java`
- `backend/src/main/java/com/cpt202/backend/entity/Application.java`
- `backend/src/main/java/com/cpt202/backend/entity/ApplicationQuestionAnswer.java`
- `backend/src/main/java/com/cpt202/backend/entity/ProjectApplicationQuestion.java`

Backend repositories:

- `backend/src/main/java/com/cpt202/backend/repository/AccountRepository.java`
- `backend/src/main/java/com/cpt202/backend/repository/StudentRepository.java`
- `backend/src/main/java/com/cpt202/backend/repository/TeacherRepository.java`
- `backend/src/main/java/com/cpt202/backend/repository/ApplicationRepository.java`
- New repositories will be added beside these when new application extension tables are introduced.

Backend services:

- `backend/src/main/java/com/cpt202/backend/module2/service/ProfileService.java`
- `backend/src/main/java/com/cpt202/backend/module2/service/StudentDashboardQueryService.java`
- `backend/src/main/java/com/cpt202/backend/module2/service/TeacherDashboardQueryService.java`
- `backend/src/main/java/com/cpt202/backend/module4/service/StudentApplicationService.java`
- `backend/src/main/java/com/cpt202/backend/module5/service/TeacherApplicationDecisionService.java`
- `backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundCollectionService.java`
- `backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundApplicationMapper.java` if present when executing; search current code.
- `backend/src/main/java/com/cpt202/backend/module9/service/AdminPolicyService.java`
- `backend/src/main/java/com/cpt202/backend/shared/service/ApplicationPhaseResolver.java`
- `backend/src/main/java/com/cpt202/backend/shared/service/ApplicationMembershipSupportService.java`
- `backend/src/main/java/com/cpt202/backend/config/LegacySchemaPatch.java`
- `backend/src/main/java/com/cpt202/backend/config/DataLoader.java`

Backend DTOs:

- `backend/src/main/java/com/cpt202/backend/dto/auth/ProfileUpdateRequestDTO.java`
- `backend/src/main/java/com/cpt202/backend/dto/auth/UserInfoResponseDTO.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/SubmitApplicationRequest.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/StudentDashboardResponse.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/StudentApplicationsResponse.java`
- `backend/src/main/java/com/cpt202/backend/dto/flow/TeacherDashboardResponse.java`

Frontend:

- `frontend/cpt202-frontend/src/views/module2/student/StudentProfileView.vue`
- `frontend/cpt202-frontend/src/views/module2/teacher/TeacherProfileView.vue`
- `frontend/cpt202-frontend/src/views/module3/student/StudentHallView.vue`
- `frontend/cpt202-frontend/src/views/module3/student/StudentFavoritesView.vue`
- `frontend/cpt202-frontend/src/views/module4/student/StudentTrackerView.vue`
- `frontend/cpt202-frontend/src/views/module5/teacher/TeacherApplicationsView.vue`
- `frontend/cpt202-frontend/src/views/module6/teacher/TeacherCandidateProfileView.vue`

Tests to reuse/extend:

- `backend/src/test/java/com/cpt202/backend/integration/auth/AvatarUploadStorageIntegrationTest.java`
- `backend/src/test/java/com/cpt202/backend/integration/flow/ApplicationInterviewFlowFixIntegrationTest.java`
- `backend/src/test/java/com/cpt202/backend/integration/flow/ApplicationQuestionFlowIntegrationTest.java`
- `backend/src/test/java/com/cpt202/backend/integration/browseprojects/BrowseProjectsSmokeIntegrationTest.java`
- `backend/src/test/java/com/cpt202/backend/module4/service/StudentApplicationServiceSecondRoundDelegationTest.java`
- `backend/src/test/java/com/cpt202/backend/shared/service/ApplicationPhaseResolverTest.java`

---

## Target Schema Shape

After all Passes:

```text
APPLICATION
- application_id
- project_code
- student_id
- teacher_id
- application_round        NORMAL / SECOND_ROUND
- status                   PENDING / PROVISIONAL_ACCEPTED / ACCEPTED / REJECTED / WITHDRAWN
- apply_time
- created_at
- updated_at
- version
```

```text
APPLICATION_SUBMISSION
- application_id           PK/FK -> APPLICATION.application_id
- cover_letter
- selected_resume_url
- selected_resume_label
- group_leader_request
- requested_role
- created_at
- updated_at
```

```text
APPLICATION_INTERVIEW
- application_id           PK/FK -> APPLICATION.application_id
- interview_slots
- selected_interview_slot
- interview_accepted
- interview_mode
- interview_location_or_link
- invited_at
- responded_at
- updated_at
```

```text
APPLICATION_OFFER
- application_id           PK/FK -> APPLICATION.application_id
- offer_expire_at
- offered_at
- responded_at
- updated_at
```

```text
APPLICATION_WITHDRAWAL
- application_id           PK/FK -> APPLICATION.application_id
- withdrawn_at
- withdrawn_reason         STUDENT_WITHDRAWN / WITHDRAWN_BY_SECOND_ROUND_OPEN / WITHDRAWN_AFTER_APPROVED_EXIT
- created_at
- updated_at
```

Existing tables that stay:

```text
PROJECT_APPLICATION_QUESTION
APPLICATION_QUESTION_ANSWER
```

---

## Pass 1: Delete Removed Waitlist Storage

**Goal:** Remove `APPLICATION.waiting_rank` because the waitlist feature is confirmed deleted.

**Scope:**

- Remove the `waitingRank` field from `Application`.
- Remove DTO fields and frontend display paths for waiting rank.
- Remove service lines that only clear `waitingRank`.
- Keep teacher waitlist request rejection in `TeacherApplicationDecisionService`: `"Waiting list is not supported in the current workflow"`.
- Add `LegacySchemaPatch` drop for old local H2 `APPLICATION.waiting_rank`.

**Files:**

- Modify: `backend/src/main/java/com/cpt202/backend/entity/Application.java`
- Modify: `backend/src/main/java/com/cpt202/backend/dto/flow/StudentDashboardResponse.java`
- Modify: `backend/src/main/java/com/cpt202/backend/dto/flow/TeacherDashboardResponse.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module4/service/StudentApplicationService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module5/service/TeacherApplicationDecisionService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundCollectionService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/config/LegacySchemaPatch.java`
- Modify: active frontend files only if `waitingRank` appears in `frontend/cpt202-frontend/src`.
- Test: `backend/src/test/java/com/cpt202/backend/integration/flow/ApplicationInterviewFlowFixIntegrationTest.java`

**Test-first requirement:**

- Add or update a test in `ApplicationInterviewFlowFixIntegrationTest` proving a teacher waitlist request is still rejected with HTTP 400 and no application status changes.
- Run the test before implementation if the DTO/entity still exposes waitlist storage; expected RED should be compile/test failure once the test asserts no waitlist state is exposed, or a targeted assertion failure if current response still contains `waitingRank`.

**Verification:**

```powershell
cd backend
.\mvnw.cmd "-Dtest=ApplicationInterviewFlowFixIntegrationTest" test
.\mvnw.cmd -DskipTests compile
```

If frontend references were removed:

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

**Commit message:**

```text
cleanup(application): remove retired waitlist rank
```

---

## Pass 2: Make ACCOUNT The Only Contact Source

**Goal:** Remove duplicate teacher contact fields and ensure student/teacher profile reads/writes use `ACCOUNT.email` and `ACCOUNT.phone`.

**Scope:**

- Confirm `Student` has no email/phone fields; keep it that way.
- Remove `Teacher.email` and `Teacher.phone`.
- Stop copying `ProfileUpdateRequestDTO.email/phone` into `Teacher`.
- Ensure `ProfileService.getCurrentUserInfo()` returns account contact fields for both student and teacher.
- Ensure teacher dashboard/profile response does not depend on `Teacher.email/phone`.
- Add `LegacySchemaPatch` drops for old local H2 `TEACHER.email` and `TEACHER.phone`.

**Files:**

- Modify: `backend/src/main/java/com/cpt202/backend/entity/Teacher.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module2/service/ProfileService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module2/service/TeacherDashboardQueryService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/config/LegacySchemaPatch.java`
- Modify: `ai_memory/database_structure_current.md`
- Test: create or extend an auth/profile integration test under `backend/src/test/java/com/cpt202/backend/integration/auth/`

**Test-first requirement:**

- Add a focused profile integration test that updates a teacher email/phone through `/api/auth/profile`, then verifies:
  - `/api/auth/me` or `/api/auth/profile` returns the updated values from `ACCOUNT`.
  - The `TEACHER` entity no longer has duplicate contact fields after implementation.

**Verification:**

```powershell
cd backend
.\mvnw.cmd "-Dtest=Module1AuthIntegrationTest,AvatarUploadStorageIntegrationTest" test
.\mvnw.cmd -DskipTests compile
```

Frontend build is required because teacher profile pages consume profile response:

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

**Commit message:**

```text
refactor(profile): use account as contact source
```

---

## Pass 3: Make resume_metadata The Only Resume Source

**Goal:** Remove `STUDENT.resume_links` and all fallback compatibility around it.

**Scope:**

- Remove `Student.resumeLinks`.
- Update `ProfileService` resume upload/delete/default to use only `resumeMetadata`.
- Update `ResumeMetadataUtils` or remove fallback methods that accept links.
- Remove `resumeLinks` from `UserInfoResponseDTO`, `StudentDashboardResponse`, and frontend consumers.
- Update application submit validation: selected resume URL must exist in normalized `resumeMetadata[].url`.
- Keep `APPLICATION.selected_resume_url` and `APPLICATION.selected_resume_label` for historical application snapshots until Pass 5 moves them to `APPLICATION_SUBMISSION`.
- Add `LegacySchemaPatch` drop for old local H2 `STUDENT.resume_links`.

**Files:**

- Modify: `backend/src/main/java/com/cpt202/backend/entity/Student.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module2/service/ProfileService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module2/service/StudentDashboardQueryService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module4/service/StudentApplicationService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundCollectionService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/dto/auth/UserInfoResponseDTO.java`
- Modify: `backend/src/main/java/com/cpt202/backend/dto/auth/ProfileUpdateRequestDTO.java`
- Modify: `backend/src/main/java/com/cpt202/backend/config/LegacySchemaPatch.java`
- Modify: `frontend/cpt202-frontend/src/views/module2/student/StudentProfileView.vue`
- Modify: `frontend/cpt202-frontend/src/views/module3/student/StudentHallView.vue`
- Modify: `frontend/cpt202-frontend/src/views/module3/student/StudentFavoritesView.vue`
- Modify: `ai_memory/database_structure_current.md`
- Test: create or extend resume/profile integration tests.

**Test-first requirement:**

- Add backend test coverage for:
  - resume upload creates one metadata item with `resumeId`, `name`, `url`, `uploadedAt`, `size`, `isDefault`.
  - delete removes the metadata item and reassigns default if needed.
  - application submit accepts a URL that exists in `resumeMetadata`.
  - application submit rejects a URL not present in `resumeMetadata`.

**Verification:**

```powershell
cd backend
.\mvnw.cmd "-Dtest=AvatarUploadStorageIntegrationTest,BrowseProjectsSmokeIntegrationTest,ApplicationQuestionFlowIntegrationTest" test
.\mvnw.cmd -DskipTests compile
```

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
node src/views/module2/student/studentProfileFormState.test.mjs
```

Focused smoke requirement:

- API-level smoke or integration coverage must prove: upload resume -> application submit with selected resume -> teacher/candidate response still exposes the selected resume label.

**Commit message:**

```text
refactor(profile): use resume metadata as resume source
```

---

## Pass 4: Replace second_round_application With application_round

**Goal:** Replace the boolean `APPLICATION.second_round_application` with explicit enum `APPLICATION.application_round`.

**Scope:**

- Add enum `ApplicationRound` with `NORMAL` and `SECOND_ROUND`.
- Add `Application.applicationRound`.
- Replace all `Boolean.TRUE.equals(application.getSecondRoundApplication())` checks with `application.getApplicationRound() == ApplicationRound.SECOND_ROUND`.
- Keep DTO JSON field `secondRoundApplication` temporarily as a derived compatibility field if active frontend depends on it; do not keep the database boolean.
- `LegacySchemaPatch` backfills `application_round` from old `second_round_application`, then drops the old column.
- Update `ai_memory/database_structure_current.md`.

**Files:**

- Create: `backend/src/main/java/com/cpt202/backend/enums/ApplicationRound.java`
- Modify: `backend/src/main/java/com/cpt202/backend/entity/Application.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module4/service/StudentApplicationService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module5/service/TeacherApplicationDecisionService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundCollectionService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module2/service/StudentDashboardQueryService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/config/LegacySchemaPatch.java`
- Modify: relevant DTO mappers.
- Test: `ApplicationQuestionFlowIntegrationTest`, `StudentApplicationServiceSecondRoundDelegationTest`, and second-round coverage in flow tests.

**Test-first requirement:**

- Add assertions that normal application rows are `NORMAL` and second-round rows are `SECOND_ROUND`.
- Add a test that teacher interview scheduling still rejects/skips second-round applications based on enum round.

**Verification:**

```powershell
cd backend
.\mvnw.cmd "-Dtest=ApplicationQuestionFlowIntegrationTest,ApplicationInterviewFlowFixIntegrationTest,StudentApplicationServiceSecondRoundDelegationTest" test
.\mvnw.cmd -DskipTests compile
```

Frontend build required if DTO shape changes:

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

**Commit message:**

```text
refactor(application): model application round explicitly
```

---

## Pass 5: Extract APPLICATION_SUBMISSION

**Goal:** Move application submission snapshot fields out of `APPLICATION`.

**Scope:**

- Create `ApplicationSubmission` entity and repository.
- Move these fields from `Application`:
  - `coverLetter`
  - `selectedResumeUrl`
  - `selectedResumeLabel`
  - `isGroupLeaderRequest`
  - `assignedRole`
- Save one `ApplicationSubmission` row when normal or second-round application is submitted.
- Update student application cards, teacher dashboard cards, candidate profile DTOs, and membership role creation to read submission data.
- Add `LegacySchemaPatch` backfill from old `APPLICATION` columns into `APPLICATION_SUBMISSION`, then drop old columns.
- Add `APPLICATION_SUBMISSION` to `DataLoader.RESET_TABLES`.
- Update `ai_memory/database_structure_current.md`.

**Files:**

- Create: `backend/src/main/java/com/cpt202/backend/entity/ApplicationSubmission.java`
- Create: `backend/src/main/java/com/cpt202/backend/repository/ApplicationSubmissionRepository.java`
- Modify: `backend/src/main/java/com/cpt202/backend/entity/Application.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module4/service/StudentApplicationService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundCollectionService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module2/service/StudentDashboardQueryService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module2/service/TeacherDashboardQueryService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/shared/service/ApplicationMembershipSupportService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/config/LegacySchemaPatch.java`
- Modify: `backend/src/main/java/com/cpt202/backend/config/DataLoader.java`
- Modify: `ai_memory/database_structure_current.md`
- Test: `ApplicationQuestionFlowIntegrationTest`, `BrowseProjectsSmokeIntegrationTest`, `ApplicationInterviewFlowFixIntegrationTest`.

**Test-first requirement:**

- Add backend assertions that after submission:
  - `APPLICATION_SUBMISSION` exists for the application.
  - selected resume label is displayed in teacher-facing candidate data.
  - group leader request maps to the requested role used when membership is created.

**Verification:**

```powershell
cd backend
.\mvnw.cmd "-Dtest=ApplicationQuestionFlowIntegrationTest,BrowseProjectsSmokeIntegrationTest,ApplicationInterviewFlowFixIntegrationTest" test
.\mvnw.cmd -DskipTests compile
```

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

Focused smoke:

- Integration coverage must prove teacher publish -> student apply with resume label/question answers -> teacher dashboard/candidate review still displays the submission snapshot.

**Commit message:**

```text
refactor(application): extract submission snapshot
```

---

## Pass 6: Extract APPLICATION_INTERVIEW

**Goal:** Move interview-stage data out of `APPLICATION`.

**Scope:**

- Create `ApplicationInterview` entity and repository.
- Move these fields from `Application`:
  - `interviewSlots`
  - `selectedInterviewSlot`
  - `interviewAccepted`
  - `interviewMode`
  - `interviewLocationOrLink`
- Add `invitedAt`, `respondedAt`, and `updatedAt`.
- Update teacher scheduling/invite services to create/update interview row.
- Update student interview response to update interview row.
- Update `ApplicationPhaseResolver` to resolve from `Application` plus interview state.
- Add `LegacySchemaPatch` backfill and drop old columns.
- Add `APPLICATION_INTERVIEW` to `DataLoader.RESET_TABLES`.
- Update `ai_memory/database_structure_current.md`.

**Files:**

- Create: `backend/src/main/java/com/cpt202/backend/entity/ApplicationInterview.java`
- Create: `backend/src/main/java/com/cpt202/backend/repository/ApplicationInterviewRepository.java`
- Modify: `backend/src/main/java/com/cpt202/backend/entity/Application.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module4/service/StudentApplicationService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module5/service/TeacherApplicationDecisionService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundCollectionService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/shared/service/ApplicationPhaseResolver.java`
- Modify: dashboard query services and DTO mappers.
- Modify: `backend/src/main/java/com/cpt202/backend/config/LegacySchemaPatch.java`
- Modify: `backend/src/main/java/com/cpt202/backend/config/DataLoader.java`
- Modify: `ai_memory/database_structure_current.md`
- Test: `ApplicationInterviewFlowFixIntegrationTest`, `ApplicationPhaseResolverTest`.

**Test-first requirement:**

- Add assertions that:
  - teacher interview invite creates/updates `APPLICATION_INTERVIEW`.
  - student accepting an interview stores selected slot and `respondedAt`.
  - student declining clears selected slot and stores `interviewAccepted=false`.
  - second-round applications do not create interview rows through skipped interview paths.

**Verification:**

```powershell
cd backend
.\mvnw.cmd "-Dtest=ApplicationInterviewFlowFixIntegrationTest,ApplicationPhaseResolverTest" test
.\mvnw.cmd -DskipTests compile
```

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

Focused smoke:

- API-level integration smoke must cover teacher schedules interview -> student accepts slot -> teacher can send offer.

**Commit message:**

```text
refactor(application): extract interview state
```

---

## Pass 7: Extract APPLICATION_OFFER

**Goal:** Move offer timing data out of `APPLICATION`.

**Scope:**

- Create `ApplicationOffer` entity and repository.
- Move `offerExpireAt` out of `Application`.
- Add `offeredAt`, `respondedAt`, and `updatedAt`.
- Teacher offer issuance creates/updates `APPLICATION_OFFER`.
- Offer expiry checks read offer rows.
- Student accept/reject writes `respondedAt`.
- Second-round direct accept should not create a provisional offer row unless the business flow actually sends an offer; current behavior directly accepts second-round applications, so no offer row is required for direct accept.
- Add `LegacySchemaPatch` backfill and drop old `APPLICATION.offer_expire_at`.
- Add `APPLICATION_OFFER` to `DataLoader.RESET_TABLES`.
- Update `ai_memory/database_structure_current.md`.

**Files:**

- Create: `backend/src/main/java/com/cpt202/backend/entity/ApplicationOffer.java`
- Create: `backend/src/main/java/com/cpt202/backend/repository/ApplicationOfferRepository.java`
- Modify: `backend/src/main/java/com/cpt202/backend/entity/Application.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module4/service/StudentApplicationService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module5/service/TeacherApplicationDecisionService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundCollectionService.java`
- Modify: dashboard query services and DTO mappers.
- Modify: `backend/src/main/java/com/cpt202/backend/config/LegacySchemaPatch.java`
- Modify: `backend/src/main/java/com/cpt202/backend/config/DataLoader.java`
- Modify: `ai_memory/database_structure_current.md`
- Test: `ApplicationInterviewFlowFixIntegrationTest`.

**Test-first requirement:**

- Add assertions that:
  - teacher offer creates `APPLICATION_OFFER` with `offerExpireAt`.
  - expired offer transitions to `REJECTED`.
  - student accept/reject records `respondedAt`.
  - accepted offer still creates `PROJECT_MEMBER` and rejects other active applications.

**Verification:**

```powershell
cd backend
.\mvnw.cmd "-Dtest=ApplicationInterviewFlowFixIntegrationTest" test
.\mvnw.cmd -DskipTests compile
```

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

Focused smoke:

- Integration coverage must prove teacher sends offer -> student accepts -> membership side effects still occur.

**Commit message:**

```text
refactor(application): extract offer state
```

---

## Pass 8: Extract APPLICATION_WITHDRAWAL And Remove note

**Goal:** Replace `APPLICATION.note` with explicit withdrawal reason storage.

**Scope:**

- Create enum `ApplicationWithdrawalReason`:
  - `STUDENT_WITHDRAWN`
  - `WITHDRAWN_BY_SECOND_ROUND_OPEN`
  - `WITHDRAWN_AFTER_APPROVED_EXIT`
- Create `ApplicationWithdrawal` entity and repository.
- Move `withdrawnAt` out of `Application`.
- Delete `note` from `Application`.
- Student withdraw writes `APPLICATION_WITHDRAWAL.reason=STUDENT_WITHDRAWN`.
- Admin second-round initialization writes `WITHDRAWN_BY_SECOND_ROUND_OPEN`.
- Approved exit flow writes `WITHDRAWN_AFTER_APPROVED_EXIT` if that flow currently marks accepted applications withdrawn.
- Student-facing withdrawn display type derives from `ApplicationWithdrawal.reason`.
- Add `LegacySchemaPatch` backfill from old `withdrawn_at` and `note`, then drop old columns.
- Add `APPLICATION_WITHDRAWAL` to `DataLoader.RESET_TABLES`.
- Update `ai_memory/database_structure_current.md`.

**Files:**

- Create: `backend/src/main/java/com/cpt202/backend/enums/ApplicationWithdrawalReason.java`
- Create: `backend/src/main/java/com/cpt202/backend/entity/ApplicationWithdrawal.java`
- Create: `backend/src/main/java/com/cpt202/backend/repository/ApplicationWithdrawalRepository.java`
- Modify: `backend/src/main/java/com/cpt202/backend/entity/Application.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module4/service/StudentApplicationService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundCollectionService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/shared/service/ApplicationMembershipSupportService.java`
- Modify: dashboard query services and DTO mappers.
- Modify: `backend/src/main/java/com/cpt202/backend/config/LegacySchemaPatch.java`
- Modify: `backend/src/main/java/com/cpt202/backend/config/DataLoader.java`
- Modify: `ai_memory/database_structure_current.md`
- Test: `ApplicationInterviewFlowFixIntegrationTest`, second-round/admin tests that initialize second round.

**Test-first requirement:**

- Add assertions that:
  - student withdraw creates `APPLICATION_WITHDRAWAL` with `STUDENT_WITHDRAWN`.
  - admin second-round initialization creates `WITHDRAWN_BY_SECOND_ROUND_OPEN`.
  - student tracker/DTO withdrawn display type still matches the old visible text behavior.
  - no code path reads `Application.note`.

**Verification:**

```powershell
cd backend
.\mvnw.cmd "-Dtest=ApplicationInterviewFlowFixIntegrationTest,AdminPolicyIntegrationTest,WorkspaceOutcomeIntegrationTest" test
.\mvnw.cmd -DskipTests compile
```

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

Focused smoke:

- Integration coverage must prove normal withdrawal and second-round initialization display types still work.

**Commit message:**

```text
refactor(application): extract withdrawal reason
```

---

## Pass 9: Final Schema Documentation And Search Audit

**Goal:** Seal the database clarity work after all schema Passes are complete.

**Scope:**

- Re-read active entities and repositories.
- Update `ai_memory/database_structure_current.md` with final table list and ownership semantics.
- Update `ai_memory/short_term.md` with all completed Pass commits and verification.
- Search active source for retired fields:
  - `waitingRank`
  - `waiting_rank`
  - `resumeLinks`
  - `resume_links`
  - `secondRoundApplication` database writes only; derived DTO read may remain if explicitly kept.
  - `selectedResumeUrl` / `selectedResumeLabel` on `Application` after Pass 5.
  - `interviewSlots` / `selectedInterviewSlot` / `interviewAccepted` / `interviewMode` / `interviewLocationOrLink` on `Application` after Pass 6.
  - `offerExpireAt` on `Application` after Pass 7.
  - `note` and `withdrawnAt` on `Application` after Pass 8.
- Do not edit `workflow/DatabaseRedesign/database_audit_matrix.md`.

**Verification:**

```powershell
cd backend
.\mvnw.cmd "-Dtest=ApplicationQuestionFlowIntegrationTest,BrowseProjectsSmokeIntegrationTest,ApplicationInterviewFlowFixIntegrationTest,AdminPolicyIntegrationTest,WorkspaceOutcomeIntegrationTest" test
.\mvnw.cmd -DskipTests compile
```

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
node src/views/module2/student/studentProfileFormState.test.mjs
```

**Commit message:**

```text
docs(database): update application clarity handoff
```

---

## Recommended Execution Order

Execute in this exact order:

1. Pass 1: Delete removed waitlist storage.
2. Pass 2: Make `ACCOUNT` the only contact source.
3. Pass 3: Make `resume_metadata` the only resume source.
4. Pass 4: Replace `second_round_application` with `application_round`.
5. Pass 5: Extract `APPLICATION_SUBMISSION`.
6. Pass 6: Extract `APPLICATION_INTERVIEW`.
7. Pass 7: Extract `APPLICATION_OFFER`.
8. Pass 8: Extract `APPLICATION_WITHDRAWAL` and remove `note`.
9. Pass 9: Final schema documentation and search audit.

Rationale:

- Pass 1 is a low-risk deletion of a confirmed dead field.
- Pass 2 and Pass 3 settle profile/resume source ownership before application submission snapshots are moved.
- Pass 4 clarifies the application lifecycle before the larger extension-table split.
- Pass 5 through Pass 8 split `APPLICATION` by lifecycle area, from least state-machine-heavy to most cross-flow.
- Pass 9 is documentation/search sealing only.

## Stop Conditions

Stop and ask the user before continuing if:

- A Pass reveals active frontend behavior that contradicts the confirmed business decisions.
- A migration/backfill cannot preserve current demo data in local H2 without destructive cleanup.
- Required focused tests fail for reasons unrelated to the current Pass.
- A Pass would require changing public API paths rather than preserving existing route/API surfaces.

