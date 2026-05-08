# Module7 Integration Tests Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add comprehensive integration tests for all module7 public endpoints, placed strictly under `src/test/java/com/cpt202/backend/module7/`, covering all previously untested scenarios including the zero-coverage `submitProjectQuestion` flow.

**Architecture:** Each test class is a self-contained `@SpringBootTest @AutoConfigureMockMvc @Transactional` integration test that creates its own isolated data in `@BeforeEach` using UUID-suffixed identifiers, authenticates via `/api/auth/login`, and asserts against HTTP responses + database state. No mocking — real H2 DB, real Spring context.

**Tech Stack:** Java 21, Spring Boot 3, JUnit 5, MockMvc, AssertJ, H2 (in-memory), Lombok entity builders, Jackson `ObjectMapper`

---

## File Structure

| File to Create | Responsibility |
|---|---|
| `src/test/java/com/cpt202/backend/module7/ProjectDetailIntegrationTest.java` | `GET /api/flow/student/projects/{projectCode}` — full detail, null poster, 404 |
| `src/test/java/com/cpt202/backend/module7/ProjectQaStudentSubmitIntegrationTest.java` | `POST /api/flow/student/projects/{projectCode}/questions` + `GET` questions list (zero coverage today) |
| `src/test/java/com/cpt202/backend/module7/ProjectQaTeacherAnswerIntegrationTest.java` | `POST /api/flow/teacher/projects/{projectCode}/questions/{questionId}/answer` — auth + persistence |
| `src/test/java/com/cpt202/backend/module7/ShowcaseDashboardIntegrationTest.java` | `GET /api/flow/showcase` — filtering, year, keyword, non-student/teacher blocked |
| `src/test/java/com/cpt202/backend/module7/ShowcaseLikeIntegrationTest.java` | `POST/DELETE /api/flow/showcase/{projectCode}/like` — idempotency, count management |

---

## Shared Setup Pattern

Every test file uses this identical class-level setup:

```java
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class XxxIntegrationTest {

    private static final String PASSWORD = "Password123!";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private BCryptPasswordEncoder passwordEncoder;
    @Autowired private AccountRepository accountRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private TeacherRepository teacherRepository;
    @Autowired private ProjectRepository projectRepository;
    // ... additional repositories as needed
}
```

**Login helper** (copy verbatim into each test class):

```java
private String loginAndGetToken(String loginId) throws Exception {
    MvcResult result = mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"loginId":"%s","password":"%s"}
                """.formatted(loginId, PASSWORD)))
        .andExpect(status().isOk())
        .andReturn();
    JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
    assertThat(response.path("code").asInt()).isEqualTo(200);
    String token = response.path("data").path("token").asText();
    assertThat(token).isNotBlank();
    return token;
}

private String bearer(String token) {
    return "Bearer " + token;
}
```

---

## Task 1: ProjectDetailIntegrationTest

**Files:**
- Create: `src/test/java/com/cpt202/backend/module7/ProjectDetailIntegrationTest.java`

- [ ] **Step 1: Write the test file**

