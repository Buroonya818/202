# Database Slimming And QA_POST Removal Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:subagent-driven-development` (recommended) or `superpowers:executing-plans` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Shrink the database and codebase one safe topic at a time, starting with the legacy `QA_POST` Support/forum feature while preserving the official project-detail Q&A on `PROJECT_QUESTION`.

**Architecture:** Treat database slimming as product-boundary cleanup, not broad schema redesign. Delete user-facing routes, backend endpoints, service/entity/repository code, seed data, and legacy H2 table patches in the same narrow pass only after a focused RED test proves the retired surface still exists. Keep Workspace, Showcase, project-detail Q&A, and active application flow untouched.

**Tech Stack:** Spring Boot 3.5, Java 21, JPA/Hibernate with H2 `ddl-auto=update`, Vue 3, Vite, Element Plus, Axios, PowerShell verification commands.

---

## Purpose Of This File

This file records the auditable reasoning, evidence, scope boundaries, and next execution plan from the 2026-05-03 database slimming discussion. It is intentionally written as a handoff for a fresh AI window with very little context.

It does not contain a hidden step-by-step private thought log. Instead, it captures the parts that matter for review and execution:

- what was observed in the current codebase;
- which conclusions are strong enough to act on;
- which areas are deliberately deferred;
- the exact files likely touched in the first cleanup pass;
- the verification expected before claiming success.

## Required Reading For Next AI

Before doing any work, read these files in this order:

- `AGENTS.md`
- `ai_memory/README.md`
- `ai_memory/long_term.md`
- `ai_memory/short_term.md`
- `ai_memory/development_workflow.md`
- `ai_memory/database_structure_current.md`
- `workflow/DatabaseRedesign/database_slimming_handoff_plan.md`
- `workflow/DatabaseRedesign/project_qa_admin_hide_task.md`

Then run:

```powershell
git status --short
```

As of this handoff, there was already local state not created by this plan:

- modified: `workflow/DatabaseRedesign/database_audit_matrix.md`
- untracked: `.obsidian/`
- untracked: `backend/uploads/avatars/`
- untracked: `backend/uploads/resumes/*.pdf`
- untracked: `workspace的页面调整/`

Do not overwrite or clean those paths unless the user explicitly approves that exact action.

## Current Database Snapshot

The authoritative current database map is `ai_memory/database_structure_current.md`, not root `database.md`, root `database_schema.md`, or older audit notes.

Current active entity-backed table set: 17 tables.

Current groups:

- Identity/profile: `ACCOUNT`, `STUDENT`, `TEACHER`
- Project/application flow: `PROJECT`, `APPLICATION`, `SPECIAL_PROJECT_REQUEST`, `PROJECT_QUESTION`
- Workspace/accepted project flow: `PROJECT_MEMBER`, `PROJECT_CLOSURE`, `EVALUATION`
- Engagement/showcase/support: `FAVORITE_PROJECT`, `PROJECT_LIKE`, `QA_POST`
- Operations/policy: `OPERATION_LOG`, `EMERGENCY_NOTICE`, `ACTION_RATE_LIMIT_RECORD`, `SYSTEM_POLICY_SETTINGS`

The first recommended removal would reduce this to 16 active tables by deleting `QA_POST`.

## Core Product Decision

The approved Q&A business is:

```text
Student asks on a concrete project detail page
-> the project supervisor answers
-> everyone can read the public Q&A under that same project
-> admin may hide an item from normal project-detail views
```

This business maps to `PROJECT_QUESTION`, Module 8 project-detail Q&A endpoints, and the current admin project-level hide-only page.

The separate Support/forum-style Q&A is legacy:

```text
/student/support
/teacher/support
/api/qa/posts
QA_POST
old /api/admin/qa/posts/{postId}/moderate
```

That legacy feature is not project-bound, has its own report/masked/moderation model, and does not match the approved product semantics.

## Current Evidence For QA_POST Cleanup

Backend legacy Support/forum evidence:

- `backend/src/main/java/com/cpt202/backend/shared/controller/QaController.java`
- `backend/src/main/java/com/cpt202/backend/shared/service/QaService.java`
- `backend/src/main/java/com/cpt202/backend/entity/QaPost.java`
- `backend/src/main/java/com/cpt202/backend/repository/QaPostRepository.java`
- `backend/src/main/java/com/cpt202/backend/enums/QaPostStatus.java`
- `backend/src/main/java/com/cpt202/backend/dto/qa/QaPostRequest.java`
- `backend/src/main/java/com/cpt202/backend/dto/qa/QaPostResponse.java`
- `backend/src/main/java/com/cpt202/backend/dto/qa/QaReportRequest.java`
- `backend/src/main/java/com/cpt202/backend/dto/admin/QaModerationRequest.java`

