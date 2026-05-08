# Module5 Test Coverage Implementation Design

**Goal:** Write comprehensive integration and unit tests for Module5 (Teacher Application Decisions & Second Round Management) covering all critical business flows and error cases.

**Architecture:** 4 integration test classes + 1 unit test class using `@SpringBootTest + @AutoConfigureMockMvc + @Transactional` for integration tests and `@ExtendWith(MockitoExtension.class)` for unit tests. All tests follow Module1-4 patterns.

**Tech Stack:** JUnit 5, Mockito (via Spring Test), Spring MockMvc, H2 (test database), AssertJ assertions

---

## File Structure

All files go in `backend/src/test/java/com/cpt202/backend/module5/`:

- **TeacherApplicationDecisionServiceIntegrationTest.java** — 15-18 integration tests for TeacherApplicationDecisionService
  - Tests: inviteInterview(), batchScheduleInterviews(), issueOffers() workflows
  - Covers: state transitions, offer limits, validation logic, interview slot verification, second-round handling, offer expiration

- **TeacherApplicationDecisionServiceUnitTest.java** — 12-15 unit tests with Mockito mocks
  - Tests: validation logic, calculation logic, data normalization
  - Covers: state machine verification, slot validation, mode/location validation, offer limit calculation, expiration handling, set disjoint verification

- **TeacherSecondRoundServiceIntegrationTest.java** — 8-10 integration tests
  - Tests: requestSecondRound(), acceptSecondRoundApplication()
  - Covers: permission validation, second-round enablement, vacancy verification, duplicate prevention, application status changes, offer deletion, membership creation, settings default initialization

- **TeacherApplicationControllerIntegrationTest.java** — 8-10 integration tests
  - Tests: HTTP endpoints with JWT authentication
  - Endpoints: POST /teacher/offers, POST /teacher/projects/{projectCode}/second-round-request, POST /student/delegated/offers
  - Covers: authorization, authentication, request validation, response structure

---

## Test Coverage Details

### 1. TeacherApplicationDecisionServiceIntegrationTest (15-18 tests)

**inviteInterview scenarios:**
- shouldInviteInterviewSuccessfully
- shouldRejectSecondRoundApplicationForInterview
- shouldRejectInterviewWithInvalidSlots (< 2 or > 5)
- shouldRejectDuplicateSlots
- shouldRejectInterviewWhenAlreadyProvisionallyAccepted
- shouldRejectInterviewWhenAlreadyAccepted
- shouldRejectInterviewWhenRejected

**batchScheduleInterviews scenarios:**
- shouldBatchScheduleInterviewsSuccessfully
- shouldRejectBatchWithEmptyApplicationList
- shouldRejectBatchWithInvalidMode (not online/offline)
- shouldRejectOnlineWithoutLink
- shouldRejectOfflineWithoutLocation
- shouldSkipSecondRoundInBatch

**issueOffers scenarios:**
- shouldIssueOffersSuccessfully
- shouldRejectOfferWhenNotTeacherOwner
- shouldExpireOverdueOffers
- shouldRejectOfferExceedingLimit (1.2x capacity)
- shouldRejectOfferWithoutAcceptedInterview (normal round)
- shouldAcceptSecondRoundApplicationDirectly
- shouldRejectApplicationWhenDuplicateInDecisionLists
- shouldRejectRejectWhenInterviewNotResponded

---

### 2. TeacherApplicationDecisionServiceUnitTest (12-15 tests)

**Validation logic:**
- shouldValidateTeacherProcessingStateForPending
- shouldValidateTeacherProcessingStateForProvisionallyAccepted
- shouldValidateTeacherProcessingStateForAccepted
- shouldValidateTeacherProcessingStateForRejected
- shouldValidateInterviewSlots (min 2, max 5, no duplicates)

**Calculation logic:**
- shouldCalculateOfferLimitCorrectly (1.2x)
- shouldExpireOverdueOffers
- shouldVerifySetDisjoint

**Normalization logic:**
- shouldNormalizeInterviewMode (case insensitive, default online)
- shouldNormalizeSlots (trim, distinct, sorted)
- shouldNormalizeModeForOnline
- shouldNormalizeModeForOffline

**Error conditions:**
- shouldThrowExceptionForInvalidInterviewMode

---

### 3. TeacherSecondRoundServiceIntegrationTest (8-10 tests)

**requestSecondRound scenarios:**
- shouldRequestSecondRoundSuccessfully
- shouldRejectSecondRoundWhenNotTeacherOwner
- shouldRejectSecondRoundWhenDisabled
- shouldRejectSecondRoundWhenNoVacancy
- shouldReturnSuccessWhenAlreadyRequested
- shouldCreateDefaultSettingsIfNotExist

**acceptSecondRoundApplication scenarios:**
- shouldAcceptSecondRoundApplicationSuccessfully
- shouldDeleteOfferWhenAccepting
- shouldAddMembershipWhenAccepting

---

### 4. TeacherApplicationControllerIntegrationTest (8-10 tests)

**POST /teacher/offers (issueOffers):**
- shouldIssueOffersWithAuth
- shouldRejectUnauthorizedOffers
- shouldReturnErrorForInvalidProject

**POST /teacher/projects/{projectCode}/second-round-request:**
- shouldRequestSecondRoundWithAuth
- shouldRejectUnauthorizedSecondRound
- shouldReturnErrorForNonexistentProject

**POST /student/delegated/offers:**
- shouldDelegatedIssueOffersWithAuth
- shouldRejectUnauthorizedDelegated

**General:**
- shouldValidateRequestBody

---

## Testing Patterns

**Integration Tests:**
- Use `@SpringBootTest + @AutoConfigureMockMvc + @Transactional`
- Create test data via repositories in `@BeforeEach`
- Use MockMvc for HTTP testing or service method calls
- Assert via AssertJ: `assertThat(result.getCode()).isEqualTo(200)`
- Verify database state changes via repositories

**Unit Tests:**
- Use `@ExtendWith(MockitoExtension.class)`
- Mock all dependencies (repositories, services)
- Test with `when().thenReturn()` patterns
- Verify invocations with `verify()`
- Focus on edge cases and validation logic

**Helper Methods:**
- `createTeacherAccount()` - build teacher account with student/teacher entities
- `createProject()` - build project with teacher owner
- `createApplication()` - build application with status
- `createInterviewSlots()` - generate valid slot lists
- `createInterviewInviteRequest()` / `createBatchScheduleRequest()` / `createOfferBatchRequest()` - DTO builders

---

## Scope & Constraints

- Only modify `backend/src/test/java/com/cpt202/backend/module5/` — no other files touched
- No changes to production code (module5 services/controllers are complete)
- All tests follow Module1-4 patterns for consistency
- Tests use real Spring Boot context (H2 database, actual repository implementations)
- No changes to existing module1, module2, module3, module4 tests

---

## Success Criteria

✅ All 43-52 tests pass (15-18 + 12-15 + 8-10 + 8-10)
✅ Tests cover normal flows, state transitions, validation, permission checks, error cases
✅ No regressions in module1, module2, module3, module4, module9 tests
✅ Code follows existing project patterns (AssertJ assertions, builder pattern, repository usage)
✅ Tests are isolated, deterministic, and fast (< 2min total runtime)