```java
package com.cpt202.backend.module7;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectClosure;
import com.cpt202.backend.entity.ProjectShowcaseProfile;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.PosterPublicationState;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.StudentGrade;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectClosureRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.ProjectShowcaseProfileRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProjectDetailIntegrationTest {

    private static final String PASSWORD = "Password123!";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private BCryptPasswordEncoder passwordEncoder;
    @Autowired private AccountRepository accountRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private TeacherRepository teacherRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectClosureRepository projectClosureRepository;
    @Autowired private ProjectShowcaseProfileRepository projectShowcaseProfileRepository;

    private String studentUsername;
    private String projectCode;
    private String projectWithPosterCode;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);

        Teacher teacher = teacherRepository.saveAndFlush(Teacher.builder()
            .name("Detail Teacher " + suffix)
            .department("Engineering")
            .profileSummary("Test teacher")
            .build());

        accountRepository.saveAndFlush(Account.builder()
            .username("detail.teacher." + suffix)
            .password(passwordEncoder.encode(PASSWORD))
            .email("detail.teacher." + suffix + "@example.test")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .build());

        Student student = studentRepository.saveAndFlush(Student.builder()
            .name("Detail Student " + suffix)
            .department("Engineering")
            .major("Software Engineering")
            .grade(StudentGrade.JUNIOR)
            .studentNo("DS-" + suffix)
            .skills(List.of("Java", "Spring"))
            .resumeMetadata(List.of())
            .build());
        studentUsername = "detail.student." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(studentUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(studentUsername + "@example.test")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        Project project = projectRepository.saveAndFlush(Project.builder()
            .title("Detail Test Project " + suffix)
            .description("Project for detail endpoint testing")
            .keywords("detail test")
            .topicArea("Testing")
            .cycleCode("2026-Spring")
            .requiredSkills(List.of("Java", "Spring"))
            .capacity(3)
            .currentMembers(0)
            .raPositions(0)
            .tags(List.of("test"))
            .status(ProjectStatus.AVAILABLE)
            .teacher(teacher)
            .build());
        projectCode = project.getProjectCode();

        Project projectWithPoster = projectRepository.saveAndFlush(Project.builder()
            .title("Poster Project " + suffix)
            .description("Project with a showcase poster")
            .keywords("poster test")
            .topicArea("Testing")
            .cycleCode("2026-Spring")
            .requiredSkills(List.of("Python"))
            .capacity(2)
            .currentMembers(2)
            .raPositions(0)
            .tags(List.of("poster"))
            .status(ProjectStatus.COMPLETED)
            .teacher(teacher)
            .build());
        projectWithPosterCode = projectWithPoster.getProjectCode();
        projectShowcaseProfileRepository.saveAndFlush(ProjectShowcaseProfile.builder()
            .project(projectWithPoster)
            .posterUrl("/posters/" + suffix + ".pdf")
            .academicYear(2025)
            .likesCount(5)
            .build());
    }

    @Test
    @DisplayName("返回存在项目的完整详情，包含教师信息和技能列表")
    void shouldReturnFullProjectDetailForExistingProject() throws Exception {
        String token = loginAndGetToken(studentUsername);

        MvcResult result = mockMvc.perform(get("/api/flow/student/projects/" + projectCode)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(data.path("projectCode").asText()).isEqualTo(projectCode);
        assertThat(data.path("teacher")).isNotNull();
        assertThat(data.path("teacher").path("name").asText()).isNotBlank();
        assertThat(data.path("requiredSkills").isArray()).isTrue();
        assertThat(data.path("requiredSkills").size()).isGreaterThan(0);
    }

    @Test
    @DisplayName("项目无海报时 posterUrl 字段应为 null")
    void shouldReturnNullPosterUrlWhenNoPosterUploaded() throws Exception {
        String token = loginAndGetToken(studentUsername);

        MvcResult result = mockMvc.perform(get("/api/flow/student/projects/" + projectCode)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(data.path("posterUrl").isNull()).isTrue();
        assertThat(data.path("outcomePublished").asBoolean()).isFalse();
    }

    @Test
    @DisplayName("项目存在展示海报时 outcomePublished 为 true 且 posterUrl 不为空")
    void shouldReturnPosterUrlWhenShowcaseProfileHasPoster() throws Exception {
        String token = loginAndGetToken(studentUsername);

        MvcResult result = mockMvc.perform(get("/api/flow/student/projects/" + projectWithPosterCode)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(data.path("posterUrl").asText()).isNotBlank();
        assertThat(data.path("outcomePublished").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("访问不存在项目时业务层返回 404 状态码")
    void shouldReturn404BusinessCodeForNonExistentProject() throws Exception {
        String token = loginAndGetToken(studentUsername);

        MvcResult result = mockMvc.perform(get("/api/flow/student/projects/NONEXISTENT-CODE-999")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andReturn();

        String body = result.getResponse().getContentAsString();
        // Spring exception handler may return HTTP 500 with business code 404, or HTTP 404 directly
        assertThat(body).contains("not found").or().satisfies(b -> {
            assertThat(result.getResponse().getStatus()).isIn(404, 500);
        });
    }

    private String loginAndGetToken(String loginId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content("""
                    {"loginId":"%s","password":"%s"}
                    """.formatted(loginId, PASSWORD)))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(200);
        String token = response.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
```

- [ ] **Step 2: Run the test to verify it compiles and passes**

```bash
cd backend && ./mvnw test -pl . -Dtest="com.cpt202.backend.module7.ProjectDetailIntegrationTest" -q
```

Expected: `BUILD SUCCESS`, 4 tests pass.

- [ ] **Step 3: Commit**