Backend admin legacy evidence:

- `backend/src/main/java/com/cpt202/backend/module9/controller/AdminController.java` still has `POST /api/admin/qa/posts/{postId}/moderate`.
- `backend/src/main/java/com/cpt202/backend/module9/service/AdminPolicyService.java` still injects `QaPostRepository`, builds old `flaggedPosts`, and has `moderateQaPost(...)` / `toFlaggedCard(...)`.
- `backend/src/main/java/com/cpt202/backend/dto/admin/AdminDashboardResponse.java` still imports `QaPostStatus` and exposes old flagged post dashboard fields.

Backend seed/reset evidence:

- `backend/src/main/java/com/cpt202/backend/DataLoader.java` imports `QaPost`, `QaPostStatus`, and `QaPostRepository`.
- `DataLoader.RESET_TABLES` includes `QA_POST`.
- `DataLoader` seeds three `QaPost` rows and logs `qaPosts=3`.

Frontend legacy evidence:

- `frontend/cpt202-frontend/src/router/index.js` still routes `/student/support` to `StudentSupportView.vue`.
- `frontend/cpt202-frontend/src/router/index.js` still routes `/teacher/support` to `TeacherSupportView.vue`.
- `frontend/cpt202-frontend/src/views/StudentSupportView.vue` calls `/qa/posts` and `/qa/posts/{postId}/report`.
- `frontend/cpt202-frontend/src/views/TeacherSupportView.vue` calls `/qa/posts` and `/qa/posts/{postId}/report`.
- `frontend/cpt202-frontend/src/views/module9/admin/useAdminDashboard.js` still exports old `moderateQaPost(...)`.

Evidence that official project Q&A is separate and should be preserved:

- `backend/src/main/java/com/cpt202/backend/entity/ProjectQuestion.java`
- `backend/src/main/java/com/cpt202/backend/repository/ProjectQuestionRepository.java`
- `backend/src/main/java/com/cpt202/backend/module8/controller/ProjectDetailController.java`
- `backend/src/main/java/com/cpt202/backend/module8/service/ProjectDetailService.java`
- `backend/src/main/java/com/cpt202/backend/module9/controller/AdminController.java` current project Q&A routes:
  - `GET /api/admin/projects/qa`
  - `GET /api/admin/projects/{projectCode}/questions`
  - `PATCH /api/admin/projects/{projectCode}/questions/{questionId}/hide`
- `frontend/cpt202-frontend/src/views/module9/admin/AdminQaModerationView.vue`
- `backend/src/test/java/com/cpt202/backend/integration/admin/ProjectQaAdminHideIntegrationTest.java`
- `backend/src/test/java/com/cpt202/backend/integration/projectDetail/ProjectQuestionTeacherAnswerAuthorizationIntegrationTest.java`

Evidence that the Support pages are low-risk UI removals:

- Student sidebar menu in `frontend/cpt202-frontend/src/views/module2/student/StudentDashboard.vue` does not link Support.
- Teacher sidebar menu in `frontend/cpt202-frontend/src/views/module2/teacher/TeacherDashboard.vue` does not link Support.
- The routes still exist, so direct URL navigation can reach them until removed.

## Scope Rules

Do in the first implementation pass:

- Remove the legacy `QA_POST` Support/forum feature.
- Preserve official `PROJECT_QUESTION` project-detail Q&A.
- Preserve admin `/admin/qa-moderation` as project-level hide-only management over `PROJECT_QUESTION`.
- Add a `LegacySchemaPatch.dropTableIfExists("QA_POST", "drop table qa_post")` call so local H2 files are slimmed on startup.
- Update `ai_memory/database_structure_current.md` after code changes.
- Update `ai_memory/short_term.md` after verification.

Do not do in the first implementation pass:

- Do not touch Workspace tables or behavior: `PROJECT_MEMBER`, `PROJECT_CLOSURE`, `EVALUATION`.
- Do not touch Showcase/Past Showcase behavior: `PROJECT_LIKE`, `PROJECT.likes_count`, `PROJECT.poster_url`, closure poster publish fields.
- Do not remove or redesign `PROJECT_QUESTION`.
- Do not add report buttons, restore buttons, admin edit/delete/answer behavior, or a new moderation queue.
- Do not combine this with `SPECIAL_PROJECT_REQUEST`, `FAVORITE_PROJECT`, `EMERGENCY_NOTICE`, account security-question, or `APPLICATION` cleanup.
- Do not delete local `backend/data/appdb.*`, `backend/uploads/**`, `.obsidian/`, or reference folders.

