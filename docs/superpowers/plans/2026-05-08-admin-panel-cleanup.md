# Admin Panel Cleanup Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Remove the Blind Recruiting feature, fix sidebar navigation click-blocking, and update the Overview stats card.

**Architecture:** Pure code deletion + two small edits. No new files. No DB migration. All changes are self-contained in their own task and commit.

**Tech Stack:** Vue 3 (Composition API, `<script setup>`), Vue Router 4, Element Plus, Spring Boot (Java 21, Jakarta), Lombok

---

## File Map

| File | Change |
|---|---|
| `frontend/cpt202-frontend/src/views/module9/admin/AdminDashboard.vue` | Remove Blind Recruiting menu item + Lock import; fix sidebar z-index |
| `frontend/cpt202-frontend/src/router/index.js` | Remove blind-recruiting route |
| `frontend/cpt202-frontend/src/views/module9/admin/AdminBlindRecruitingView.vue` | **Delete** |
| `frontend/cpt202-frontend/src/views/module9/admin/useAdminDashboard.js` | Remove `toggleBlindRecruiting` |
| `frontend/cpt202-frontend/src/views/module5/teacher/TeacherApplicationsView.vue` | Simplify `maskName()` and `academicLine()` |
| `frontend/cpt202-frontend/src/views/module6/teacher/TeacherCandidateProfileView.vue` | Simplify `maskName()` and `academicLine()` |
| `frontend/cpt202-frontend/src/views/module9/admin/AdminWelcomeView.vue` | Change first stat card |
| `backend/src/main/java/com/cpt202/backend/module9/controller/AdminController.java` | Remove `toggleBlindRecruiting` endpoint |
| `backend/src/main/java/com/cpt202/backend/module9/service/AdminPolicyService.java` | Remove `setBlindRecruiting` method |
| `backend/src/main/java/com/cpt202/backend/dto/admin/BlindRecruitingToggleRequest.java` | **Delete** |

---

## Task 1: Remove Blind Recruiting from Admin Frontend

**Files:**
- Modify: `frontend/cpt202-frontend/src/views/module9/admin/AdminDashboard.vue`
- Modify: `frontend/cpt202-frontend/src/router/index.js`
- Delete: `frontend/cpt202-frontend/src/views/module9/admin/AdminBlindRecruitingView.vue`

- [ ] **Step 1: Remove the Blind Recruiting menu item and Lock icon from AdminDashboard.vue**