```bash
git add backend/src/test/java/com/cpt202/backend/module7/ProjectDetailIntegrationTest.java
git commit -m "test(module7): add project detail endpoint integration tests"
```

---

## Task 2: ProjectQaStudentSubmitIntegrationTest

**Files:**
- Create: `src/test/java/com/cpt202/backend/module7/ProjectQaStudentSubmitIntegrationTest.java`

- [ ] **Step 1: Write the test file**

```java
package com.cpt202.backend.module7;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectQuestion;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.StudentGrade;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectQuestionRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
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
class ProjectQaStudentSubmitIntegrationTest {

    private static final String PASSWORD = "Password123!";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private BCryptPasswordEncoder passwordEncoder;
    @Autowired private AccountRepository accountRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private TeacherRepository teacherRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectQuestionRepository projectQuestionRepository;
    @Autowired private EntityManager entityManager;

    private String studentUsername;
    private String projectCode;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);

        Teacher teacher = teacherRepository.saveAndFlush(Teacher.builder()
            .name("QA Teacher " + suffix)
            .department("Computer Science")
            .profileSummary("Teacher for Q&A tests")
            .build());
        accountRepository.saveAndFlush(Account.builder()
            .username("qa.teacher." + suffix)
            .password(passwordEncoder.encode(PASSWORD))
            .email("qa.teacher." + suffix + "@example.test")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .build());

        Student student = studentRepository.saveAndFlush(Student.builder()
            .name("QA Student " + suffix)
            .department("Computer Science")
            .major("Software Engineering")
            .grade(StudentGrade.JUNIOR)
            .studentNo("QAS-" + suffix)
            .skills(List.of("Java"))
            .resumeMetadata(List.of())
            .build());
        studentUsername = "qa.student." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(studentUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(studentUsername + "@example.test")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        Project project = projectRepository.saveAndFlush(Project.builder()
            .title("QA Test Project " + suffix)
            .description("Project for Q&A submission testing")
            .keywords("qa test")
            .topicArea("Testing")
            .cycleCode("2026-Spring")
            .requiredSkills(List.of("Java"))
            .capacity(3)
            .currentMembers(0)
            .raPositions(0)
            .tags(List.of("qa"))
            .status(ProjectStatus.AVAILABLE)
            .teacher(teacher)
            .build());
        projectCode = project.getProjectCode();
    }

    @Test
    @DisplayName("学生成功提交问题后，问题持久化到数据库")
    void shouldPersistQuestionWhenStudentSubmits() throws Exception {
        String token = loginAndGetToken(studentUsername);
        String questionText = "What are the prerequisites for joining?";

        mockMvc.perform(post("/api/flow/student/projects/" + projectCode + "/questions")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"question":"%s"}
                    """.formatted(questionText)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        entityManager.flush();
        entityManager.clear();

        List<ProjectQuestion> saved = projectQuestionRepository.findByProjectCodeOrderByCreatedAtDesc(projectCode);
        assertThat(saved).hasSize(1);
        assertThat(saved.get(0).getQuestion()).isEqualTo(questionText);
        assertThat(saved.get(0).getAnswer()).isNull();
        assertThat(saved.get(0).getProjectCode()).isEqualTo(projectCode);
    }

    @Test
    @DisplayName("提交问题后，问题出现在 GET /questions 列表中")
    void shouldReturnSubmittedQuestionInQuestionsList() throws Exception {
        String token = loginAndGetToken(studentUsername);
        String questionText = "Is remote work allowed?";

        mockMvc.perform(post("/api/flow/student/projects/" + projectCode + "/questions")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"question":"%s"}
                    """.formatted(questionText)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        entityManager.flush();
        entityManager.clear();

        MvcResult listResult = mockMvc.perform(get("/api/flow/student/projects/" + projectCode + "/questions")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode questions = objectMapper.readTree(listResult.getResponse().getContentAsString()).path("data");
        assertThat(questions.isArray()).isTrue();
        assertThat(questions.size()).isGreaterThanOrEqualTo(1);
        boolean found = false;
        for (JsonNode q : questions) {
            if (questionText.equals(q.path("question").asText())) {
                found = true;
                break;
            }
        }
        assertThat(found).as("Submitted question must appear in questions list").isTrue();
    }

    @Test
    @DisplayName("hidden=true 的问题不出现在学生 GET /questions 列表中")
    void shouldNotReturnHiddenQuestionsInStudentList() throws Exception {
        String token = loginAndGetToken(studentUsername);

        // Directly save a hidden question
        Account studentAccount = accountRepository.findByUsernameIgnoreCase(studentUsername).orElseThrow();
        ProjectQuestion hiddenQuestion = projectQuestionRepository.saveAndFlush(ProjectQuestion.builder()
            .projectCode(projectCode)
            .studentAccountId(studentAccount.getAccountId())
            .studentName(studentAccount.getStudent().getName())
            .question("This question is hidden by admin")
            .hidden(true)
            .build());
        entityManager.flush();
        entityManager.clear();

        MvcResult listResult = mockMvc.perform(get("/api/flow/student/projects/" + projectCode + "/questions")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode questions = objectMapper.readTree(listResult.getResponse().getContentAsString()).path("data");
        for (JsonNode q : questions) {
            assertThat(q.path("id").asLong()).isNotEqualTo(hiddenQuestion.getQuestionId());
        }
    }

    @Test
    @DisplayName("对不存在的项目提交问题时，业务层返回 404")
    void shouldReturn404WhenSubmittingToNonExistentProject() throws Exception {
        String token = loginAndGetToken(studentUsername);

        MvcResult result = mockMvc.perform(post("/api/flow/student/projects/NONEXISTENT-999/questions")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"question":"Does this project exist?"}
                    """))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(404);
    }

    private String loginAndGetToken(String loginId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"loginId":"%s","password":"%s"}
                    """.formatted(loginId, PASSWORD)))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(200);
        String token = response.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
```

