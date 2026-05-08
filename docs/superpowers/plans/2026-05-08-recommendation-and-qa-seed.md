# Recommendation Policy Fix + Q&A Seed + Module9 Tests Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fix INTERDISCIPLINARY_HORIZON_BROADENING to sort by cross-dept exposure, seed one demo Q&A question in DataLoader, and add two new module9 integration tests.

**Architecture:** Three independent concerns wired together: (1) backend comparator fix in module3 + mirror fix in existing module9 test, (2) DataLoader seed question using ProjectQuestionRepository, (3) two new lightweight integration tests in module9. No new endpoints or DTOs required.

**Tech Stack:** Java 21 / Spring Boot, Lombok, MockMvc, AssertJ, JUnit 5, Vue 3 + Element Plus.

---

## File map

| Action   | File                                                                                           | Purpose                                        |
|----------|-----------------------------------------------------------------------------------------------|------------------------------------------------|
| Modify   | `backend/src/main/java/com/cpt202/backend/module3/service/BrowseProjectsQuerySupport.java`   | Fix INTERDISCIPLINARY comparator               |
| Modify   | `backend/src/test/java/com/cpt202/backend/module9/AdminPolicyIntegrationTest.java`            | Mirror new comparator in existing test         |
| Modify   | `frontend/cpt202-frontend/src/views/module9/admin/AdminRecommendationView.vue`                | Update INTERDISCIPLINARY description           |
| Modify   | `backend/src/main/java/com/cpt202/backend/DataLoader.java`                                   | Add ProjectQuestionRepository + seed question  |
| Create   | `backend/src/test/java/com/cpt202/backend/module9/RecommendationPolicyIntegrationTest.java`  | Policy persistence + invalid-value tests       |
| Create   | `backend/src/test/java/com/cpt202/backend/module9/AdminQaSeedVisibilityTest.java`             | Seed question visibility tests                 |

---

## Task 1: Fix INTERDISCIPLINARY_HORIZON_BROADENING backend comparator

**Files:**
- Modify: `backend/src/main/java/com/cpt202/backend/module3/service/BrowseProjectsQuerySupport.java:481-482`

- [ ] **Step 1: Open the file and locate the method**

  In `BrowseProjectsQuerySupport.java`, find method `studentProjectComparator` at line ~479. The current INTERDISCIPLINARY branch (line 481-482) sorts by vacancy count:

  ```java
  if (policy == RecommendationPolicy.INTERDISCIPLINARY_HORIZON_BROADENING) {
      return Comparator.comparingInt(secondRoundPolicyService::vacancyCount).reversed().thenComparing(defaultComparator);
  }
  ```

- [ ] **Step 2: Replace vacancy comparator with dept-difference comparator**

  Replace those two lines with:

  ```java
  if (policy == RecommendationPolicy.INTERDISCIPLINARY_HORIZON_BROADENING) {
      String studentDept = student.getDepartment() == null ? "" : student.getDepartment();
      return Comparator
          .comparingInt((Project p) -> {
              String td = (p.getTeacher() == null || p.getTeacher().getDepartment() == null)
                  ? "" : p.getTeacher().getDepartment();
              return studentDept.equalsIgnoreCase(td) ? 1 : 0;
          })
          .thenComparing(defaultComparator);
  }
  ```

  The full method should now look like:

  ```java
  private Comparator<Project> studentProjectComparator(Student student, RecommendationPolicy policy) {
      Comparator<Project> defaultComparator = defaultProjectComparator();
      if (policy == RecommendationPolicy.INTERDISCIPLINARY_HORIZON_BROADENING) {
          String studentDept = student.getDepartment() == null ? "" : student.getDepartment();
          return Comparator
              .comparingInt((Project p) -> {
                  String td = (p.getTeacher() == null || p.getTeacher().getDepartment() == null)
                      ? "" : p.getTeacher().getDepartment();
                  return studentDept.equalsIgnoreCase(td) ? 1 : 0;
              })
              .thenComparing(defaultComparator);
      }
      if (policy == RecommendationPolicy.TECHNICAL_DEEP_DIVE) {
          return Comparator
              .comparingInt((Project project) -> overlappingSkillCount(student, project))
              .reversed()
              .thenComparing(Comparator.comparingInt(secondRoundPolicyService::vacancyCount).reversed())
              .thenComparing(defaultComparator);
      }
      return defaultComparator;
  }
  ```

