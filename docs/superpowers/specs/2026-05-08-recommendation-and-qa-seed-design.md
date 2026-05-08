# Recommendation Policy Fix + Q&A Seed Data Design

**Date:** 2026-05-08

---

## 1. Fix INTERDISCIPLINARY_HORIZON_BROADENING

### Problem
The policy name implies cross-department exposure. The implementation sorts by vacancy count — behaviour that has nothing to do with interdisciplinary discovery.

### Backend change
**File:** `backend/src/main/java/com/cpt202/backend/module3/service/BrowseProjectsQuerySupport.java`  
**Method:** `studentProjectComparator` (line ~481)

Replace the vacancy-based comparator with a department-difference comparator:

```java
if (policy == RecommendationPolicy.INTERDISCIPLINARY_HORIZON_BROADENING) {
    String studentDept = student.getDepartment() == null ? "" : student.getDepartment();
    return Comparator
        .comparingInt((Project p) -> {
            String td = (p.getTeacher() == null || p.getTeacher().getDepartment() == null)
                ? "" : p.getTeacher().getDepartment();
            return studentDept.equalsIgnoreCase(td) ? 1 : 0; // 0 = different dept → sort first
        })
        .thenComparing(defaultComparator);
}
```

Null safety: both `student.getDepartment()` and `teacher.getDepartment()` are null-guarded by coercing to `""`. A student with no department set gets no cross-department boost (both sides equal `""`), which is acceptable.

### Frontend change
**File:** `frontend/cpt202-frontend/src/views/module9/admin/AdminRecommendationView.vue`  
Update the `options` array entry for `INTERDISCIPLINARY_HORIZON_BROADENING`:

```javascript
{
  value: 'INTERDISCIPLINARY_HORIZON_BROADENING',
  label: 'Interdisciplinary Horizon Broadening',
  description: 'Prioritize projects supervised by teachers from departments other than the student\'s own, encouraging cross-disciplinary exploration.'
}
```

### Success criteria
- Student from department A sees department B/C/D projects ranked above department A projects.
- Student with no department sees no change from DEFAULT order.
- TECHNICAL_DEEP_DIVE and DEFAULT policies are unaffected.
- Existing module3 browse tests continue to pass (no tests assert specific INTERDISCIPLINARY ordering).

---

## 2. Seed Q&A Question in DataLoader

### Problem
Admin Q&A page is empty on a fresh backend start — nothing to demonstrate or moderate.

### Approach
Add one visible (hidden=false), unanswered question to the first available project, attributed to the first student account. The question is generic enough to survive any seed data reshuffling.

### DataLoader change
**File:** `backend/src/main/java/com/cpt202/backend/DataLoader.java`

- Add `ProjectQuestionRepository` as constructor dependency.
- After the project save loop, identify `firstSavedProject` (the first item saved in the loop).
- Track `firstStudentAccount` (the first Account saved for the first student).
- Save one `ProjectQuestion`:
  ```java
  ProjectQuestion.builder()
      .projectCode(firstSavedProject.getProjectCode())
      .studentAccountId(firstStudentAccount.getAccountId())
      .studentName(firstStudentAccount.getStudent().getName())
      .question("Is this project open to students from other departments? I have relevant skills but come from a different school.")
      .hidden(false)
      .build()
  ```
- Guard: only save if both `firstSavedProject` and `firstStudentAccount` are non-null (they always will be given current seed data, but defensive coding prevents startup crash if seed data is stripped to zero projects/students).

### Success criteria
- Admin navigates to Project Q&A and immediately sees one project with questionCount ≥ 1.
- The question text is visible and the admin can hide it using the existing hide button.
- Existing `ProjectQaAdminHideIntegrationTest` continues to pass (it creates its own questions).

---

## 3. Module9 Integration Tests

### New test: `RecommendationPolicyIntegrationTest`
**File:** `backend/src/test/java/com/cpt202/backend/module9/RecommendationPolicyIntegrationTest.java`

Tests:
1. `POST /admin/recommendation-policy` with `INTERDISCIPLINARY_HORIZON_BROADENING` → 200, then `GET /admin/dashboard` returns `policy.recommendationPolicy == INTERDISCIPLINARY_HORIZON_BROADENING`.
2. `POST /admin/recommendation-policy` with `DEFAULT` → 200, then `GET /admin/dashboard` returns `policy.recommendationPolicy == DEFAULT`.
3. `POST /admin/recommendation-policy` with an invalid value → 400 Bad Request.

### New test: `AdminQaSeedVisibilityTest`
**File:** `backend/src/test/java/com/cpt202/backend/module9/AdminQaSeedVisibilityTest.java`

Tests:
1. `GET /admin/projects/qa` after startup returns at least one project with `questionCount > 0` (seed question is present).
2. `GET /admin/projects/{firstProjectCode}/questions` returns at least one question with `hidden == false` (the seed question is visible by default).

Both tests follow the existing `@SpringBootTest @AutoConfigureMockMvc @Transactional` pattern and reuse `loginAndGetToken("ADMIN", "Xjtu2026!")`.

---

## Out of Scope
- Changing any other sorting policy behaviour.
- Adding more than one seed Q&A question.
- Module3 test changes (existing tests remain unmodified).