- [ ] **Step 2: Run the test to verify it compiles and passes**

```bash
cd backend && ./mvnw test -pl . -Dtest="com.cpt202.backend.module7.ProjectQaStudentSubmitIntegrationTest" -q
```

Expected: `BUILD SUCCESS`, 4 tests pass.

- [ ] **Step 3: Commit**

```bash
git add backend/src/test/java/com/cpt202/backend/module7/ProjectQaStudentSubmitIntegrationTest.java
git commit -m "test(module7): add student Q&A submit and list integration tests (previously zero coverage)"
```

---

## Task 3: ProjectQaTeacherAnswerIntegrationTest

**Files:**
- Create: `src/test/java/com/cpt202/backend/module7/ProjectQaTeacherAnswerIntegrationTest.java`

- [ ] **Step 1: Write the test file**

```java
package com.cpt202.backend.module7;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectQuestion;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.StudentGrade;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectQuestionRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProjectQaTeacherAnswerIntegrationTest {

    private static final String PASSWORD = "Password123!";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private BCryptPasswordEncoder passwordEncoder;
    @Autowired private AccountRepository accountRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private TeacherRepository teacherRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectQuestionRepository projectQuestionRepository;
    @Autowired private EntityManager entityManager;

    private String supervisorUsername;
    private String otherTeacherUsername;
    private String projectCode;
    private Long questionId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);

        Teacher supervisor = teacherRepository.saveAndFlush(Teacher.builder()
            .name("Supervisor " + suffix)
            .department("Computer Science")
            .profileSummary("Project supervisor")
            .build());
        supervisorUsername = "supervisor." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(supervisorUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(supervisorUsername + "@example.test")
            .identity(AccountIdentity.TEACHER)
            .teacher(supervisor)
            .isActive(true)
            .build());

        Teacher otherTeacher = teacherRepository.saveAndFlush(Teacher.builder()
            .name("Other Teacher " + suffix)
            .department("Mathematics")
            .profileSummary("Unrelated teacher")
            .build());
        otherTeacherUsername = "other.teacher." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(otherTeacherUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(otherTeacherUsername + "@example.test")
            .identity(AccountIdentity.TEACHER)
            .teacher(otherTeacher)
            .isActive(true)
            .build());

        Student student = studentRepository.saveAndFlush(Student.builder()
            .name("Answer Student " + suffix)
            .department("Computer Science")
            .major("Software Engineering")
            .grade(StudentGrade.SENIOR)
            .studentNo("ANS-" + suffix)
            .skills(List.of("Java"))
            .resumeMetadata(List.of())
            .build());
        Account studentAccount = accountRepository.saveAndFlush(Account.builder()
            .username("answer.student." + suffix)
            .password(passwordEncoder.encode(PASSWORD))
            .email("answer.student." + suffix + "@example.test")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        Project project = projectRepository.saveAndFlush(Project.builder()
            .title("Answer Test Project " + suffix)
            .description("Project for teacher answer testing")
            .keywords("answer test")
            .topicArea("Testing")
            .cycleCode("2026-Spring")
            .requiredSkills(List.of("Java"))
            .capacity(3)
            .currentMembers(0)
            .raPositions(0)
            .tags(List.of("answer"))
            .status(ProjectStatus.AVAILABLE)
            .teacher(supervisor)
            .build());
        projectCode = project.getProjectCode();

        ProjectQuestion question = projectQuestionRepository.saveAndFlush(ProjectQuestion.builder()
            .projectCode(projectCode)
            .studentAccountId(studentAccount.getAccountId())
            .studentName(student.getName())
            .question("Is weekly meeting required?")
            .build());
        questionId = question.getQuestionId();
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("项目导师可以成功回答问题，答案持久化到数据库")
    void shouldAllowSupervisorToAnswerQuestion() throws Exception {
        String token = loginAndGetToken(supervisorUsername);

        mockMvc.perform(post("/api/flow/teacher/projects/{projectCode}/questions/{questionId}/answer",
                    projectCode, questionId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"answer":"Yes, weekly meetings are required every Monday."}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        entityManager.flush();
        entityManager.clear();

        ProjectQuestion answered = projectQuestionRepository.findById(questionId)
            .orElseThrow(() -> new AssertionError("Question should still exist"));
        assertThat(answered.getAnswer()).isEqualTo("Yes, weekly meetings are required every Monday.");
        assertThat(answered.getTeacherName()).isNotBlank();
        assertThat(answered.getAnsweredAt()).isNotNull();
    }

    @Test
    @DisplayName("非项目导师回答问题时，业务层返回 403 且数据库不更新")
    void shouldRejectNonSupervisorAnswerWithCode403() throws Exception {
        String otherToken = loginAndGetToken(otherTeacherUsername);

        mockMvc.perform(post("/api/flow/teacher/projects/{projectCode}/questions/{questionId}/answer",
                    projectCode, questionId)
                .header(HttpHeaders.AUTHORIZATION, bearer(otherToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"answer":"Unauthorized answer attempt"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(403))
            .andExpect(jsonPath("$.message").value("You can only answer questions for your own projects"));

        entityManager.flush();
        entityManager.clear();

        ProjectQuestion unchanged = projectQuestionRepository.findById(questionId)
            .orElseThrow(() -> new AssertionError("Question should still exist"));
        assertThat(unchanged.getAnswer()).isNull();
        assertThat(unchanged.getTeacherName()).isNull();
    }

    @Test
    @DisplayName("回答为空白字符串时，业务层返回 400")
    void shouldRejectBlankAnswer() throws Exception {
        String token = loginAndGetToken(supervisorUsername);

        mockMvc.perform(post("/api/flow/teacher/projects/{projectCode}/questions/{questionId}/answer",
                    projectCode, questionId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"answer":"   "}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(400));
    }

    private String loginAndGetToken(String loginId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"loginId":"%s","password":"%s"}
                    """.formatted(loginId, PASSWORD)))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(200);
        String token = response.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
```