- [ ] **Step 3: Verify no compile errors**

  Run: `cd backend && ./mvnw compile -q 2>&1 | tail -5`

  Expected: no output (clean compile).

---

## Task 2: Update existing AdminPolicyIntegrationTest to mirror new comparator

**Files:**
- Modify: `backend/src/test/java/com/cpt202/backend/module9/AdminPolicyIntegrationTest.java`

The test `shouldApplyRecommendationPolicyToStudentProjectOrdering` currently mirrors the old vacancy-count logic for INTERDISCIPLINARY. Two things need updating: (a) the private `projectComparator` helper, (b) the vacancy-count assertion.

- [ ] **Step 1: Update `projectComparator` method (lines ~352-367)**

  Replace the entire `projectComparator` method with:

  ```java
  private Comparator<Project> projectComparator(Account studentAccount, RecommendationPolicy policy) {
      Comparator<Project> defaultComparator = Comparator
          .comparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
          .thenComparing(Project::getProjectCode, Comparator.nullsLast(String::compareTo));
      if (policy == RecommendationPolicy.INTERDISCIPLINARY_HORIZON_BROADENING) {
          String studentDept = (studentAccount.getStudent() == null || studentAccount.getStudent().getDepartment() == null)
              ? "" : studentAccount.getStudent().getDepartment();
          return Comparator
              .comparingInt((Project p) -> {
                  String td = (p.getTeacher() == null || p.getTeacher().getDepartment() == null)
                      ? "" : p.getTeacher().getDepartment();
                  return studentDept.equalsIgnoreCase(td) ? 1 : 0;
              })
              .thenComparing(defaultComparator);
      }
      if (policy == RecommendationPolicy.TECHNICAL_DEEP_DIVE) {
          return Comparator
              .comparingInt((Project project) -> overlappingSkillCount(studentAccount, project))
              .reversed()
              .thenComparing(Comparator.comparingInt(this::vacancyCount).reversed())
              .thenComparing(defaultComparator);
      }
      return defaultComparator;
  }
  ```

- [ ] **Step 2: Update vacancy-count assertion in `shouldApplyRecommendationPolicyToStudentProjectOrdering`**

  The test block for INTERDISCIPLINARY (after setting the policy) currently asserts:
  ```java
  assertThat(vacancySortedProjects.get(0).get("capacity").asInt() - vacancySortedProjects.get(0).get("currentMembers").asInt())
      .isEqualTo(vacancyCount(expectedVacancyProject));
  ```

  Replace that single assertion line with a dept-difference assertion:
  ```java
  String studentDept = studentAccount.getStudent().getDepartment() == null
      ? "" : studentAccount.getStudent().getDepartment();
  String topTeacherDept = expectedVacancyProject.getTeacher() == null
      || expectedVacancyProject.getTeacher().getDepartment() == null
      ? "" : expectedVacancyProject.getTeacher().getDepartment();
  assertThat(topTeacherDept).isNotEqualToIgnoringCase(studentDept);
  ```

  The surrounding lines remain unchanged:
  ```java
  assertThat(vacancySortedProjects.get(0).get("projectCode").asText()).isEqualTo(expectedVacancyProject.getProjectCode());
  assertThat(vacancySortedProjects.get(0).get("title").asText()).isEqualTo(expectedVacancyProject.getTitle());
  // (new dept assertions here)
  assertThat(fetchRecommendationPolicy(studentToken)).isEqualTo("INTERDISCIPLINARY_HORIZON_BROADENING");
  ```

