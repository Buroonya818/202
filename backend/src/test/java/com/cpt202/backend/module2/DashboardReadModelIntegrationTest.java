// Covers Module 2 dashboard read ownership for student and teacher summary data.
package com.cpt202.backend.module2;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationSubmission;
import com.cpt202.backend.entity.OperationLog;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.enums.StudentGrade;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ApplicationSubmissionRepository;
import com.cpt202.backend.repository.OperationLogRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:dashboard-read-model;MODE=MYSQL;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never",
    "app.seed.reset-on-startup=false"
})
@AutoConfigureMockMvc
@Transactional
class DashboardReadModelIntegrationTest {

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
    private OperationLogRepository operationLogRepository;

    @Autowired
    private SystemPolicySettingsRepository settingsRepository;

    private String studentUsername;
    private String teacherUsername;
    private String projectCode;
    private String resumeUrl;
    private String uniqueKeyword;
    private Long applicationId;

    @BeforeEach
    void setUpDashboardReadModelData() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toLowerCase();
        uniqueKeyword = "DashboardRead" + suffix;
        projectCode = "DR" + suffix.toUpperCase().substring(0, 8);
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
            .name("Dashboard Read Student")
            .department("Computer Science")
            .major("Software Engineering")
            .grade(StudentGrade.JUNIOR)
            .studentNo("DR-" + suffix)
            .contactAddress("SIP Campus")
            .skills(List.of("Spring Boot", "Vue"))
            .resumeMetadata(List.of(resumeMetadataItem(uniqueKeyword + ".pdf", resumeUrl, true)))
            .profileSummary("Student profile summary for dashboard read model coverage")
            .build());
        studentUsername = "dashboard.student." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(studentUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(studentUsername + "@example.test")
            .phone("+86 13900000001")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        Teacher teacher = teacherRepository.saveAndFlush(Teacher.builder()
            .name("Dashboard Read Teacher")
            .department("Computer Science")
            .profileSummary("Teacher profile summary for dashboard read model coverage")
            .privacySettings(Map.of("showContactsBeforeAcceptance", true))
            .build());
        teacherUsername = "dashboard.teacher." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(teacherUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(teacherUsername + "@example.test")
            .phone("+86 13900000002")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .build());

        Project project = projectRepository.saveAndFlush(Project.builder()
            .projectCode(projectCode)
            .title(uniqueKeyword + " Project")
            .description("Project used for Module 2 dashboard read model coverage.")
            .keywords(uniqueKeyword)
            .topicArea("Dashboard")
            .cycleCode("2026-Spring")
            .requiredSkills(List.of("Spring Boot", "Vue"))
            .capacity(3)
            .currentMembers(0)
            .raPositions(1)
            .tags(List.of("Dashboard", uniqueKeyword))
            .status(ProjectStatus.AVAILABLE)
            .secondRoundRequested(false)
            .teacher(teacher)
            .build());

        Application application = applicationRepository.saveAndFlush(Application.builder()
            .project(project)
            .teacher(teacher)
            .student(student)
            .applyTime(LocalDateTime.now().minusMinutes(10))
            .status(ApplicationStatus.PENDING)
            .applicationRound(ApplicationRound.NORMAL)
            .build());
        applicationId = application.getApplicationId();
        applicationSubmissionRepository.saveAndFlush(ApplicationSubmission.builder()
            .application(application)
            .selectedResumeUrl(resumeUrl)
            .selectedResumeLabel(uniqueKeyword + ".pdf")
            .coverLetter("Dashboard read model application coverage")
            .groupLeaderRequest(false)
            .requestedRole(ProjectMemberRole.MEMBER)
            .build());

        operationLogRepository.saveAndFlush(OperationLog.builder()
            .accountId(null)
            .actionType("APPLICATION_SUBMITTED")
            .actionTarget(String.valueOf(applicationId))
            .description("Student submitted an application")
            .success(true)
            .metadata(Map.of(
                "applicationId", applicationId,
                "projectCode", projectCode,
                "projectTitle", project.getTitle(),
                "teacherId", teacher.getTeacherId(),
                "teacherName", teacher.getName(),
                "studentId", student.getStudentId(),
                "studentName", student.getName()
            ))
            .build());
    }

    @Test
    @DisplayName("student dashboard, overview, messages, and teacher dashboard expose read models")
    void shouldExposeDashboardReadModelsForStudentAndTeacher() throws Exception {
        String studentToken = loginAndGetToken(studentUsername);
        String teacherToken = loginAndGetToken(teacherUsername);

        JsonNode studentDashboard = getJson("/api/flow/student/dashboard", studentToken);
        assertBusinessSuccess(studentDashboard);
        assertThat(studentDashboard.path("data").path("student").path("name").asText()).isEqualTo("Dashboard Read Student");
        assertThat(studentDashboard.path("data").path("student").path("profileSummary").asText())
            .isEqualTo("Student profile summary for dashboard read model coverage");
        assertThat(studentDashboard.path("data").path("student").path("email").asText())
            .isEqualTo(studentUsername + "@example.test");
        assertThat(studentDashboard.path("data").path("student").path("resumeMetadata").get(0).path("url").asText())
            .isEqualTo(resumeUrl);

        JsonNode policy = studentDashboard.path("data").path("policy");
        assertThat(policy.path("secondRoundEnabled").asBoolean()).isFalse();
        assertThat(policy.path("blindRecruiting").asBoolean()).isFalse();
        assertThat(policy.path("recommendationPolicy").asText()).isEqualTo("DEFAULT");

        JsonNode overview = getJson("/api/flow/student/overview", studentToken);
        assertBusinessSuccess(overview);
        JsonNode featuredProjects = overview.path("data").path("featuredProjects");
        assertThat(featuredProjects).isNotEmpty();
        assertThat(featuredProjects.get(0).path("projectCode").asText()).isEqualTo(projectCode);
        assertThat(featuredProjects.findValuesAsText("title")).anyMatch(title -> title.contains(uniqueKeyword));

        JsonNode messages = getJson("/api/flow/student/messages", studentToken);
        assertBusinessSuccess(messages);
        JsonNode firstMessage = messages.path("data").path("messages").get(0);
        assertThat(firstMessage.path("category").asText()).isEqualTo("APPLICATION_SUBMITTED");
        assertThat(firstMessage.path("title").asText()).isEqualTo("Application Submitted");
        assertThat(firstMessage.path("projectCode").asText()).isEqualTo(projectCode);
        assertThat(firstMessage.path("applicationId").asLong()).isEqualTo(applicationId);

        JsonNode teacherDashboard = getJson("/api/flow/teacher/dashboard", teacherToken);
        assertBusinessSuccess(teacherDashboard);
        assertThat(teacherDashboard.path("data").path("teacher").path("name").asText()).isEqualTo("Dashboard Read Teacher");
        assertThat(teacherDashboard.path("data").path("summary").path("totalApplications").asInt()).isEqualTo(1);
        assertThat(teacherDashboard.path("data").path("summary").path("totalOffers").asInt()).isZero();
        assertThat(teacherDashboard.path("data").path("projects")).hasSize(1);
        assertThat(teacherDashboard.path("data").path("projects").get(0).path("projectCode").asText()).isEqualTo(projectCode);

        JsonNode teacherApplication = teacherDashboard.path("data").path("applications").get(0);
        assertThat(teacherApplication.path("applicationId").asLong()).isEqualTo(applicationId);
        assertThat(teacherApplication.path("projectCode").asText()).isEqualTo(projectCode);
        assertThat(teacherApplication.path("status").asText()).isEqualTo("PENDING");
        assertThat(teacherApplication.path("visibleInProcessingList").asBoolean()).isTrue();
        assertThat(teacherApplication.path("student").path("name").asText()).isEqualTo("Dashboard Read Student");
        assertThat(teacherApplication.path("selectedResumeUrl").asText()).isEqualTo(resumeUrl);
        assertThat(teacherApplication.path("coverLetter").asText()).isEqualTo("Dashboard read model application coverage");
    }

    private JsonNode getJson(String url, String token) throws Exception {
        MvcResult result = mockMvc.perform(get(url)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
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
        assertBusinessSuccess(response);
        String token = response.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private void assertBusinessSuccess(JsonNode response) {
        assertThat(response.path("code").asInt()).isEqualTo(200);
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
