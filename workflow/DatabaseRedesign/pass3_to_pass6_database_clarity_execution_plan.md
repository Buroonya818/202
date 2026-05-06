# Pass 3 To Pass 6 Database Clarity Execution Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:subagent-driven-development` (recommended) or `superpowers:executing-plans` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Continue the database-clarity work after Pass 2 while preserving active frontend-visible behavior.

**Architecture:** Keep shared identity/state tables small and product-owned extension tables explicit. Each pass must be independently testable and committed before the next pass starts. Larger cross-role UI/API/database changes require a focused smoke test, not just build/compile.

**Tech Stack:** Spring Boot 3.5, Java 21, Spring Data JPA, H2 with `ddl-auto=update`, Vue 3, Vite, Element Plus, PowerShell verification commands.

---

## 0. Execution Rules For Every Pass

- Start each pass from a fresh read of `ai_memory/README.md`, `ai_memory/long_term.md`, `ai_memory/short_term.md`, `ai_memory/database_structure_current.md`, and this plan.
- Run `git status --short` before editing. Do not touch unrelated dirty files such as `workflow/DatabaseRedesign/database_audit_matrix.md`, generated uploads, `.obsidian/`, `test-results/`, or local reference folders.
- Implement exactly one pass, verify it, update `ai_memory/short_term.md`, stage only the files touched by that pass, then commit.
- After each schema/entity change, update `ai_memory/database_structure_current.md`.
- For broad `git diff --check`, a pre-existing whitespace issue may exist in `workflow/DatabaseRedesign/database_audit_matrix.md`. Use touched-file diff checks when that unrelated file blocks the global command.
- Do not delete active frontend-visible behavior. Remove only fields or logic that the pass proves unused or that the user has explicitly approved for retirement.

Commit rhythm:

Each pass below includes its own touched-file verification command, `git add` command, and commit message. Use the commands from the active pass, then re-run `git status --short` after the commit.

---

## Pass 3A: Fix Showcase Likes Count Semantics

**Decision already approved by user:** `PROJECT_SHOWCASE_PROFILE.likes_count` is the single display total. Seed data may contain initial fake/demo totals. Real user likes should increment/decrement that total. Do not generate fake `PROJECT_LIKE` rows.

**Database meaning after this pass:**

- `PROJECT_SHOWCASE_PROFILE.likes_count`: display/sort total, seeded from demo data and adjusted by real interactions.
- `PROJECT_LIKE`: real per-account liked-state table only, used for `liked=true/false` and duplicate prevention.

**Files:**

- Modify: `backend/src/main/java/com/cpt202/backend/module8/service/ShowcaseService.java`
- Modify or add tests: `backend/src/test/java/com/cpt202/backend/integration/flow/ProjectShowcaseProfileBoundaryIntegrationTest.java`
- Modify: `ai_memory/database_structure_current.md`
- Modify: `ai_memory/short_term.md`

- [ ] **Step 1: Write the failing likes semantics test**

Add a test that creates or uses a showcase-visible project whose profile has `likesCount = 77` and no matching `PROJECT_LIKE` rows for the test account. The test should prove this behavior:

```text
Initial showcase read: likes = 77, liked = false.
First like by the account: likes = 78, liked = true.
Second like by the same account: likes remains 78, liked = true.
Unlike by the same account: likes = 77, liked = false.
Second unlike by the same account: likes remains 77, liked = false.
```

Run:

```powershell
cd backend
.\mvnw.cmd "-Dtest=ProjectShowcaseProfileBoundaryIntegrationTest" test
```

Expected before implementation: FAIL because current `ShowcaseService.updateShowcaseLikesCount(...)` syncs the profile count to the real `PROJECT_LIKE` row count.

- [ ] **Step 2: Change like/unlike to increment/decrement the display total**

In `ShowcaseService`, replace the row-count sync logic with profile count adjustment. Use the existence check to avoid double increment/decrement:

```java
private void incrementShowcaseLikesCount(Project project) {
    ProjectShowcaseProfile profile = findOrCreateProfile(project);
    int current = profile.getLikesCount() == null ? 0 : profile.getLikesCount();
    profile.setLikesCount(current + 1);
    projectShowcaseProfileRepository.save(profile);
}

private void decrementShowcaseLikesCount(Project project) {
    ProjectShowcaseProfile profile = findOrCreateProfile(project);
    int current = profile.getLikesCount() == null ? 0 : profile.getLikesCount();
    profile.setLikesCount(Math.max(0, current - 1));
    projectShowcaseProfileRepository.save(profile);
}

private ProjectShowcaseProfile findOrCreateProfile(Project project) {
    return projectShowcaseProfileRepository.findById(project.getProjectCode())
        .orElseGet(() -> ProjectShowcaseProfile.builder().project(project).build());
}
```

The like path should call `incrementShowcaseLikesCount(project)` only inside the branch that saves a new `ProjectLike`. The unlike path should check `existsByAccountAccountIdAndProjectProjectCode(...)` first, delete only when present, and decrement only when a row was deleted.

- [ ] **Step 3: Update database documentation**

In `ai_memory/database_structure_current.md`, replace the old sentence saying likes are synced to the real row count with:

```text
PROJECT_SHOWCASE_PROFILE.likes_count is the display/sort total. Seed data may provide initial demo totals. PROJECT_LIKE stores only real account-to-project liked state. Like/unlike writes insert/delete PROJECT_LIKE for the current account and increment/decrement the display total without creating fake PROJECT_LIKE rows.
```

- [ ] **Step 4: Verify Pass 3A**

Run:

```powershell
cd backend
.\mvnw.cmd "-Dtest=ProjectShowcaseProfileBoundaryIntegrationTest,WorkspaceOutcomeIntegrationTest" test
```

Expected: PASS.

Run:

```powershell
cd backend
.\mvnw.cmd -DskipTests compile
```

Expected: PASS.

Run touched-file whitespace check:

```powershell
git diff --check -- backend/src/main/java/com/cpt202/backend/module8/service/ShowcaseService.java backend/src/test/java/com/cpt202/backend/integration/flow/ProjectShowcaseProfileBoundaryIntegrationTest.java ai_memory/database_structure_current.md ai_memory/short_term.md
```

Expected: no new whitespace errors.

- [ ] **Step 5: Commit Pass 3A**

```powershell
git add backend/src/main/java/com/cpt202/backend/module8/service/ShowcaseService.java backend/src/test/java/com/cpt202/backend/integration/flow/ProjectShowcaseProfileBoundaryIntegrationTest.java ai_memory/database_structure_current.md ai_memory/short_term.md
git commit -m "fix(showcase): preserve seeded likes display count"
```

---

## Pass 3B: Complete Resume Label And Remove Proven Legacy Application Fields

**Decision already approved by user:** Keep `APPLICATION.selected_resume_label` because it should store the human-readable resume filename/name. Do not keep showing the raw URL as the select label. `APPLICATION.selected_resume_ref` and `APPLICATION.motivation` are cleanup candidates because active behavior uses `selected_resume_url` and `cover_letter`.

**Database meaning after this pass:**

- `APPLICATION.selected_resume_url`: actual file URL used to preview/download the selected resume.
- `APPLICATION.selected_resume_label`: human-readable resume name shown in application cards and candidate review.
- `APPLICATION.cover_letter`: application reason/motivation text.
- Retired local H2 columns: `APPLICATION.selected_resume_ref`, `APPLICATION.motivation`.

**Files:**

- Modify: `backend/src/main/java/com/cpt202/backend/entity/Application.java`
- Modify: `backend/src/main/java/com/cpt202/backend/dto/flow/SubmitApplicationRequest.java`
- Modify: `backend/src/main/java/com/cpt202/backend/dto/flow/StudentDashboardResponse.java`
- Modify: `backend/src/main/java/com/cpt202/backend/dto/flow/TeacherDashboardResponse.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module4/service/StudentApplicationService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundCollectionService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module2/service/StudentDashboardQueryService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module2/service/TeacherDashboardQueryService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module3/service/BrowseProjectsQuerySupport.java`
- Modify: `backend/src/main/java/com/cpt202/backend/LegacySchemaPatch.java`
- Modify: `frontend/cpt202-frontend/src/views/module3/student/StudentHallView.vue`
- Modify: `frontend/cpt202-frontend/src/views/module3/student/StudentFavoritesView.vue`
- Modify: `frontend/cpt202-frontend/src/views/module6/teacher/TeacherCandidateProfileView.vue`
- Modify or add tests: `backend/src/test/java/com/cpt202/backend/integration/browseprojects/BrowseProjectsSmokeIntegrationTest.java`
- Modify: `ai_memory/database_structure_current.md`
- Modify: `ai_memory/short_term.md`

- [ ] **Step 1: Write the failing resume-label test**

Extend `BrowseProjectsSmokeIntegrationTest` or add a focused integration test that submits a quick application with:

```json
{
  "selectedResumeUrl": "/uploads/resumes/demo-resume.pdf",
  "selectedResumeLabel": "demo-resume.pdf",
  "motivation": "I want to join this project through the project hall quick apply flow.",
  "groupLeaderRequest": false
}
```

Assert that the saved `Application` has:

```text
selectedResumeUrl = /uploads/resumes/demo-resume.pdf
selectedResumeLabel = demo-resume.pdf
coverLetter = I want to join this project through the project hall quick apply flow.
```

Also assert the teacher dashboard application card returns both `selectedResumeUrl` and `selectedResumeLabel`.

Run:

```powershell
cd backend
.\mvnw.cmd "-Dtest=BrowseProjectsSmokeIntegrationTest" test
```

Expected before implementation: FAIL because the request/DTO flow does not persist or expose `selectedResumeLabel`.

- [ ] **Step 2: Add `selectedResumeLabel` to the submit request and response DTOs**

In `SubmitApplicationRequest`, add:

```java
private String selectedResumeLabel;
```

In `StudentDashboardResponse.ApplicationCard` and `TeacherDashboardResponse.ApplicationCard`, add:

```java
String selectedResumeLabel
```

Keep `selectedResumeUrl` unchanged.

- [ ] **Step 3: Store normalized resume label in normal and second-round submissions**

In `StudentApplicationService.submitApplication(...)`, set:

```java
.selectedResumeUrl(request.getSelectedResumeUrl().trim())
.selectedResumeLabel(resolveResumeLabel(request.getSelectedResumeLabel(), request.getSelectedResumeUrl()))
```