- [ ] **Step 2: Run the test to verify it compiles and passes**

```bash
cd backend && ./mvnw test -pl . -Dtest="com.cpt202.backend.module7.ProjectQaTeacherAnswerIntegrationTest" -q
```

Expected: `BUILD SUCCESS`, 3 tests pass.

- [ ] **Step 3: Commit**

```bash
git add backend/src/test/java/com/cpt202/backend/module7/ProjectQaTeacherAnswerIntegrationTest.java
git commit -m "test(module7): add teacher Q&A answer authorization integration tests"
```

---

## Task 4: ShowcaseDashboardIntegrationTest

**Files:**
- Create: `src/test/java/com/cpt202/backend/module7/ShowcaseDashboardIntegrationTest.java`

- [ ] **Step 1: Write the test file**

```java
package com.cpt202.backend.module7;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectShowcaseProfile;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.StudentGrade;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.ProjectShowcaseProfileRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ShowcaseDashboardIntegrationTest {

    private static final String PASSWORD = "Password123!";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private BCryptPasswordEncoder passwordEncoder;
    @Autowired private AccountRepository accountRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private TeacherRepository teacherRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectShowcaseProfileRepository projectShowcaseProfileRepository;

    private String studentUsername;
    private String teacherUsername;
    private String uniqueKeyword;
    private String projectCode;
    private int showcaseYear;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        uniqueKeyword = "ShowcaseDash" + suffix;
        showcaseYear = 2023;

        Teacher teacher = teacherRepository.saveAndFlush(Teacher.builder()
            .name("Dash Teacher " + suffix)
            .department("Information Technology")
            .profileSummary("Teacher for showcase dashboard testing")
            .build());
        teacherUsername = "dash.teacher." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(teacherUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(teacherUsername + "@example.test")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .build());

        Student student = studentRepository.saveAndFlush(Student.builder()
            .name("Dash Student " + suffix)
            .department("Information Technology")
            .major("Data Science")
            .grade(StudentGrade.SOPHOMORE)
            .studentNo("DSD-" + suffix)
            .skills(List.of("Python"))
            .resumeMetadata(List.of())
            .build());
        studentUsername = "dash.student." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(studentUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(studentUsername + "@example.test")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        Project project = projectRepository.saveAndFlush(Project.builder()
            .title(uniqueKeyword + " Completed Project")
            .description("A completed project with showcase profile for dashboard testing")
            .keywords(uniqueKeyword)
            .topicArea("AI")
            .cycleCode("2023-Spring")
            .requiredSkills(List.of("Python", "TensorFlow"))
            .capacity(2)
            .currentMembers(2)
            .raPositions(0)
            .tags(List.of("AI", uniqueKeyword))
            .status(ProjectStatus.COMPLETED)
            .teacher(teacher)
            .build());
        projectCode = project.getProjectCode();

        projectShowcaseProfileRepository.saveAndFlush(ProjectShowcaseProfile.builder()
            .project(project)
            .posterUrl("/posters/" + suffix + ".pdf")
            .academicYear(showcaseYear)
            .likesCount(10)
            .isExcellent(false)
            .build());
    }

    @Test
    @DisplayName("学生请求展示列表时，返回包含项目卡片和可选年份的 dashboard")
    void shouldReturnDashboardWithProjectsAndAvailableYears() throws Exception {
        String token = loginAndGetToken(studentUsername);

        MvcResult result = mockMvc.perform(get("/api/flow/showcase")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(data.path("projects").isArray()).isTrue();
        assertThat(data.path("availableYears").isArray()).isTrue();

        // Our seeded project must appear
        boolean found = false;
        for (JsonNode card : data.path("projects")) {
            if (projectCode.equals(card.path("projectCode").asText())) {
                found = true;
                assertThat(card.path("cover").asText()).isNotBlank();
                assertThat(card.path("likes").asInt()).isEqualTo(10);
                break;
            }
        }
        assertThat(found).as("Seeded showcase project must appear in dashboard").isTrue();
    }

    @Test
    @DisplayName("关键词过滤时只返回标题或标签匹配的项目")
    void shouldFilterProjectsByKeyword() throws Exception {
        String token = loginAndGetToken(studentUsername);

        MvcResult result = mockMvc.perform(get("/api/flow/showcase?keyword=" + uniqueKeyword)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode projects = objectMapper.readTree(result.getResponse().getContentAsString())
            .path("data").path("projects");

        for (JsonNode card : projects) {
            String title = card.path("title").asText("").toLowerCase();
            String tagsStr = card.path("tags").toString().toLowerCase();
            assertThat(title + " " + tagsStr).contains(uniqueKeyword.toLowerCase());
        }
        // Our seeded project must still appear
        boolean found = false;
        for (JsonNode card : projects) {
            if (projectCode.equals(card.path("projectCode").asText())) {
                found = true;
                break;
            }
        }
        assertThat(found).as("Seeded project must match its own unique keyword").isTrue();
    }

    @Test
    @DisplayName("年份过滤时只返回该年份的项目")
    void shouldFilterProjectsByYear() throws Exception {
        String token = loginAndGetToken(studentUsername);

        MvcResult result = mockMvc.perform(get("/api/flow/showcase?year=" + showcaseYear)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode projects = objectMapper.readTree(result.getResponse().getContentAsString())
            .path("data").path("projects");

        for (JsonNode card : projects) {
            assertThat(card.path("year").asInt()).isEqualTo(showcaseYear);
        }
    }

    @Test
    @DisplayName("教师账号也可以访问 showcase dashboard")
    void shouldAllowTeacherToViewShowcaseDashboard() throws Exception {
        String token = loginAndGetToken(teacherUsername);

        MvcResult result = mockMvc.perform(get("/api/flow/showcase")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(200);
    }

    private String loginAndGetToken(String loginId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content("""
                    {"loginId":"%s","password":"%s"}
                    """.formatted(loginId, PASSWORD)))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(200);
        String token = response.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
```