## Pass 1 File Structure

Expected backend deletions:

- Delete: `backend/src/main/java/com/cpt202/backend/shared/controller/QaController.java`
- Delete: `backend/src/main/java/com/cpt202/backend/shared/service/QaService.java`
- Delete: `backend/src/main/java/com/cpt202/backend/entity/QaPost.java`
- Delete: `backend/src/main/java/com/cpt202/backend/repository/QaPostRepository.java`
- Delete: `backend/src/main/java/com/cpt202/backend/enums/QaPostStatus.java`
- Delete: `backend/src/main/java/com/cpt202/backend/dto/qa/QaPostRequest.java`
- Delete: `backend/src/main/java/com/cpt202/backend/dto/qa/QaPostResponse.java`
- Delete: `backend/src/main/java/com/cpt202/backend/dto/qa/QaReportRequest.java`
- Delete: `backend/src/main/java/com/cpt202/backend/dto/admin/QaModerationRequest.java`

Expected backend modifications:

- Modify: `backend/src/main/java/com/cpt202/backend/DataLoader.java`
- Modify: `backend/src/main/java/com/cpt202/backend/LegacySchemaPatch.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module9/controller/AdminController.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module9/service/AdminPolicyService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/dto/admin/AdminDashboardResponse.java`
- Add test: `backend/src/test/java/com/cpt202/backend/integration/admin/QaPostRetirementIntegrationTest.java`

Expected frontend deletions:

- Delete: `frontend/cpt202-frontend/src/views/StudentSupportView.vue`
- Delete: `frontend/cpt202-frontend/src/views/TeacherSupportView.vue`

Expected frontend modifications:

- Modify: `frontend/cpt202-frontend/src/router/index.js`
- Modify: `frontend/cpt202-frontend/src/views/module9/admin/useAdminDashboard.js`

Expected documentation modifications after code passes:

- Modify: `ai_memory/database_structure_current.md`
- Modify: `ai_memory/short_term.md`

## Task 1: Write RED Backend Retirement Test

**Files:**

- Add: `backend/src/test/java/com/cpt202/backend/integration/admin/QaPostRetirementIntegrationTest.java`

- [ ] **Step 1: Add a focused integration test that proves the legacy routes still exist before removal**

Use the existing login helper style from `ProjectQaAdminHideIntegrationTest.java`. The test should assert that after cleanup, these routes are gone:

```java
package com.cpt202.backend.integration.admin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class QaPostRetirementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Legacy QA_POST support/forum APIs are retired")
    void shouldRetireLegacyQaPostApis() throws Exception {
        String studentToken = loginAndGetToken("mia.wang24", "Password123!");
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        mockMvc.perform(get("/api/qa/posts")
                .header(HttpHeaders.AUTHORIZATION, bearer(studentToken)))
            .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/qa/posts")
                .header(HttpHeaders.AUTHORIZATION, bearer(studentToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Legacy support post","content":"This route should be retired."}
                    """))
            .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/qa/posts/1/report")
                .header(HttpHeaders.AUTHORIZATION, bearer(studentToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"reason":"Legacy report route should be retired."}
                    """))
            .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/admin/qa/posts/1/moderate")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"action":"APPROVE"}
                    """))
            .andExpect(status().isNotFound());
    }

    private String loginAndGetToken(String loginId, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"loginId":"%s","password":"%s"}
                    """.formatted(loginId, password)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = root.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
```

- [ ] **Step 2: Run the focused test and confirm RED**

```powershell
cd backend
.\mvnw.cmd "-Dtest=QaPostRetirementIntegrationTest" test
```

Expected before implementation: FAIL, because at least `GET /api/qa/posts` and the old admin moderation endpoint still exist.

## Task 2: Remove Legacy Backend QA_POST Code

**Files:**

- Modify/delete the backend files listed in "Pass 1 File Structure".

- [ ] **Step 1: Delete the dedicated legacy Support/forum backend surface**

Delete:

```text
backend/src/main/java/com/cpt202/backend/shared/controller/QaController.java
backend/src/main/java/com/cpt202/backend/shared/service/QaService.java
backend/src/main/java/com/cpt202/backend/entity/QaPost.java
backend/src/main/java/com/cpt202/backend/repository/QaPostRepository.java
backend/src/main/java/com/cpt202/backend/enums/QaPostStatus.java
backend/src/main/java/com/cpt202/backend/dto/qa/QaPostRequest.java
backend/src/main/java/com/cpt202/backend/dto/qa/QaPostResponse.java
backend/src/main/java/com/cpt202/backend/dto/qa/QaReportRequest.java
backend/src/main/java/com/cpt202/backend/dto/admin/QaModerationRequest.java
```

- [ ] **Step 2: Remove old admin moderation over `QaPost`**

In `AdminController.java`, remove:

```java
@PostMapping("/qa/posts/{postId}/moderate")
public Result<Void> moderateQaPost(...)
```

Also remove its `QaModerationRequest` import.

In `AdminPolicyService.java`, remove:

```text
QaPost import
QaPostStatus import
QaPostRepository import/injection/constructor parameter/assignment
flaggedPosts query in getDashboard()
moderateQaPost(...)
toFlaggedCard(...)
```

Keep the current `PROJECT_QUESTION` admin methods:

```text
getProjectQaProjects()
getProjectQuestionsForAdmin(...)
hideProjectQuestion(...)
toAdminProjectQuestion(...)
```

- [ ] **Step 3: Remove old flagged post DTOs**

In `AdminDashboardResponse.java`, remove:

```text
QaPostStatus import
flaggedPosts list field if it refers to old flagged post cards
Stats.flaggedPosts if it only counts QA_POST masked posts
FlaggedPostCard record
```

After this change, ensure all admin frontend pages still compile against the remaining dashboard fields.

- [ ] **Step 4: Remove seed/reset dependency**

In `DataLoader.java`, remove:

```text
QaPost import
QaPostStatus import
QaPostRepository import
QaPostRepository field
QaPostRepository constructor parameter
this.qaPostRepository assignment
"QA_POST" from RESET_TABLES
the three qaPostRepository.save(...) seed blocks
qaPosts=3 from the final log message
```

The final log can become:

```java
log.info(
    "Init data loaded successfully: teachers={}, students={}, projects={}, admin=1",
    savedTeachers.size(),
    studentDTOs.size(),
    projectDTOs.size()
);
```

- [ ] **Step 5: Drop old local H2 table on startup**

In `LegacySchemaPatch.java`, add after the existing retired table/column patches:

```java
dropTableIfExists("QA_POST", "drop table qa_post");
```

Expected effect: old local H2 files lose the `QA_POST` table on next backend startup, while fresh schema generation will not recreate it because the entity is gone.

- [ ] **Step 6: Run search safety checks**

```powershell
Get-ChildItem backend\src\main\java -Recurse -File | Select-String -Pattern 'QaPost|QA_POST|QaPostStatus|QaModerationRequest|/api/qa|qaPosts|flaggedPosts'
```

Expected after backend cleanup: no matches, except any intentional documentation or test mentions.

## Task 3: Remove Legacy Frontend Support Pages

**Files:**

- Modify: `frontend/cpt202-frontend/src/router/index.js`
- Modify: `frontend/cpt202-frontend/src/views/module9/admin/useAdminDashboard.js`
- Delete: `frontend/cpt202-frontend/src/views/StudentSupportView.vue`
- Delete: `frontend/cpt202-frontend/src/views/TeacherSupportView.vue`

- [ ] **Step 1: Remove student and teacher support routes**

In `router/index.js`, delete these child route entries:

```js
{ path: 'support', name: 'student-support', component: () => import('../views/StudentSupportView.vue') }
{ path: 'support', name: 'teacher-support', component: () => import('../views/TeacherSupportView.vue') }
```

Keep:

```js
{ path: 'qa-moderation', name: 'admin-qa-moderation', component: () => import('@/views/module9/admin/AdminQaModerationView.vue') }
```

- [ ] **Step 2: Delete old Support views**

Delete:

```text
frontend/cpt202-frontend/src/views/StudentSupportView.vue
frontend/cpt202-frontend/src/views/TeacherSupportView.vue
```

- [ ] **Step 3: Remove old admin composable method**

In `useAdminDashboard.js`, remove:

```js
async function moderateQaPost(postId, payload) {
  return api.post(`/admin/qa/posts/${postId}/moderate`, payload)
}
```

Also remove `moderateQaPost` from the returned object.

Keep:

```js
fetchQaProjects
fetchProjectQuestions
hideProjectQuestion
```