Add this helper in both `StudentApplicationService` and `SecondRoundCollectionService`, or place it in a small shared helper if the project already has a suitable shared utility:

```java
private String resolveResumeLabel(String requestedLabel, String selectedResumeUrl) {
    String normalizedLabel = normalizeNullableText(requestedLabel);
    if (normalizedLabel != null) {
        return normalizedLabel.length() > 100 ? normalizedLabel.substring(0, 100) : normalizedLabel;
    }
    String normalizedUrl = normalizeNullableText(selectedResumeUrl);
    if (normalizedUrl == null) {
        return null;
    }
    int slash = normalizedUrl.lastIndexOf('/');
    String fallback = slash >= 0 ? normalizedUrl.substring(slash + 1) : normalizedUrl;
    int query = fallback.indexOf('?');
    if (query >= 0) {
        fallback = fallback.substring(0, query);
    }
    int hash = fallback.indexOf('#');
    if (hash >= 0) {
        fallback = fallback.substring(0, hash);
    }
    return fallback.length() > 100 ? fallback.substring(0, 100) : fallback;
}
```

Set the same field in `SecondRoundCollectionService.submitStudentSecondRoundApplication(...)`.

- [ ] **Step 4: Expose resume label in existing mappers**

Add `.selectedResumeLabel(application.getSelectedResumeLabel())` anywhere an application card already maps `selectedResumeUrl`, especially:

```text
StudentApplicationService.toStudentApplicationCard(...)
SecondRoundCollectionService mappings if present
StudentDashboardQueryService application mappings
TeacherDashboardQueryService.toTeacherApplicationCard(...)
BrowseProjectsQuerySupport.toApplicationCard(...)
```

- [ ] **Step 5: Remove legacy entity fields and local H2 columns**

In `Application.java`, remove:

```java
private String selectedResumeRef;
private String motivation;
```

In `LegacySchemaPatch`, add:

```java
dropColumnIfExists("APPLICATION", "SELECTED_RESUME_REF", "alter table application drop column selected_resume_ref");
dropColumnIfExists("APPLICATION", "MOTIVATION", "alter table application drop column motivation");
```

Do not remove the request field named `motivation`; that is still the frontend transport name for the application reason and should continue to be stored in `cover_letter`.

- [ ] **Step 6: Update quick-apply resume selects**

In `StudentHallView.vue` and `StudentFavoritesView.vue`, change the form shape to include the label:

```js
const applicationForm = reactive({
  selectedResumeUrl: '',
  selectedResumeLabel: '',
  motivation: '',
  groupLeaderRequest: false
})
```

Build resume options from `dashboard.student.resumeMetadata` when available, then fall back to URL-derived names:

```js
function resumeFileName(url) {
  if (!url) return 'Resume'
  const clean = String(url).split(/[?#]/)[0]
  return clean.split('/').pop() || clean
}

function resumeOptions() {
  const metadata = dashboard.value.student?.resumeMetadata || []
  if (Array.isArray(metadata) && metadata.length) {
    return metadata
      .map((item) => ({
        label: item.label || item.fileName || item.name || resumeFileName(item.url || item.resumeUrl),
        value: item.url || item.resumeUrl
      }))
      .filter((item) => item.value)
  }
  return displayList(dashboard.value.student?.resumeLinks).map((url) => ({
    label: resumeFileName(url),
    value: url
  }))
}
```

Use:

```vue
<el-option
  v-for="resume in resumeOptions()"
  :key="resume.value"
  :label="resume.label"
  :value="resume.value"
/>
```

Before submit, derive the selected label:

```js
const selectedResume = resumeOptions().find((item) => item.value === applicationForm.selectedResumeUrl)
selectedResumeLabel: selectedResume?.label || resumeFileName(applicationForm.selectedResumeUrl)
```

In `TeacherCandidateProfileView.vue`, prefer the stored label in the resume header:

```js
function resumeFileName(applicationItem) {
  if (applicationItem?.selectedResumeLabel) return applicationItem.selectedResumeLabel
  const url = applicationItem?.selectedResumeUrl
  if (!url) return 'Resume Preview'
  return String(url).split(/[?#]/)[0].split('/').pop()
}
```

Then call it with the application object.

- [ ] **Step 7: Verify Pass 3B**

Run:

```powershell
cd backend
.\mvnw.cmd "-Dtest=BrowseProjectsSmokeIntegrationTest,ApplicationInterviewFlowFixIntegrationTest" test
```

Expected: PASS.

Run:

```powershell
cd backend
.\mvnw.cmd -DskipTests compile
```

Expected: PASS.

Run:

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

Expected: PASS. Existing Vite large chunk warning is acceptable if unchanged.

Focused smoke requirement: because this touches frontend quick apply and teacher candidate review, run a small API or browser smoke covering student quick apply with a named resume and teacher candidate profile display. Passing backend tests plus frontend build are enough only if the smoke environment cannot be started; record that residual risk in `ai_memory/short_term.md`.

- [ ] **Step 8: Commit Pass 3B**