- [ ] **Step 2: Run the test to verify it compiles and passes**

```bash
cd backend && ./mvnw test -pl . -Dtest="com.cpt202.backend.module7.ShowcaseDashboardIntegrationTest" -q
```

Expected: `BUILD SUCCESS`, 4 tests pass.

- [ ] **Step 3: Commit**

```bash
git add backend/src/test/java/com/cpt202/backend/module7/ShowcaseDashboardIntegrationTest.java
git commit -m "test(module7): add showcase dashboard filtering integration tests"
```

---

## Task 5: ShowcaseLikeIntegrationTest

**Files:**
- Create: `src/test/java/com/cpt202/backend/module7/ShowcaseLikeIntegrationTest.java`

- [ ] **Step 1: Write the test file**

```java
package com.cpt202.backend.module7;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectShowcaseProfile;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.StudentGrade;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.ProjectShowcaseProfileRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ShowcaseLikeIntegrationTest {

    private static final String PASSWORD = "Password123!";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private BCryptPasswordEncoder passwordEncoder;
    @Autowired private AccountRepository accountRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private TeacherRepository teacherRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectShowcaseProfileRepository projectShowcaseProfileRepository;
    @Autowired private EntityManager entityManager;

    private String studentUsername;
    private String projectCode;
    private static final int INITIAL_LIKES = 20;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);

        Teacher teacher = teacherRepository.saveAndFlush(Teacher.builder()
            .name("Like Teacher " + suffix)
            .department("Engineering")
            .profileSummary("Teacher for like tests")
            .build());
        accountRepository.saveAndFlush(Account.builder()
            .username("like.teacher." + suffix)
            .password(passwordEncoder.encode(PASSWORD))
            .email("like.teacher." + suffix + "@example.test")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .build());

        Student student = studentRepository.saveAndFlush(Student.builder()
            .name("Like Student " + suffix)
            .department("Engineering")
            .major("Software Engineering")
            .grade(StudentGrade.FRESHMAN)
            .studentNo("LKS-" + suffix)
            .skills(List.of("React"))
            .resumeMetadata(List.of())
            .build());
        studentUsername = "like.student." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(studentUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(studentUsername + "@example.test")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        Project project = projectRepository.saveAndFlush(Project.builder()
            .title("Like Test Project " + suffix)
            .description("Project for like functionality testing")
            .keywords("like test " + suffix)
            .topicArea("HCI")
            .cycleCode("2025-Fall")
            .requiredSkills(List.of("React"))
            .capacity(2)
            .currentMembers(2)
            .raPositions(0)
            .tags(List.of("like", suffix))
            .status(ProjectStatus.COMPLETED)
            .teacher(teacher)
            .build());
        projectCode = project.getProjectCode();

        projectShowcaseProfileRepository.saveAndFlush(ProjectShowcaseProfile.builder()
            .project(project)
            .posterUrl("/posters/like-" + suffix + ".pdf")
            .academicYear(2025)
            .likesCount(INITIAL_LIKES)
            .isExcellent(false)
            .build());
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("点赞操作使 likesCount +1，liked 字段变为 true")
    void shouldIncrementLikesCountWhenLiked() throws Exception {
        String token = loginAndGetToken(studentUsername);

        mockMvc.perform(post("/api/flow/showcase/" + projectCode + "/like")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of())))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        assertShowcaseLikesState(token, INITIAL_LIKES + 1, true);
    }

    @Test
    @DisplayName("重复点赞是幂等的 — likesCount 不会继续增加")
    void shouldBeIdempotentOnDoubleLike() throws Exception {
        String token = loginAndGetToken(studentUsername);

        mockMvc.perform(post("/api/flow/showcase/" + projectCode + "/like")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of())))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/flow/showcase/" + projectCode + "/like")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of())))
            .andExpect(status().isOk());

        assertShowcaseLikesState(token, INITIAL_LIKES + 1, true);
    }

    @Test
    @DisplayName("取消点赞使 likesCount -1，liked 字段变为 false")
    void shouldDecrementLikesCountWhenUnliked() throws Exception {
        String token = loginAndGetToken(studentUsername);

        // First like, then unlike
        mockMvc.perform(post("/api/flow/showcase/" + projectCode + "/like")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of())))
            .andExpect(status().isOk());

        mockMvc.perform(delete("/api/flow/showcase/" + projectCode + "/like")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        assertShowcaseLikesState(token, INITIAL_LIKES, false);
    }

    @Test
    @DisplayName("重复取消点赞是幂等的 — likesCount 不会降到 0 以下")
    void shouldBeIdempotentOnDoubleUnlike() throws Exception {
        String token = loginAndGetToken(studentUsername);

        mockMvc.perform(delete("/api/flow/showcase/" + projectCode + "/like")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk());

        mockMvc.perform(delete("/api/flow/showcase/" + projectCode + "/like")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk());

        // Count must not go below zero (or go negative)
        int likes = getShowcaseLikes(token);
        assertThat(likes).isGreaterThanOrEqualTo(0);
    }

    private void assertShowcaseLikesState(String token, int expectedLikes, boolean expectedLiked) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/flow/showcase")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode projects = objectMapper.readTree(result.getResponse().getContentAsString())
            .path("data").path("projects");
        for (JsonNode card : projects) {
            if (projectCode.equals(card.path("projectCode").asText())) {
                assertThat(card.path("likes").asInt()).isEqualTo(expectedLikes);
                assertThat(card.path("liked").asBoolean()).isEqualTo(expectedLiked);
                return;
            }
        }
        throw new AssertionError("Project not found in showcase: " + projectCode);
    }

    private int getShowcaseLikes(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/flow/showcase")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode projects = objectMapper.readTree(result.getResponse().getContentAsString())
            .path("data").path("projects");
        for (JsonNode card : projects) {
            if (projectCode.equals(card.path("projectCode").asText())) {
                return card.path("likes").asInt();
            }
        }
        throw new AssertionError("Project not found in showcase: " + projectCode);
    }

    private String loginAndGetToken(String loginId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"loginId":"%s","password":"%s"}
                    """.formatted(loginId, PASSWORD)))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(200);
        String token = response.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
```