- [ ] **Step 4: Run frontend reference check**

```powershell
Get-ChildItem frontend\cpt202-frontend\src -Recurse -File |
  Select-String -Pattern 'student-support|teacher-support|StudentSupportView|TeacherSupportView|/qa/posts|moderateQaPost'
```

Expected after frontend cleanup: no matches.

## Task 4: Verify Backend And Frontend

**Files:**

- Test: `backend/src/test/java/com/cpt202/backend/integration/admin/QaPostRetirementIntegrationTest.java`
- Existing regression tests to keep green:
  - `backend/src/test/java/com/cpt202/backend/integration/admin/ProjectQaAdminHideIntegrationTest.java`
  - `backend/src/test/java/com/cpt202/backend/integration/projectDetail/ProjectQuestionTeacherAnswerAuthorizationIntegrationTest.java`

- [ ] **Step 1: Run focused backend tests**

```powershell
cd backend
.\mvnw.cmd "-Dtest=QaPostRetirementIntegrationTest,ProjectQaAdminHideIntegrationTest,ProjectQuestionTeacherAnswerAuthorizationIntegrationTest" test
```

Expected: all tests pass.

- [ ] **Step 2: Run backend compile**

```powershell
cd backend
.\mvnw.cmd -DskipTests compile
```

Expected: compile succeeds with no unresolved `QaPost` imports.

- [ ] **Step 3: Run frontend build**

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

Expected: build succeeds. Existing large chunk warning is acceptable if unchanged.

- [ ] **Step 4: Run whitespace/diff sanity check**

```powershell
git diff --check
```

Expected: no new whitespace errors. Existing LF-to-CRLF warnings may appear in this repository.

## Task 5: Update Memory And Database Map

**Files:**

- Modify: `ai_memory/database_structure_current.md`
- Modify: `ai_memory/short_term.md`

- [ ] **Step 1: Update current database map**

In `ai_memory/database_structure_current.md`:

- Change active entity-backed table count from 17 to 16.
- Remove `QA_POST` from the active table set.
- Remove the paragraph saying `QA_POST` is still a separate legacy Support/forum-style table.
- Add a short retired-contract note saying legacy Support/forum Q&A was removed and local H2 `QA_POST` is dropped by `LegacySchemaPatch`.

Do not alter the `PROJECT_QUESTION` official Q&A contract except to say it remains the approved Q&A table.

- [ ] **Step 2: Update short-term memory**

In `ai_memory/short_term.md`, add a recent-change entry with:

```text
2026-05-03: Removed legacy QA_POST Support/forum Q&A...
Files changed...
Verification run...
Remaining risk...
Next recommended step...
```

Use the actual verification output, not the intended commands.

## Task 6: Commit Boundary

Only if the user wants a commit:

```powershell
git status --short
git add backend/src/main/java/com/cpt202/backend/shared/controller/QaController.java `
        backend/src/main/java/com/cpt202/backend/shared/service/QaService.java `
        backend/src/main/java/com/cpt202/backend/entity/QaPost.java `
        backend/src/main/java/com/cpt202/backend/repository/QaPostRepository.java `
        backend/src/main/java/com/cpt202/backend/enums/QaPostStatus.java `
        backend/src/main/java/com/cpt202/backend/dto/qa `
        backend/src/main/java/com/cpt202/backend/dto/admin/QaModerationRequest.java `
        backend/src/main/java/com/cpt202/backend/DataLoader.java `
        backend/src/main/java/com/cpt202/backend/LegacySchemaPatch.java `
        backend/src/main/java/com/cpt202/backend/module9/controller/AdminController.java `
        backend/src/main/java/com/cpt202/backend/module9/service/AdminPolicyService.java `
        backend/src/main/java/com/cpt202/backend/dto/admin/AdminDashboardResponse.java `
        backend/src/test/java/com/cpt202/backend/integration/admin/QaPostRetirementIntegrationTest.java `
        frontend/cpt202-frontend/src/router/index.js `
        frontend/cpt202-frontend/src/views/StudentSupportView.vue `
        frontend/cpt202-frontend/src/views/TeacherSupportView.vue `
        frontend/cpt202-frontend/src/views/module9/admin/useAdminDashboard.js `
        ai_memory/database_structure_current.md `
        ai_memory/short_term.md
git commit -m "cleanup(database): remove legacy qa post support"
```

