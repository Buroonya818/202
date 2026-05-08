# Admin Panel Cleanup Design

**Date:** 2026-05-08  
**Scope:** Three targeted changes to the admin panel frontend (and partial backend cleanup)

---

## 1. Remove Blind Recruiting Feature

### What
Remove all UI entry points and backend endpoints for the blind recruiting toggle. The feature was scoped out and will not be implemented.

### Frontend changes
- **`AdminDashboard.vue`**: Remove `{ label: 'Blind Recruiting', path: '/admin/blind-recruiting', icon: Lock }` from `menuItems`. Remove `Lock` from the icon import if no other menu item uses it.
- **`router/index.js`**: Remove the `blind-recruiting` child route under `/admin`.
- **`AdminBlindRecruitingView.vue`**: Delete the file entirely.
- **`useAdminDashboard.js`**: Remove `toggleBlindRecruiting` function and its export. Leave `dashboard` reactive ref and `fetchDashboard` as-is (dashboard still returns `policy.blindRecruiting` from backend, which is fine to ignore).
- **`TeacherApplicationsView.vue`**: Remove any conditional block that reads `dashboard.value?.policy?.blindRecruiting` to hide student identity fields. Always render identity fields as visible.
- **`TeacherCandidateProfileView.vue`**: Same — remove `blindRecruiting` conditional, always show full applicant identity.

### Backend changes
- **`AdminController.java`**: Delete the `POST /admin/blind-recruiting` endpoint method.
- **`AdminPolicyService.java`**: Delete the `setBlindRecruiting(boolean enabled)` method.
- **`BlindRecruitingToggleRequest.java`**: Delete the DTO file.
- **`AdminDashboardResponse.PolicySnapshot`**: Keep the `blindRecruiting` field as-is to avoid a DB migration. It will simply be an unused field in the response.
- **`SystemPolicySettings` entity**: No change (retain the column to avoid migration).

### Success criteria
- "Blind Recruiting" no longer appears in the admin sidebar.
- Navigating to `/admin/blind-recruiting` results in a 404 / redirect (route removed).
- `POST /admin/blind-recruiting` returns 404 (endpoint removed).
- Teachers always see full applicant identity in review pages.

---

## 2. Fix Admin Sidebar Navigation (Q&A / Recommendation / Operation Logs)

### Symptom
Clicking the last three sidebar items (Project Q&A, Recommendation, Operation Logs) produces no URL change and no page transition. First four items (Overview, Accounts, Supplementary Round, Blind Recruiting) work normally.

### Root cause
`AdminDashboard.vue` `.sidebar` is `position: fixed` with no explicit `z-index`. Element Plus components rendered inside `.main-content` (date-pickers, selects, etc.) can create stacking contexts that paint over the lower portion of the fixed sidebar, intercepting pointer events.

### Fix
Add `z-index: 100` to `.sidebar` in `AdminDashboard.vue`. This places the sidebar above standard page content without interfering with Element Plus dialog overlays (which use z-index ≥ 2000).

```css
.sidebar {
  position: fixed; top: 0; left: 0; width: 280px; height: 100vh; background: #fffdfa;
  border-right: 1px solid #ede4da; padding: 28px 20px; overflow-y: auto;
  z-index: 100; /* fix: ensure sidebar is above main-content stacking contexts */
}
```

### Success criteria
- All seven sidebar items navigate correctly on click.
- Element Plus dialogs (emergency notice) still appear above the sidebar when active.

---

## 3. Overview Stats — Replace "X/4000" with "Students / Teachers"

### What
The "Submitted Students" big-stat card currently shows `submittedStudents / studentPopulationTarget` where `studentPopulationTarget` defaults to `4000`. Replace this with a card showing the actual registered student and teacher account counts in the format `studentAccounts / teacherAccounts` (e.g. `24 / 50`).

### Data source
`GET /admin/dashboard` already returns `summary.studentAccounts` (int) and `summary.teacherAccounts` (int). No backend changes required.

### Frontend change
In `AdminWelcomeView.vue`, modify the first `<article class="big-stat accent-red">`:

```html
<!-- Before -->
<article class="big-stat accent-red">
  <span>Submitted Students</span>
  <strong>{{ dashboard.summary?.submittedStudents || 0 }}/{{ dashboard.policy?.studentPopulationTarget || 4000 }}</strong>
  <p>{{ dashboard.summary?.applicationCount || 0 }} total applications currently stored</p>
</article>

<!-- After -->
<article class="big-stat accent-red">
  <span>Students / Teachers</span>
  <strong>{{ dashboard.summary?.studentAccounts || 0 }} / {{ dashboard.summary?.teacherAccounts || 0 }}</strong>
  <p>Registered student and teacher accounts</p>
</article>
```

### Success criteria
- The first stat card shows e.g. `24 / 50` with label "Students / Teachers".
- The number `4000` (or any `studentPopulationTarget`) never appears on the overview page.
- The second and third stat cards (Accepted Students, Projects Not Full) remain unchanged.

---

## Out of Scope
- Database migration to drop the `blind_recruiting` column.
- Any new feature development.
- Changes to non-admin routes.