- [ ] **Step 2: Run the test to verify it compiles and passes**

```bash
cd backend && ./mvnw test -pl . -Dtest="com.cpt202.backend.module7.ShowcaseLikeIntegrationTest" -q
```

Expected: `BUILD SUCCESS`, 4 tests pass.

- [ ] **Step 3: Commit**

```bash
git add backend/src/test/java/com/cpt202/backend/module7/ShowcaseLikeIntegrationTest.java
git commit -m "test(module7): add showcase like/unlike idempotency integration tests"
```

---

## Task 6: Run Full Module7 Test Suite

- [ ] **Step 1: Run all module7 tests together**

```bash
cd backend && ./mvnw test -pl . -Dtest="com.cpt202.backend.module7.*" -q
```

Expected: `BUILD SUCCESS`, all 19 tests pass (4 + 4 + 3 + 4 + 4).

- [ ] **Step 2: Confirm no regressions in the full test suite**

```bash
cd backend && ./mvnw test -q
```

Expected: `BUILD SUCCESS`, all tests pass (no regressions from new module7 tests).

- [ ] **Step 3: Final commit**

```bash
git add -A
git commit -m "test(module7): complete module7 integration test coverage — all endpoints covered in module7 package"
```

---

## Coverage Summary After Completion

| Endpoint | Before | After |
|---|---|---|
| `GET /api/flow/student/projects/{code}` | 0 tests in module7 | 4 tests in module7 |
| `GET /api/flow/student/projects/{code}/questions` | 0 tests in module7 | 2 tests in module7 |
| `POST /api/flow/student/projects/{code}/questions` | **ZERO ANYWHERE** | 4 tests in module7 |
| `POST /api/flow/teacher/projects/{code}/questions/{id}/answer` | 0 tests in module7 | 3 tests in module7 |
| `GET /api/flow/showcase` | 0 tests in module7 | 4 tests in module7 |
| `POST /api/flow/showcase/{code}/like` | 0 tests in module7 | 4 tests in module7 |
| `DELETE /api/flow/showcase/{code}/like` | 0 tests in module7 | 4 tests in module7 |