Before committing, re-run `git status --short` and confirm the staged set does not include `.obsidian/`, `backend/uploads/**`, `workspace的页面调整/`, or the pre-existing modified `workflow/DatabaseRedesign/database_audit_matrix.md` unless the user explicitly includes them.

## Later Cleanup Candidates

These are not first-pass tasks. They should each get their own evidence audit and plan.

### Candidate: `PROJECT.delegated_reviewer_account_id`

Reason to inspect later:

- No setter was found during the read-only audit.
- The old delegated reviewer feature has been retired from current user-approved scope.
- Some read paths may still exist, so deleting the field without a focused audit is unsafe.

Classification: `D_DATABASE_OR_RUNTIME_RISK` until proven unused.

### Candidate: `APPLICATION.waiting_rank` and waitlist DTO fields

Reason to inspect later:

- Backend comments indicate waiting list is unsupported.
- No active frontend waitlist UI was found in the audit summary.
- Application state machine is central, so this must be its own pass.

Classification: `D_DATABASE_OR_RUNTIME_RISK`.

### Candidate: `PROJECT_MEMBER.performance_score`

Reason to inspect later:

- It appears unused.
- It belongs to Workspace/member semantics, which the user explicitly wants to defer for now.

Classification: defer.

### Candidate: unused `ProjectStatus` enum values

Values to inspect later:

- `DRAFT`
- `CLOSED`
- `REQUESTED`
- `AGREED`

Reason to inspect later:

- They appear low priority.
- Enum cleanup can break seed data, filters, or future demos if done casually.

Classification: low-priority semantic cleanup.

### Candidate: `SYSTEM_POLICY_SETTINGS.student_population_target`

Reason to inspect later:

- It appears to be used mainly as an admin homepage denominator.
- No setting UI was found in the summary.
- Policy settings are shared by second-round and blind recruiting, so the table itself should remain.

Classification: field-level audit only.

### Candidate: `SPECIAL_PROJECT_REQUEST`

Reason to inspect later:

- It is a separate exception flow, not ordinary application or second-round submission.
- It may be product-useful, so the user should decide whether special requests still exist before any deletion.

Classification: requires product confirmation.

### Candidate: `FAVORITE_PROJECT`

Reason to inspect later:

- It is lightweight and user-visible through the project hall/favorites experience.
- It is easy to remove technically, but product value should be confirmed first.

Classification: product confirmation first.

### Candidate: `EMERGENCY_NOTICE`

Reason to inspect later:

- It is admin-enhancement behavior and not core application flow.
- It affects student/teacher notification surfaces, so removal needs admin and downstream smoke.

Classification: separate admin-flow audit.

## Recommended Multi-Window Rhythm

Use this cadence to avoid context blow-ups:

- Window 1: Read memory, run `git status --short`, implement only `QA_POST` cleanup, verify, update memory, stop.
- Window 2: Review the completed `QA_POST` diff and decide whether to commit or adjust.
- Window 3: Pick exactly one next candidate, write an evidence matrix only.
- Window 4: If the evidence is strong, implement that one candidate only.

If a window starts discovering a second unrelated cleanup, write it under "later candidates" and stop. Do not opportunistically delete it.

## Ready-To-Paste Prompt For The Next AI

```text
Please read AGENTS.md, then ai_memory/README.md, ai_memory/long_term.md, ai_memory/short_term.md, ai_memory/development_workflow.md, ai_memory/database_structure_current.md, and workflow/DatabaseRedesign/database_slimming_handoff_plan.md.

Implement only Pass 1: remove the legacy QA_POST Support/forum Q&A feature. Preserve PROJECT_QUESTION project-detail Q&A and the current admin Project Q&A hide-only page.

Follow the plan in workflow/DatabaseRedesign/database_slimming_handoff_plan.md:
1. Add the RED QaPostRetirementIntegrationTest.
2. Remove legacy backend QA_POST controller/service/entity/repository/DTO/enum/admin moderation/seed/reset references.
3. Add LegacySchemaPatch.dropTableIfExists("QA_POST", "drop table qa_post").
4. Remove frontend /student/support and /teacher/support routes and views.
5. Remove the old moderateQaPost composable method.
6. Run focused backend tests, backend compile, frontend build, and git diff --check.
7. Update ai_memory/database_structure_current.md and ai_memory/short_term.md with actual results.

Do not touch Workspace, Showcase, ProjectClosure, ProjectLike, Evaluation, ProjectMember, backend uploads, local H2 database files, .obsidian, workspace的页面调整, or workflow/DatabaseRedesign/database_audit_matrix.md unless the user explicitly approves.
```