```powershell
git add backend/src/main/java/com/cpt202/backend/entity/Application.java backend/src/main/java/com/cpt202/backend/dto/flow/SubmitApplicationRequest.java backend/src/main/java/com/cpt202/backend/dto/flow/StudentDashboardResponse.java backend/src/main/java/com/cpt202/backend/dto/flow/TeacherDashboardResponse.java backend/src/main/java/com/cpt202/backend/module4/service/StudentApplicationService.java backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundCollectionService.java backend/src/main/java/com/cpt202/backend/module2/service/StudentDashboardQueryService.java backend/src/main/java/com/cpt202/backend/module2/service/TeacherDashboardQueryService.java backend/src/main/java/com/cpt202/backend/module3/service/BrowseProjectsQuerySupport.java backend/src/main/java/com/cpt202/backend/LegacySchemaPatch.java frontend/cpt202-frontend/src/views/module3/student/StudentHallView.vue frontend/cpt202-frontend/src/views/module3/student/StudentFavoritesView.vue frontend/cpt202-frontend/src/views/module6/teacher/TeacherCandidateProfileView.vue backend/src/test/java/com/cpt202/backend/integration/browseprojects/BrowseProjectsSmokeIntegrationTest.java ai_memory/database_structure_current.md ai_memory/short_term.md
git commit -m "fix(application): persist selected resume label"
```

---

## Pass 4: Complete Teacher-Defined Application Questions

**Decision already approved by user:** Teacher publish-project additional questions are a real feature, not a retired feature. They belong to the student application form. Student quick apply should show them below resume selection and application reason. Teacher candidate profile second-level page should show the student's answers next to the resume/reason review.

**Current problem to fix:** `TeacherProjectPublishService` currently stores `PublishProjectRequest.additionalQuestions()` into `Project.requiredSkills`, which mixes application-form questions into core project requirements.

**Database meaning after this pass:**

- `PROJECT_APPLICATION_QUESTION`: Module 6 teacher-defined custom questions for a project application form.
- `APPLICATION_QUESTION_ANSWER`: Module 4 student answers tied to a concrete application and question.
- `PROJECT.required_skills`: project requirements/skills only, not application questions.

**Files:**

- Create: `backend/src/main/java/com/cpt202/backend/entity/ProjectApplicationQuestion.java`
- Create: `backend/src/main/java/com/cpt202/backend/entity/ApplicationQuestionAnswer.java`
- Create: `backend/src/main/java/com/cpt202/backend/repository/ProjectApplicationQuestionRepository.java`
- Create: `backend/src/main/java/com/cpt202/backend/repository/ApplicationQuestionAnswerRepository.java`
- Modify: `backend/src/main/java/com/cpt202/backend/dto/flow/PublishProjectRequest.java`
- Modify: `backend/src/main/java/com/cpt202/backend/dto/flow/SubmitApplicationRequest.java`
- Modify: `backend/src/main/java/com/cpt202/backend/dto/flow/StudentDashboardResponse.java`
- Modify: `backend/src/main/java/com/cpt202/backend/dto/flow/TeacherDashboardResponse.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module6/service/TeacherProjectPublishService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module4/service/StudentApplicationService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundCollectionService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module3/service/BrowseProjectsQuerySupport.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module2/service/TeacherDashboardQueryService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/DataLoader.java`
- Modify: `frontend/cpt202-frontend/src/views/module3/student/StudentHallView.vue`
- Modify: `frontend/cpt202-frontend/src/views/module3/student/StudentFavoritesView.vue`
- Modify: `frontend/cpt202-frontend/src/views/module6/teacher/TeacherCandidateProfileView.vue`
- Add test: `backend/src/test/java/com/cpt202/backend/integration/flow/ApplicationQuestionFlowIntegrationTest.java`
- Modify: `ai_memory/database_structure_current.md`
- Modify: `ai_memory/short_term.md`

- [ ] **Step 1: Add failing integration test for the whole question flow**

Create `ApplicationQuestionFlowIntegrationTest` that performs:

```text
Teacher publishes project with additionalQuestions:
  1. Why are you interested in this topic?
  2. What relevant experience do you have?

Assert:
  PROJECT.required_skills does not contain these questions.
  PROJECT_APPLICATION_QUESTION has two rows for the project in order.

Student quick-apply submit without answers:
  Expected 400.

Student quick-apply submit with answers:
  Expected success.
  APPLICATION_QUESTION_ANSWER has two rows tied to the application.

Teacher dashboard read:
  Application card includes additionalQuestionAnswers with question text and answer text.
```

Run:

```powershell
cd backend
.\mvnw.cmd "-Dtest=ApplicationQuestionFlowIntegrationTest" test
```

Expected before implementation: FAIL because the tables/entities and DTO fields do not exist.

- [ ] **Step 2: Add entities**

`ProjectApplicationQuestion` should use a generated `questionId`, a many-to-one `Project`, `questionText`, `sortOrder`, `required`, `createdAt`, and `updatedAt`.

Core shape:

```java
@Entity
@Table(name = "project_application_question")
public class ProjectApplicationQuestion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "question_id")
    private Long questionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_code", nullable = false)
    private Project project;

    @Column(name = "question_text", nullable = false, length = 500)
    private String questionText;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Builder.Default
    @Column(name = "required", nullable = false)
    private Boolean required = true;
}
```

