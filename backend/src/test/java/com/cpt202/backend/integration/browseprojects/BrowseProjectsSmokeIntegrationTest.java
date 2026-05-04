package com.cpt202.backend.integration.browseprojects;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationSubmission;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.enums.StudentGrade;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ApplicationSubmissionRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:browse-projects-smoke;MODE=MYSQL;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never",
    "app.seed.reset-on-startup=false"
})
@AutoConfigureMockMvc
@Transactional
class BrowseProjectsSmokeIntegrationTest {

    private static final String PASSWORD = "Password123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApplicationSubmissionRepository applicationSubmissionRepository;

    @Autowired
    private SystemPolicySettingsRepository settingsRepository;

    private String studentUsername;
    private String teacherUsername;
    private String projectCode;
    private String uniqueKeyword;
    private String resumeUrl;

    @BeforeEach
    void setUpBrowseProjectsSmokeData() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toLowerCase();
        uniqueKeyword = "BrowseSmoke" + suffix;
        resumeUrl = "/uploads/resumes/" + uniqueKeyword + ".pdf";

        SystemPolicySettings settings = settingsRepository.findById(1L).orElseGet(() ->
            SystemPolicySettings.builder()
                .settingsId(1L)
                .recommendationPolicy(RecommendationPolicy.DEFAULT)
                .build()
        );
        settings.setSecondRoundEnabled(false);
        settings.setSecondRoundInitializedAt(null);
        settings.setBlindRecruiting(false);
        settings.setRecommendationPolicy(RecommendationPolicy.DEFAULT);
        settingsRepository.saveAndFlush(settings);

        Student student = studentRepository.saveAndFlush(Student.builder()
            .name("Browse Smoke Student")
            .department("Computer Science")
            .major("Software Engineering")
            .grade(StudentGrade.JUNIOR)
            .studentNo("BS-" + suffix)
            .skills(List.of("Vue", "Spring Boot"))
            .resumeMetadata(List.of(resumeMetadataItem("demo-resume.pdf", resumeUrl, true)))
            .profileSummary("Student account for BrowseProjects smoke testing")
            .build());
        studentUsername = "browse.student." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(studentUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(studentUsername + "@example.test")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        Teacher teacher = teacherRepository.saveAndFlush(Teacher.builder()
            .name("Browse Smoke Teacher")
            .department("Computer Science")
            .profileSummary("Teacher account for BrowseProjects smoke testing")
            .build());
        teacherUsername = "browse.teacher." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(teacherUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(teacherUsername + "@example.test")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .build());

        Project project = projectRepository.saveAndFlush(Project.builder()
            .title(uniqueKeyword + " Project")
            .description("A focused project used to smoke test the BrowseProjects route family.")
            .keywords(uniqueKeyword)
            .topicArea("Smoke Testing")
            .cycleCode("2026-Spring")
            .requiredSkills(List.of("Spring Boot", "Vue"))
            .capacity(4)
            .currentMembers(0)
            .raPositions(1)
            .tags(List.of("Smoke", uniqueKeyword))
            .status(ProjectStatus.AVAILABLE)
            .secondRoundRequested(false)
            .teacher(teacher)
            .build());
        projectCode = project.getProjectCode();
    }

    @Test
    @DisplayName("student BrowseProjects path lists, favorites, unfavorites, and quick-applies")
    void shouldSupportStudentBrowseFavoriteAndQuickApply() throws Exception {
        String token = loginAndGetToken(studentUsername);

        JsonNode initialBrowse = getJson("/api/browse-projects/student/projects", token);
        JsonNode initialProject = onlyProject(initialBrowse);
        assertThat(initialProject.path("projectCode").asText()).isEqualTo(projectCode);
        assertThat(initialProject.path("favorited").asBoolean()).isFalse();

        assertOk(postJson("/api/browse-projects/student/favorites/" + projectCode, token, null));

        JsonNode favorites = getJson("/api/browse-projects/student/favorites", token);
        JsonNode favoriteProject = onlyProject(favorites);
        assertThat(favoriteProject.path("projectCode").asText()).isEqualTo(projectCode);
        assertThat(favoriteProject.path("favorited").asBoolean()).isTrue();

        assertOk(deleteJson("/api/browse-projects/student/favorites/" + projectCode, token));
        JsonNode emptyFavorites = getJson("/api/browse-projects/student/favorites", token);
        assertThat(emptyFavorites.path("data").path("projects").size()).isZero();

        assertOk(postJson(
            "/api/browse-projects/student/applications",
            token,
            """
                {
                  "projectCode": "%s",
                  "selectedResumeUrl": "%s",
                  "selectedResumeLabel": "demo-resume.pdf",
                  "motivation": "I want to join this project through the project hall quick apply flow.",
                  "groupLeaderRequest": false
                }
                """.formatted(projectCode, resumeUrl)
        ));

        Application savedApplication = onlyApplication();
        // Regression coverage for the major Application database redesign.
        ApplicationSubmission submission = applicationSubmissionRepository.findById(savedApplication.getApplicationId())
            .orElseThrow(() -> new IllegalStateException("Submission row not found"));
        assertThat(submission.getSelectedResumeUrl()).isEqualTo(resumeUrl);
        assertThat(submission.getSelectedResumeLabel()).isEqualTo("demo-resume.pdf");
        assertThat(submission.getCoverLetter()).isEqualTo("I want to join this project through the project hall quick apply flow.");
        assertThat(submission.getGroupLeaderRequest()).isFalse();

        JsonNode afterApply = getJson("/api/browse-projects/student/projects", token);
        JsonNode appliedProject = onlyProject(afterApply);
        assertThat(afterApply.path("data").path("summary").path("activeApplicationCount").asInt()).isEqualTo(1);
        assertThat(appliedProject.path("application").path("status").asText()).isEqualTo("PENDING");
        assertThat(appliedProject.path("application").path("selectedResumeUrl").asText()).isEqualTo(resumeUrl);
        assertThat(appliedProject.path("application").path("selectedResumeLabel").asText()).isEqualTo("demo-resume.pdf");

        String teacherToken = loginAndGetToken(teacherUsername);
        JsonNode teacherDashboard = getJson("/api/flow/teacher/dashboard", teacherToken);
        JsonNode teacherApplication = onlyApplicationCard(teacherDashboard);
        assertThat(teacherApplication.path("selectedResumeUrl").asText()).isEqualTo(resumeUrl);
        assertThat(teacherApplication.path("selectedResumeLabel").asText()).isEqualTo("demo-resume.pdf");
    }