In `AdminDashboard.vue` line 46, remove `Lock` from the import (it's only used for the Blind Recruiting menu item):

```javascript
// line 46 — before:
import { Connection, Document, Lock, Promotion, Search, Setting, SwitchButton, UserFilled } from '@element-plus/icons-vue'

// after:
import { Connection, Document, Promotion, Search, Setting, SwitchButton, UserFilled } from '@element-plus/icons-vue'
```

In `AdminDashboard.vue` lines 56–64, remove the `Blind Recruiting` entry from `menuItems`:

```javascript
const menuItems = [
  { label: 'Overview', path: '/admin/overview', icon: Setting },
  { label: 'Accounts', path: '/admin/accounts', icon: UserFilled },
  { label: 'Supplementary Round', path: '/admin/second-round', icon: SwitchButton },
  { label: 'Project Q&A', path: '/admin/qa-moderation', icon: Connection },
  { label: 'Recommendation', path: '/admin/recommendation', icon: Promotion },
  { label: 'Operation Logs', path: '/admin/logs', icon: Document }
]
```

- [ ] **Step 2: Remove the blind-recruiting route from router/index.js**

In `frontend/cpt202-frontend/src/router/index.js` around line 92, delete this line:

```javascript
// DELETE this line:
{ path: 'blind-recruiting', name: 'admin-blind-recruiting', component: () => import('@/views/module9/admin/AdminBlindRecruitingView.vue') },
```

- [ ] **Step 3: Delete the AdminBlindRecruitingView.vue file**

```bash
rm "frontend/cpt202-frontend/src/views/module9/admin/AdminBlindRecruitingView.vue"
```

- [ ] **Step 4: Commit**

```bash
git add frontend/cpt202-frontend/src/views/module9/admin/AdminDashboard.vue
git add frontend/cpt202-frontend/src/router/index.js
git rm frontend/cpt202-frontend/src/views/module9/admin/AdminBlindRecruitingView.vue
git commit -m "feat(admin): remove blind recruiting menu item, route, and view"
```

---

## Task 2: Remove toggleBlindRecruiting from Composable and Clean Up Teacher Views

**Files:**
- Modify: `frontend/cpt202-frontend/src/views/module9/admin/useAdminDashboard.js`
- Modify: `frontend/cpt202-frontend/src/views/module5/teacher/TeacherApplicationsView.vue`
- Modify: `frontend/cpt202-frontend/src/views/module6/teacher/TeacherCandidateProfileView.vue`

- [ ] **Step 1: Remove toggleBlindRecruiting from useAdminDashboard.js**

Delete lines 24–26 (the `toggleBlindRecruiting` function):
```javascript
// DELETE these lines:
  async function toggleBlindRecruiting(enabled) {
    return api.post('/admin/blind-recruiting', { enabled })
  }
```

In the `return` block (around line 74), remove `toggleBlindRecruiting` from the exported object:
```javascript
// Before (excerpt):
  return {
    dashboard,
    operationLogs,
    qaProjects,
    projectQuestions,
    fetchDashboard,
    deleteAccount,
    initializeSecondRound,
    toggleBlindRecruiting,   // ← DELETE this line
    updateRecommendationPolicy,
    ...
  }
```

- [ ] **Step 2: Simplify maskName and academicLine in TeacherApplicationsView.vue**

Lines 437–448 currently have `blindRecruiting` guards. Replace both functions with the always-visible versions:

```javascript
// lines 437–442 — replace maskName:
function maskName(application) {
  return application.student?.name || 'Anonymous Candidate'
}

// lines 444–448 — replace academicLine:
function academicLine(student = {}) {
  return [student.department, student.major, student.grade].filter(Boolean).join(' / ') || 'Academic profile missing'
}
```

- [ ] **Step 3: Simplify maskName and academicLine in TeacherCandidateProfileView.vue**

Lines 168–179 — same pattern. Replace both functions:

```javascript
// lines 168–172 — replace maskName:
function maskName(applicationItem) {
  return applicationItem.student?.name || 'Anonymous Candidate'
}

// lines 175–179 — replace academicLine:
function academicLine(student = {}) {
  return [student.department, student.major, student.grade].filter(Boolean).join(' / ') || 'Academic profile missing'
}
```

- [ ] **Step 4: Commit**

```bash
git add frontend/cpt202-frontend/src/views/module9/admin/useAdminDashboard.js
git add frontend/cpt202-frontend/src/views/module5/teacher/TeacherApplicationsView.vue
git add frontend/cpt202-frontend/src/views/module6/teacher/TeacherCandidateProfileView.vue
git commit -m "feat(admin): remove toggleBlindRecruiting; teacher views always show full identity"
```

---

## Task 3: Remove Blind Recruiting Backend Endpoint

**Files:**
- Modify: `backend/src/main/java/com/cpt202/backend/module9/controller/AdminController.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module9/service/AdminPolicyService.java`
- Delete: `backend/src/main/java/com/cpt202/backend/dto/admin/BlindRecruitingToggleRequest.java`

- [ ] **Step 1: Remove the endpoint from AdminController.java**

Delete the import and the entire endpoint method. In `AdminController.java`:

Remove this import (around line 5):
```java
// DELETE:
import com.cpt202.backend.dto.admin.BlindRecruitingToggleRequest;
```

Delete the entire endpoint method (lines 62–66):
```java
// DELETE this entire method:
@PostMapping("/blind-recruiting")
public Result<Void> toggleBlindRecruiting(HttpServletRequest request, @Valid @RequestBody BlindRecruitingToggleRequest body) {
    ensureAdmin(request);
    return adminPolicyService.setBlindRecruiting(Boolean.TRUE.equals(body.getEnabled()));
}
```

- [ ] **Step 2: Remove setBlindRecruiting from AdminPolicyService.java**

Delete the entire `setBlindRecruiting` method (lines 317–323):
```java
// DELETE this entire method:
@Transactional
public Result<Void> setBlindRecruiting(boolean enabled) {
    SystemPolicySettings settings = getSettings();
    settings.setBlindRecruiting(enabled);
    systemPolicySettingsRepository.save(settings);
    return Result.success("Blind recruiting policy updated", null);
}
```

- [ ] **Step 3: Delete the DTO file**

```bash
rm "backend/src/main/java/com/cpt202/backend/dto/admin/BlindRecruitingToggleRequest.java"
```

- [ ] **Step 4: Run backend tests to verify nothing breaks**

```bash
cd backend
./mvnw test -pl . -Dtest="AdminDashboardIntegrationTest" -q
```

Expected: BUILD SUCCESS (the dashboard test doesn't test the blind-recruiting toggle endpoint).

Then run the full suite to check nothing else broke:
```bash
./mvnw test -q
```

Expected: BUILD SUCCESS

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/cpt202/backend/module9/controller/AdminController.java
git add backend/src/main/java/com/cpt202/backend/module9/service/AdminPolicyService.java
git rm backend/src/main/java/com/cpt202/backend/dto/admin/BlindRecruitingToggleRequest.java
git commit -m "feat(admin): remove POST /admin/blind-recruiting endpoint and service method"
```

---

## Task 4: Fix Admin Sidebar Navigation (z-index)

**Files:**
- Modify: `frontend/cpt202-frontend/src/views/module9/admin/AdminDashboard.vue` (CSS section)

- [ ] **Step 1: Add z-index to .sidebar**

In `AdminDashboard.vue` around line 92, the `.sidebar` rule currently reads:
```css
.sidebar {
  position: fixed; top: 0; left: 0; width: 280px; height: 100vh; background: #fffdfa;
  border-right: 1px solid #ede4da; padding: 28px 20px; overflow-y: auto;
}
```

Add `z-index: 100`:
```css
.sidebar {
  position: fixed; top: 0; left: 0; width: 280px; height: 100vh; background: #fffdfa;
  border-right: 1px solid #ede4da; padding: 28px 20px; overflow-y: auto;
  z-index: 100;
}
```

- [ ] **Step 2: Verify in browser**

Start the dev server:
```bash
cd frontend/cpt202-frontend
npm run dev
```

Log in as admin, then click all seven sidebar items in order. Verify:
- All items navigate (URL changes in address bar)
- Project Q&A, Recommendation, and Operation Logs now respond to clicks
- Element Plus dialogs (emergency notice, if active) still appear above the sidebar

- [ ] **Step 3: Commit**

```bash
git add frontend/cpt202-frontend/src/views/module9/admin/AdminDashboard.vue
git commit -m "fix(admin): add z-index to sidebar to fix click-blocking on lower menu items"
```

---

## Task 5: Fix Overview Stats Card

**Files:**
- Modify: `frontend/cpt202-frontend/src/views/module9/admin/AdminWelcomeView.vue`

- [ ] **Step 1: Update the first big-stat card**

In `AdminWelcomeView.vue` lines 16–20, the first stat card currently reads:
```html
<article class="big-stat accent-red">
  <span>Submitted Students</span>
  <strong>{{ dashboard.summary?.submittedStudents || 0 }}/{{ dashboard.policy?.studentPopulationTarget || 4000 }}</strong>
  <p>{{ dashboard.summary?.applicationCount || 0 }} total applications currently stored</p>
</article>
```

Replace with:
```html
<article class="big-stat accent-red">
  <span>Students / Teachers</span>
  <strong>{{ dashboard.summary?.studentAccounts || 0 }} / {{ dashboard.summary?.teacherAccounts || 0 }}</strong>
  <p>Registered student and teacher accounts</p>
</article>
```

- [ ] **Step 2: Verify in browser**

On the Overview page, the first stat card should now show e.g. `24 / 50` with label "Students / Teachers". The number `4000` must not appear anywhere on the page.

- [ ] **Step 3: Commit**

```bash
git add frontend/cpt202-frontend/src/views/module9/admin/AdminWelcomeView.vue
git commit -m "fix(admin): overview first stat shows student/teacher account counts instead of X/4000"
```