`ApplicationQuestionAnswer` should use a generated `answerId`, a many-to-one `Application`, a many-to-one `ProjectApplicationQuestion`, `answerText`, `createdAt`, and `updatedAt`.

Core shape:

```java
@Entity
@Table(
    name = "application_question_answer",
    uniqueConstraints = @UniqueConstraint(name = "uk_application_question_answer", columnNames = {"application_id", "question_id"})
)
public class ApplicationQuestionAnswer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "answer_id")
    private Long answerId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private ProjectApplicationQuestion question;

    @Column(name = "answer_text", nullable = false, length = 1000)
    private String answerText;
}
```

Use existing Lombok/JPA style from nearby entities.

- [ ] **Step 3: Add repositories**

`ProjectApplicationQuestionRepository`:

```java
List<ProjectApplicationQuestion> findByProjectProjectCodeOrderBySortOrderAsc(String projectCode);
List<ProjectApplicationQuestion> findByProjectProjectCodeInOrderByProjectProjectCodeAscSortOrderAsc(Collection<String> projectCodes);
void deleteByProjectProjectCode(String projectCode);
```

`ApplicationQuestionAnswerRepository`:

```java
List<ApplicationQuestionAnswer> findByApplicationApplicationIdOrderByQuestionSortOrderAsc(Long applicationId);
List<ApplicationQuestionAnswer> findByApplicationApplicationIdIn(Collection<Long> applicationIds);
```

- [ ] **Step 4: Store publish-project questions in the new table**

In `TeacherProjectPublishService.publishProject(...)`, stop using `request.additionalQuestions()` as `requiredSkills`.

Use:

```java
.requiredSkills(List.of())
```

or a real skills input only if the frontend already provides one under a separate name. Do not treat questions as skills.

After saving the `Project`, normalize questions:

```java
List<String> questions = request.additionalQuestions() == null ? List.of() : request.additionalQuestions();
List<ProjectApplicationQuestion> rows = new ArrayList<>();
for (int i = 0; i < questions.size(); i++) {
    String text = normalizeNullableText(questions.get(i));
    if (text != null) {
        rows.add(ProjectApplicationQuestion.builder()
            .project(project)
            .questionText(text.length() > 500 ? text.substring(0, 500) : text)
            .sortOrder(rows.size())
            .required(true)
            .build());
    }
}
projectApplicationQuestionRepository.saveAll(rows);
```

- [ ] **Step 5: Expose questions to student quick-apply cards**

Add a lightweight DTO record such as:

```java
public record ApplicationQuestionCard(Long questionId, String questionText, Boolean required, Integer sortOrder) {}
```

Add `List<ApplicationQuestionCard> applicationQuestions` to the project card DTO used by `StudentHallView.vue` and `StudentFavoritesView.vue`. In `BrowseProjectsQuerySupport`, load questions for all visible project codes, group by project code, and map them into each card.

- [ ] **Step 6: Accept and validate answers on application submit**

In `SubmitApplicationRequest`, add:

```java
private List<QuestionAnswerRequest> questionAnswers;

public record QuestionAnswerRequest(Long questionId, String answerText) {}
```

In `StudentApplicationService.submitApplication(...)` and `SecondRoundCollectionService.submitStudentSecondRoundApplication(...)`:

1. Load `ProjectApplicationQuestion` rows for the project.
2. If there are required questions, require a nonblank answer for each required `questionId`.
3. Reject answers for question ids that do not belong to the project.
4. Enforce `answerText.length() <= 1000` after trimming.
5. Save `ApplicationQuestionAnswer` rows after the `Application` is saved.

Validation failure messages should be concrete, for example:

```text
Please answer all additional project questions.
Additional question answer must be at most 1000 characters.
```

- [ ] **Step 7: Return answers to teacher candidate review**

Add a response DTO record:

```java
public record ApplicationQuestionAnswerCard(Long questionId, String question, String answer) {}
```

Add `List<ApplicationQuestionAnswerCard> additionalQuestionAnswers` to `TeacherDashboardResponse.ApplicationCard`.

In `TeacherDashboardQueryService.toTeacherApplicationCard(...)`, load answers for the application and map:

```java
.additionalQuestionAnswers(answerRepository.findByApplicationApplicationIdOrderByQuestionSortOrderAsc(application.getApplicationId()).stream()
    .map(answer -> new ApplicationQuestionAnswerCard(
        answer.getQuestion().getQuestionId(),
        answer.getQuestion().getQuestionText(),
        answer.getAnswerText()
    ))
    .toList())
```

Avoid an N+1 query if this becomes visibly slow; for the first implementation, correctness and the integration test matter more.

- [ ] **Step 8: Update student quick-apply UI**

In both `StudentHallView.vue` and `StudentFavoritesView.vue`:

1. When opening the application dialog, initialize `applicationForm.questionAnswers` from the selected project's `applicationQuestions`.
2. Render these fields below the motivation textarea.
3. Submit:

```js
questionAnswers: applicationForm.questionAnswers.map((item) => ({
  questionId: item.questionId,
  answerText: item.answerText
}))
```

UI shape:

```vue
<div v-if="applicationForm.questionAnswers.length" class="additional-questions">
  <div v-for="item in applicationForm.questionAnswers" :key="item.questionId" class="question-answer">
    <label>{{ item.questionText }}</label>
    <el-input v-model="item.answerText" type="textarea" :rows="3" maxlength="1000" show-word-limit />
  </div>
</div>
```

- [ ] **Step 9: Update teacher candidate second-level page**

`TeacherCandidateProfileView.vue` already has a `profileAnswers(application)` function. Keep the section on the second-level page and make it consume only:

```js
applicationItem.additionalQuestionAnswers || []
```

Display `item.question` and `item.answer`. Keep the existing fallback empty state.

- [ ] **Step 10: Update seed reset and database docs**

In `DataLoader.RESET_TABLES`, add:

```text
APPLICATION_QUESTION_ANSWER
PROJECT_APPLICATION_QUESTION
```

Order matters: answer table before question table, both before `APPLICATION` and `PROJECT`.

Update `ai_memory/database_structure_current.md` to add the two tables and explain ownership:

```text
PROJECT_APPLICATION_QUESTION is Module 6 publish-project application-form configuration.
APPLICATION_QUESTION_ANSWER is Module 4 submitted application data tied to each application.
```

- [ ] **Step 11: Verify Pass 4**

Run:

```powershell
cd backend
.\mvnw.cmd "-Dtest=ApplicationQuestionFlowIntegrationTest,BrowseProjectsSmokeIntegrationTest,ApplicationInterviewFlowFixIntegrationTest" test
```

Expected: PASS.

Run:

```powershell
cd backend
.\mvnw.cmd -DskipTests compile
```

Expected: PASS.

Run:

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

Expected: PASS.

Focused smoke requirement: this is a larger cross-role feature. Run a local smoke covering teacher publish project with additional questions, student quick apply with answers from project hall or favorites, and teacher candidate profile displaying answers on the second-level page. Record the smoke result in `ai_memory/short_term.md`.

- [ ] **Step 12: Commit Pass 4**

```powershell
git add backend/src/main/java/com/cpt202/backend/entity/ProjectApplicationQuestion.java backend/src/main/java/com/cpt202/backend/entity/ApplicationQuestionAnswer.java backend/src/main/java/com/cpt202/backend/repository/ProjectApplicationQuestionRepository.java backend/src/main/java/com/cpt202/backend/repository/ApplicationQuestionAnswerRepository.java backend/src/main/java/com/cpt202/backend/dto/flow/PublishProjectRequest.java backend/src/main/java/com/cpt202/backend/dto/flow/SubmitApplicationRequest.java backend/src/main/java/com/cpt202/backend/dto/flow/StudentDashboardResponse.java backend/src/main/java/com/cpt202/backend/dto/flow/TeacherDashboardResponse.java backend/src/main/java/com/cpt202/backend/module6/service/TeacherProjectPublishService.java backend/src/main/java/com/cpt202/backend/module4/service/StudentApplicationService.java backend/src/main/java/com/cpt202/backend/module7/service/SecondRoundCollectionService.java backend/src/main/java/com/cpt202/backend/module3/service/BrowseProjectsQuerySupport.java backend/src/main/java/com/cpt202/backend/module2/service/TeacherDashboardQueryService.java backend/src/main/java/com/cpt202/backend/DataLoader.java frontend/cpt202-frontend/src/views/module3/student/StudentHallView.vue frontend/cpt202-frontend/src/views/module3/student/StudentFavoritesView.vue frontend/cpt202-frontend/src/views/module6/teacher/TeacherCandidateProfileView.vue backend/src/test/java/com/cpt202/backend/integration/flow/ApplicationQuestionFlowIntegrationTest.java ai_memory/database_structure_current.md ai_memory/short_term.md
git commit -m "feat(application): add project application questions"
```

---

## Pass 5: Retire Delegated Reviewer Field And Authorization

**Decision already approved by user, but execute after Pass 4:** Formally retire the half-complete delegated reviewer feature. Current code has active reads and authorization checks but no active setter. Removing it earlier would mix feature retirement into application-question work.

**Database meaning after this pass:**

- `PROJECT.delegated_reviewer_account_id` is retired.
- Only the project owner teacher can make teacher application decisions.
- Module 2 dashboard and Module 9 admin responses no longer expose delegated reviewer fields.

**Files:**

- Modify: `backend/src/main/java/com/cpt202/backend/entity/Project.java`
- Modify: `backend/src/main/java/com/cpt202/backend/dto/flow/TeacherDashboardResponse.java`
- Modify: `backend/src/main/java/com/cpt202/backend/dto/admin/AdminDashboardResponse.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module2/service/TeacherDashboardQueryService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module5/service/TeacherApplicationDecisionService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module9/service/AdminPolicyService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/LegacySchemaPatch.java`
- Add or modify tests: `backend/src/test/java/com/cpt202/backend/integration/flow/ApplicationInterviewFlowFixIntegrationTest.java`
- Modify frontend only if a fresh `rg -n "delegatedReviewer|reviewerOptions|delegated_reviewer" frontend/cpt202-frontend/src` finds active references.
- Modify: `ai_memory/database_structure_current.md`
- Modify: `ai_memory/short_term.md`

- [ ] **Step 1: Re-audit frontend/backend references**

Run:

```powershell
rg -n "delegatedReviewer|reviewerOptions|delegated_reviewer|delegated_reviewer_account_id" backend frontend/cpt202-frontend/src
```

Expected before implementation: backend references in entity, DTOs, Module 2 dashboard mapping, Module 5 authorization, and Module 9 admin mapping. Frontend should have no active dependency; if the command finds one, remove that UI dependency in this pass and include it in verification.

- [ ] **Step 2: Write failing ownership-only authorization test**

Add or extend an integration test to prove:

```text
Project owner teacher can send offer/reject.
A non-owner teacher account cannot send offer/reject.
There is no delegated reviewer exception.
```

Run:

```powershell
cd backend
.\mvnw.cmd "-Dtest=ApplicationInterviewFlowFixIntegrationTest" test
```

Expected before implementation may PASS because no setter creates delegated reviewers. If there is no way to set delegated reviewer through active APIs, manually seeding the retired field in the test before removal is acceptable for RED. After removing the field, keep the non-owner rejection assertion.

- [ ] **Step 3: Remove DTO fields and mappings**

Remove delegated reviewer fields from `TeacherDashboardResponse.ProjectCard` and `AdminDashboardResponse` project/admin cards. Remove mapping calls such as:

```java
.delegatedReviewerAccountId(project.getDelegatedReviewerAccountId())
.delegatedReviewerName(resolveAccountDisplayName(project.getDelegatedReviewerAccountId()))
```

Remove `buildReviewerOptions(...)` if it only exists for delegated reviewer setup and no active frontend uses it.

- [ ] **Step 4: Remove delegated reviewer authorization**

In `TeacherApplicationDecisionService`, replace:

```java
boolean teacherOwner = Objects.equals(project.getTeacher().getAccount().getAccountId(), accountId);
boolean delegatedReviewer = Objects.equals(project.getDelegatedReviewerAccountId(), accountId);
if (!teacherOwner && !delegatedReviewer) {
    throw new IllegalArgumentException("Only the project supervisor can decide applications");
}
```

with owner-only logic:

```java
boolean teacherOwner = Objects.equals(project.getTeacher().getAccount().getAccountId(), accountId);
if (!teacherOwner) {
    throw new IllegalArgumentException("Only the project supervisor can decide applications");
}
```

- [ ] **Step 5: Remove entity field and drop local H2 column**

In `Project.java`, remove:

```java
private Long delegatedReviewerAccountId;
```

In `LegacySchemaPatch`, add:

```java
dropColumnIfExists("PROJECT", "DELEGATED_REVIEWER_ACCOUNT_ID", "alter table project drop column delegated_reviewer_account_id");
```

- [ ] **Step 6: Verify Pass 5**

Run:

```powershell
cd backend
.\mvnw.cmd "-Dtest=ApplicationInterviewFlowFixIntegrationTest" test
```

Expected: PASS.

Run:

```powershell
cd backend
.\mvnw.cmd -DskipTests compile
```

Expected: PASS.

Run:

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

Expected: PASS.

Focused smoke requirement: this is a medium-risk authorization cleanup. Run a small API smoke or integration scenario proving the owner teacher can still decide applications and a non-owner teacher cannot. If admin DTOs changed, also smoke the affected admin page/API read.

- [ ] **Step 7: Commit Pass 5**

```powershell
git add backend/src/main/java/com/cpt202/backend/entity/Project.java backend/src/main/java/com/cpt202/backend/dto/flow/TeacherDashboardResponse.java backend/src/main/java/com/cpt202/backend/dto/admin/AdminDashboardResponse.java backend/src/main/java/com/cpt202/backend/module2/service/TeacherDashboardQueryService.java backend/src/main/java/com/cpt202/backend/module5/service/TeacherApplicationDecisionService.java backend/src/main/java/com/cpt202/backend/module9/service/AdminPolicyService.java backend/src/main/java/com/cpt202/backend/LegacySchemaPatch.java backend/src/test/java/com/cpt202/backend/integration/flow/ApplicationInterviewFlowFixIntegrationTest.java ai_memory/database_structure_current.md ai_memory/short_term.md
git commit -m "cleanup(project): retire delegated reviewer field"
```

---

## Pass 6 Optional: Replace Workspace Publication Double Boolean With Enum

**Approval gate:** Do not execute this pass unless the user explicitly approves it after Pass 5. This is clearer but medium-risk because Workspace, project detail, and Showcase all read publication state.

**Current unclear shape:**

- `PROJECT_CLOSURE.poster_publish_decision`
- `PROJECT_CLOSURE.poster_published`

These two booleans represent three states:

```text
UNDECIDED: no teacher publication/private decision yet
PUBLISHED: teacher chose Publish
PRIVATE: teacher chose Keep Private
```

**Target database meaning:**

- `PROJECT_CLOSURE.poster_publication_state`: enum/string with `UNDECIDED`, `PUBLISHED`, `PRIVATE`.

**Files:**