    @Test
    @DisplayName("student quick apply rejects resume URLs outside resume metadata")
    void shouldRejectQuickApplyWithUnknownResumeMetadataUrl() throws Exception {
        String token = loginAndGetToken(studentUsername);

        JsonNode result = postJson(
            "/api/browse-projects/student/applications",
            token,
            """
                {
                  "projectCode": "%s",
                  "selectedResumeUrl": "/uploads/resumes/not-in-metadata.pdf",
                  "selectedResumeLabel": "not-in-metadata.pdf",
                  "motivation": "This application should not accept a resume URL outside metadata.",
                  "groupLeaderRequest": false
                }
                """.formatted(projectCode)
        );

        assertThat(result.path("code").asInt()).isEqualTo(400);
        assertThat(result.path("message").asText()).isEqualTo("You must choose one of your existing resume metadata items");
        assertThat(applicationRepository.findByProjectProjectCode(projectCode)).isEmpty();
    }

    @Test
    @DisplayName("teacher BrowseProjects path lists available projects")
    void shouldSupportTeacherBrowseProjectsPath() throws Exception {
        String token = loginAndGetToken(teacherUsername);

        JsonNode response = getJson("/api/browse-projects/teacher/projects", token);
        JsonNode project = onlyProject(response);

        assertThat(project.path("projectCode").asText()).isEqualTo(projectCode);
        assertThat(project.path("title").asText()).contains(uniqueKeyword);
    }

    @Test
    @DisplayName("legacy flow project-hall paths still delegate to Module 3")
    void shouldKeepLegacyFlowBrowseProjectsCompatibilityPaths() throws Exception {
        String studentToken = loginAndGetToken(studentUsername);
        String teacherToken = loginAndGetToken(teacherUsername);

        JsonNode legacyStudentProjects = getJson("/api/flow/student/projects", studentToken);
        assertThat(onlyProject(legacyStudentProjects).path("projectCode").asText()).isEqualTo(projectCode);

        assertOk(postJson("/api/flow/student/favorites/" + projectCode, studentToken, null));
        JsonNode legacyFavorites = getJson("/api/flow/student/favorites", studentToken);
        assertThat(onlyProject(legacyFavorites).path("favorited").asBoolean()).isTrue();

        assertOk(deleteJson("/api/flow/student/favorites/" + projectCode, studentToken));

        JsonNode legacyTeacherProjects = getJson("/api/flow/teacher/projects/browse", teacherToken);
        assertThat(onlyProject(legacyTeacherProjects).path("projectCode").asText()).isEqualTo(projectCode);
    }

    private JsonNode getJson(String url, String token) throws Exception {
        MvcResult result = mockMvc.perform(get(url)
                .param("keyword", uniqueKeyword)
            .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode postJson(String url, String token, String body) throws Exception {
        var builder = post(url).header(HttpHeaders.AUTHORIZATION, bearer(token));
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        MvcResult result = mockMvc.perform(builder)
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode deleteJson(String url, String token) throws Exception {
        MvcResult result = mockMvc.perform(delete(url)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private void assertOk(JsonNode response) {
        assertThat(response.path("code").asInt()).isEqualTo(200);
    }

    private JsonNode onlyProject(JsonNode response) {
        assertOk(response);
        JsonNode projects = response.path("data").path("projects");
        assertThat(projects.isArray()).isTrue();
        assertThat(projects.size()).isEqualTo(1);
        return projects.get(0);
    }

    private Application onlyApplication() {
        List<Application> applications = applicationRepository.findByProjectProjectCode(projectCode);
        assertThat(applications).hasSize(1);
        return applications.get(0);
    }

    private JsonNode onlyApplicationCard(JsonNode response) {
        assertOk(response);
        JsonNode applications = response.path("data").path("applications");
        assertThat(applications.isArray()).isTrue();
        assertThat(applications.size()).isEqualTo(1);
        return applications.get(0);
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
        assertOk(response);
        String token = response.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private Map<String, Object> resumeMetadataItem(String name, String url, boolean isDefault) {
        return Map.of(
            "resumeId", UUID.randomUUID().toString(),
            "name", name,
            "url", url,
            "uploadedAt", "2026-05-04T00:00:00",
            "size", 1024L,
            "isDefault", isDefault
        );
    }
}