- [ ] **Step 3: Run the updated test to verify it passes**

  Run: `cd backend && ./mvnw test -pl . -Dtest=AdminPolicyIntegrationTest#shouldApplyRecommendationPolicyToStudentProjectOrdering -q 2>&1 | tail -15`

  Expected: `BUILD SUCCESS` with 1 test passing.

- [ ] **Step 4: Commit Tasks 1-2**

  ```bash
  git add backend/src/main/java/com/cpt202/backend/module3/service/BrowseProjectsQuerySupport.java \
          backend/src/test/java/com/cpt202/backend/module9/AdminPolicyIntegrationTest.java
  git commit -m "fix(module3): INTERDISCIPLINARY_HORIZON_BROADENING sorts by cross-dept exposure, not vacancy count"
  ```

---

## Task 3: Update frontend description for INTERDISCIPLINARY

**Files:**
- Modify: `frontend/cpt202-frontend/src/views/module9/admin/AdminRecommendationView.vue:34`

- [ ] **Step 1: Replace the INTERDISCIPLINARY description string**

  In the `options` array in `<script setup>`, find line 34:
  ```javascript
  { value: 'INTERDISCIPLINARY_HORIZON_BROADENING', label: 'Interdisciplinary Horizon Broadening', description: 'Prioritize projects with more vacancies.' },
  ```

  Replace with:
  ```javascript
  { value: 'INTERDISCIPLINARY_HORIZON_BROADENING', label: 'Interdisciplinary Horizon Broadening', description: 'Prioritize projects supervised by teachers from departments other than the student\'s own, encouraging cross-disciplinary exploration.' },
  ```

- [ ] **Step 2: Commit**

  ```bash
  git add frontend/cpt202-frontend/src/views/module9/admin/AdminRecommendationView.vue
  git commit -m "fix(admin): update INTERDISCIPLINARY description to reflect dept-based sorting"
  ```

---

## Task 4: Seed Q&A question in DataLoader

**Files:**
- Modify: `backend/src/main/java/com/cpt202/backend/DataLoader.java`

- [ ] **Step 1: Add import and field for ProjectQuestionRepository**

  Add to the import block (keep alphabetical with other repository imports):
  ```java
  import com.cpt202.backend.entity.ProjectQuestion;
  import com.cpt202.backend.repository.ProjectQuestionRepository;
  ```

  Add field after `systemPolicySettingsRepository`:
  ```java
  private final ProjectQuestionRepository projectQuestionRepository;
  ```

- [ ] **Step 2: Add constructor parameter**

  In the constructor parameter list, add after `systemPolicySettingsRepository`:
  ```java
  ProjectQuestionRepository projectQuestionRepository,
  ```

  In the constructor body, add after the `systemPolicySettingsRepository` assignment:
  ```java
  this.projectQuestionRepository = projectQuestionRepository;
  ```

- [ ] **Step 3: Track firstStudentAccount in the student loop**

  Before the student loop (line ~149), declare:
  ```java
  Account firstStudentAccount = null;
  ```

  Inside the student loop, after `accountRepository.save(studentAccount);` (line ~174), add:
  ```java
  if (firstStudentAccount == null) {
      firstStudentAccount = studentAccount;
  }
  ```

- [ ] **Step 4: Track firstSavedProject in the project loop**

  Before the project loop (line ~199), declare:
  ```java
  Project firstSavedProject = null;
  ```

  Inside the project loop, after `Project savedProject = projectRepository.save(project);` (line ~223), add:
  ```java
  if (firstSavedProject == null) {
      firstSavedProject = savedProject;
  }
  ```

- [ ] **Step 5: Save seed question after the project loop**

  After the closing `}` of the project loop (after `saveShowcaseProfileIfPresent`), add:
  ```java
  if (firstSavedProject != null && firstStudentAccount != null) {
      projectQuestionRepository.save(ProjectQuestion.builder()
          .projectCode(firstSavedProject.getProjectCode())
          .studentAccountId(firstStudentAccount.getAccountId())
          .studentName(firstStudentAccount.getStudent().getName())
          .question("Is this project open to students from other departments? I have relevant skills but come from a different school.")
          .hidden(false)
          .build());
  }
  ```