- Create: `backend/src/main/java/com/cpt202/backend/enums/PosterPublicationState.java`
- Modify: `backend/src/main/java/com/cpt202/backend/entity/ProjectClosure.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module8/service/WorkspaceService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module8/service/ProjectDetailService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module8/service/ShowcaseService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/LegacySchemaPatch.java`
- Modify tests: `backend/src/test/java/com/cpt202/backend/integration/flow/WorkspaceOutcomeIntegrationTest.java`
- Modify frontend only if response field names change. Prefer preserving existing JSON booleans in DTOs to avoid frontend churn.
- Modify: `ai_memory/database_structure_current.md`
- Modify: `ai_memory/short_term.md`

- [ ] **Step 1: Add RED test for tri-state behavior**

Extend `WorkspaceOutcomeIntegrationTest` to prove:

```text
Before teacher decision: state behaves as UNDECIDED and fallback showcase profile can display.
After Publish: state behaves as PUBLISHED and public detail/showcase display closure poster.
After Keep Private: state behaves as PRIVATE and public detail/showcase fallback is blocked.
```

Run:

```powershell
cd backend
.\mvnw.cmd "-Dtest=WorkspaceOutcomeIntegrationTest" test
```

Expected before implementation: PASS for behavior but no enum-backed field. The test should be adjusted during implementation to assert the enum field after it exists.

- [ ] **Step 2: Add enum and migrate entity logic**

Create:

```java
public enum PosterPublicationState {
    UNDECIDED,
    PUBLISHED,
    PRIVATE
}
```

In `ProjectClosure`, replace the two booleans with:

```java
@Enumerated(EnumType.STRING)
@Column(name = "poster_publication_state", nullable = false, length = 20)
private PosterPublicationState posterPublicationState = PosterPublicationState.UNDECIDED;
```

Keep response DTOs backward-compatible if frontend currently expects booleans:

```java
boolean posterPublished = closure.getPosterPublicationState() == PosterPublicationState.PUBLISHED;
Boolean posterPublishDecision = switch (closure.getPosterPublicationState()) {
    case PUBLISHED -> Boolean.TRUE;
    case PRIVATE -> Boolean.FALSE;
    case UNDECIDED -> null;
};
```

- [ ] **Step 3: Backfill and drop old local H2 columns**

In `LegacySchemaPatch`, backfill:

```sql
update project_closure
set poster_publication_state =
    case
        when poster_published = true then 'PUBLISHED'
        when poster_publish_decision = false and poster_published = false then 'PRIVATE'
        else 'UNDECIDED'
    end
where poster_publication_state is null
```

Then drop:

```java
dropColumnIfExists("PROJECT_CLOSURE", "POSTER_PUBLISH_DECISION", "alter table project_closure drop column poster_publish_decision");
dropColumnIfExists("PROJECT_CLOSURE", "POSTER_PUBLISHED", "alter table project_closure drop column poster_published");
```

- [ ] **Step 4: Verify Pass 6**

Run:

```powershell
cd backend
.\mvnw.cmd "-Dtest=WorkspaceOutcomeIntegrationTest,ProjectShowcaseProfileBoundaryIntegrationTest" test
```

Expected: PASS.

Run:

```powershell
cd backend
.\mvnw.cmd -DskipTests compile
```

Expected: PASS.

Run:

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

Expected: PASS.

Focused smoke requirement: this is a larger Workspace/Showcase state migration. Run accepted-student Workspace entry, teacher Workspace publish/private decision, project detail visibility, and Showcase visibility.

- [ ] **Step 5: Commit Pass 6**

```powershell
git add backend/src/main/java/com/cpt202/backend/enums/PosterPublicationState.java backend/src/main/java/com/cpt202/backend/entity/ProjectClosure.java backend/src/main/java/com/cpt202/backend/module8/service/WorkspaceService.java backend/src/main/java/com/cpt202/backend/module8/service/ProjectDetailService.java backend/src/main/java/com/cpt202/backend/module8/service/ShowcaseService.java backend/src/main/java/com/cpt202/backend/LegacySchemaPatch.java backend/src/test/java/com/cpt202/backend/integration/flow/WorkspaceOutcomeIntegrationTest.java ai_memory/database_structure_current.md ai_memory/short_term.md
git commit -m "refactor(workspace): model poster publication state"
```

---

## Ready-To-Paste Prompt For The Next Implementation Session

```text
Please implement workflow/DatabaseRedesign/pass3_to_pass6_database_clarity_execution_plan.md one pass at a time.

Start with Pass 3A only. After each pass: run the verification listed for that pass, update ai_memory/short_term.md, stage only touched files, and commit with the specified commit message. Do not begin the next pass until the previous pass is committed.

Preserve active frontend-visible behavior. Do not touch unrelated dirty/generated files. Larger passes, especially Pass 4 and optional Pass 6, require focused smoke tests in addition to backend/frontend build checks.

Current approved product decisions:
- Showcase likes use one display likes_count seeded from demo data; PROJECT_LIKE stores only real per-account liked state.
- selected_resume_label must be kept and used as the human-readable resume name.
- APPLICATION.selected_resume_ref and APPLICATION.motivation may be removed after tests prove active behavior uses selected_resume_url and cover_letter.
- Teacher additional application questions are real product behavior and must be completed with PROJECT_APPLICATION_QUESTION and APPLICATION_QUESTION_ANSWER.
- delegated_reviewer_account_id should be retired later in Pass 5.
- Workspace publication enum is optional and must wait for explicit user approval.
```