- [ ] **Step 6: Verify the complete `run()` method compiles**

  Run: `cd backend && ./mvnw compile -q 2>&1 | tail -5`

  Expected: no output (clean compile).

- [ ] **Step 7: Commit**

  ```bash
  git add backend/src/main/java/com/cpt202/backend/DataLoader.java
  git commit -m "feat(seed): add demo Q&A question in DataLoader so admin Q&A page is non-empty on fresh start"
  ```

---

## Task 5: Create RecommendationPolicyIntegrationTest

**Files:**
- Create: `backend/src/test/java/com/cpt202/backend/module9/RecommendationPolicyIntegrationTest.java`

- [ ] **Step 1: Write the test file**

  ```java
  package com.cpt202.backend.module9;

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
  class RecommendationPolicyIntegrationTest {

      @Autowired
      private MockMvc mockMvc;

      @Autowired
      private ObjectMapper objectMapper;

      @Test
      @DisplayName("POST INTERDISCIPLINARY_HORIZON_BROADENING → 200; dashboard policy reflects change")
      void shouldPersistInterdisciplinaryPolicy() throws Exception {
          String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

          mockMvc.perform(post("/api/admin/recommendation-policy")
                  .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("""
                      {"policy":"INTERDISCIPLINARY_HORIZON_BROADENING"}
                      """))
              .andExpect(status().isOk())
              .andExpect(jsonPath("$.code").value(200));

          MvcResult dashResult = mockMvc.perform(get("/api/admin/dashboard")
                  .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
              .andExpect(status().isOk())
              .andExpect(jsonPath("$.code").value(200))
              .andReturn();

          JsonNode policy = objectMapper.readTree(dashResult.getResponse().getContentAsString())
              .path("data").path("policy");
          assertThat(policy.path("recommendationPolicy").asText())
              .isEqualTo("INTERDISCIPLINARY_HORIZON_BROADENING");
      }

      @Test
      @DisplayName("POST DEFAULT → 200; dashboard policy reflects DEFAULT")
      void shouldPersistDefaultPolicy() throws Exception {
          String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

          mockMvc.perform(post("/api/admin/recommendation-policy")
                  .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("""
                      {"policy":"DEFAULT"}
                      """))
              .andExpect(status().isOk())
              .andExpect(jsonPath("$.code").value(200));

          MvcResult dashResult = mockMvc.perform(get("/api/admin/dashboard")
                  .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
              .andExpect(status().isOk())
              .andExpect(jsonPath("$.code").value(200))
              .andReturn();

          JsonNode policy = objectMapper.readTree(dashResult.getResponse().getContentAsString())
              .path("data").path("policy");
          assertThat(policy.path("recommendationPolicy").asText()).isEqualTo("DEFAULT");
      }

      @Test
      @DisplayName("POST with invalid policy value → 400 Bad Request")
      void shouldRejectInvalidPolicyValue() throws Exception {
          String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

          mockMvc.perform(post("/api/admin/recommendation-policy")
                  .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("""
                      {"policy":"DEFINITELY_NOT_A_VALID_POLICY"}
                      """))
              .andExpect(status().isBadRequest());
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

- [ ] **Step 2: Run the new test**

  Run: `cd backend && ./mvnw test -pl . -Dtest=RecommendationPolicyIntegrationTest -q 2>&1 | tail -15`

  Expected: `BUILD SUCCESS` with 3 tests passing.

- [ ] **Step 3: Commit**

  ```bash
  git add backend/src/test/java/com/cpt202/backend/module9/RecommendationPolicyIntegrationTest.java
  git commit -m "test(module9): add RecommendationPolicyIntegrationTest for policy persistence and invalid-value rejection"
  ```

---

## Task 6: Create AdminQaSeedVisibilityTest

**Files:**
- Create: `backend/src/test/java/com/cpt202/backend/module9/AdminQaSeedVisibilityTest.java`

- [ ] **Step 1: Write the test file**

  ```java
  package com.cpt202.backend.module9;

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
  class AdminQaSeedVisibilityTest {

      @Autowired
      private MockMvc mockMvc;

      @Autowired
      private ObjectMapper objectMapper;

      @Test
      @DisplayName("GET /admin/projects/qa returns at least one project with questionCount > 0 (seed question present)")
      void shouldShowSeedQuestionInQaProjectList() throws Exception {
          String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

          MvcResult result = mockMvc.perform(get("/api/admin/projects/qa")
                  .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
              .andExpect(status().isOk())
              .andExpect(jsonPath("$.code").value(200))
              .andReturn();

          JsonNode projects = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
          assertThat(projects.isArray()).isTrue();

          boolean anyWithQuestion = false;
          for (JsonNode project : projects) {
              if (project.path("questionCount").asLong() > 0) {
                  anyWithQuestion = true;
                  break;
              }
          }
          assertThat(anyWithQuestion)
              .as("At least one project should have questionCount > 0 from the seed question")
              .isTrue();
      }

      @Test
      @DisplayName("GET /admin/projects/{code}/questions returns seed question with hidden=false")
      void shouldReturnSeedQuestionAsVisibleForAdmin() throws Exception {
          String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

          MvcResult listResult = mockMvc.perform(get("/api/admin/projects/qa")
                  .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
              .andExpect(status().isOk())
              .andExpect(jsonPath("$.code").value(200))
              .andReturn();

          JsonNode projects = objectMapper.readTree(listResult.getResponse().getContentAsString()).path("data");
          String firstProjectCodeWithQuestion = null;
          for (JsonNode project : projects) {
              if (project.path("questionCount").asLong() > 0) {
                  firstProjectCodeWithQuestion = project.path("projectCode").asText();
                  break;
              }
          }
          assertThat(firstProjectCodeWithQuestion)
              .as("A project with questions must exist to run this test")
              .isNotBlank();

          MvcResult questionsResult = mockMvc.perform(get("/api/admin/projects/{projectCode}/questions",
                      firstProjectCodeWithQuestion)
                  .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
              .andExpect(status().isOk())
              .andExpect(jsonPath("$.code").value(200))
              .andReturn();

          JsonNode questions = objectMapper.readTree(questionsResult.getResponse().getContentAsString()).path("data");
          assertThat(questions.isArray()).isTrue();
          assertThat(questions.size()).isGreaterThan(0);

          boolean anyVisible = false;
          for (JsonNode question : questions) {
              if (!question.path("hidden").asBoolean(true)) {
                  anyVisible = true;
                  break;
              }
          }
          assertThat(anyVisible)
              .as("At least one question should have hidden=false (the seed question)")
              .isTrue();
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

- [ ] **Step 2: Run the new test**

  Run: `cd backend && ./mvnw test -pl . -Dtest=AdminQaSeedVisibilityTest -q 2>&1 | tail -15`

  Expected: `BUILD SUCCESS` with 2 tests passing.

- [ ] **Step 3: Run all module9 tests to verify no regressions**

  Run: `cd backend && ./mvnw test -pl . -Dtest="com.cpt202.backend.module9.*" -q 2>&1 | tail -20`

  Expected: `BUILD SUCCESS`. All module9 tests pass (including previously passing `ProjectQaAdminHideIntegrationTest`, `AdminDashboardIntegrationTest`, etc.).

- [ ] **Step 4: Commit**

  ```bash
  git add backend/src/test/java/com/cpt202/backend/module9/AdminQaSeedVisibilityTest.java
  git commit -m "test(module9): add AdminQaSeedVisibilityTest to verify seed Q&A question is present and visible on fresh start"
  ```
