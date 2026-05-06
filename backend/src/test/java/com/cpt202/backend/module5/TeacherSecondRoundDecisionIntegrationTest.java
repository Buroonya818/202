// Covers Module 5 teacher-side second-round opening and direct acceptance.
package com.cpt202.backend.module5;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.enums.StudentGrade;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.util.Comparator;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:teacher-second-round-decision;MODE=MYSQL;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never",
    "app.seed.reset-on-startup=false"
})
@AutoConfigureMockMvc
@Transactional
class TeacherSecondRoundDecisionIntegrationTest {

    private static final String PASSWORD = "Password123!";
    private static final String ADMIN_PASSWORD = "AdminPass123!";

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
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private SystemPolicySettingsRepository settingsRepository;

    private String adminUsername;
    private String studentUsername;
    private String teacherUsername;
    private String projectCode;
    private String resumeUrl;

    @BeforeEach
    void setUpTeacherSecondRoundDecisionData() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toLowerCase();
        projectCode = "SR" + suffix.toUpperCase().substring(0, 8);
        resumeUrl = "/uploads/resumes/second-round-" + suffix + ".pdf";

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

        adminUsername = "second.round.admin." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(adminUsername)
            .password(passwordEncoder.encode(ADMIN_PASSWORD))
            .email(adminUsername + "@example.test")
            .identity(AccountIdentity.ADMIN)
            .isActive(true)
            .build());

        Student student = studentRepository.saveAndFlush(Student.builder()
            .name("Second Round Decision Student")
            .department("Computer Science")
            .major("Software Engineering")
            .grade(StudentGrade.JUNIOR)
            .studentNo("SR-" + suffix)
            .skills(List.of("Spring Boot", "Vue"))
            .resumeMetadata(List.of(resumeMetadataItem("second-round.pdf", resumeUrl, true)))
            .profileSummary("Student for Module 5 second-round acceptance coverage")
            .build());
        studentUsername = "second.round.student." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(studentUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(studentUsername + "@example.test")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        Teacher teacher = teacherRepository.saveAndFlush(Teacher.builder()
            .name("Second Round Decision Teacher")
            .department("Computer Science")
            .profileSummary("Teacher for Module 5 second-round acceptance coverage")
            .build());
        teacherUsername = "second.round.teacher." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(teacherUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(teacherUsername + "@example.test")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .build());

        projectRepository.saveAndFlush(Project.builder()
            .projectCode(projectCode)
            .title("Second Round Decision Project " + suffix)
            .description("Underfilled project used for teacher-side second-round decision coverage.")
            .keywords("second-round-decision")
            .topicArea("Second Round")
            .cycleCode("2026-Spring")
            .requiredSkills(List.of("Spring Boot"))
            .capacity(2)
            .currentMembers(0)
            .raPositions(1)
            .tags(List.of("Second Round"))
            .status(ProjectStatus.AVAILABLE)
            .secondRoundRequested(false)
            .teacher(teacher)
            .build());
    }

    @Test
    @DisplayName("teacher opens second-round collection and directly accepts the second-round applicant")
    void shouldOpenProjectAndDirectlyAcceptSecondRoundApplicant() throws Exception {
        String adminToken = loginAndGetToken(adminUsername, ADMIN_PASSWORD);
        String teacherToken = loginAndGetToken(teacherUsername, PASSWORD);
        String studentToken = loginAndGetToken(studentUsername, PASSWORD);

        assertBusinessSuccess(postJson("/api/admin/second-round/initialize", adminToken, Map.of()));

        SystemPolicySettings settings = settingsRepository.findById(1L)
            .orElseThrow(() -> new IllegalStateException("Policy settings not found"));
        assertThat(settings.getSecondRoundEnabled()).isTrue();
        assertThat(settings.getSecondRoundInitializedAt()).isNotNull();

        assertBusinessSuccess(postJson(
            "/api/flow/teacher/projects/" + projectCode + "/second-round-request",
            teacherToken,
            null
        ));

        Project openedProject = projectRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalStateException("Project not found: " + projectCode));
        assertThat(openedProject.getSecondRoundRequested()).isTrue();
        assertThat(openedProject.getSecondRoundRequestedAt()).isNotNull();

        assertBusinessSuccess(postJson(
            "/api/flow/student/applications",
            studentToken,
            Map.of(
                "projectCode", projectCode,
                "selectedResumeUrl", resumeUrl,
                "selectedResumeLabel", "second-round.pdf",
                "motivation", "I want to join this underfilled project during the second round.",
                "groupLeaderRequest", false
            )
        ));

        Application secondRoundApplication = onlyApplicationForProject();
        assertThat(secondRoundApplication.getApplicationRound()).isEqualTo(ApplicationRound.SECOND_ROUND);
        assertThat(secondRoundApplication.getStatus()).isEqualTo(ApplicationStatus.PENDING);

        assertBusinessSuccess(postJson(
            "/api/flow/teacher/offers",
            teacherToken,
            Map.of(
                "projectCode", projectCode,
                "offerApplicationIds", List.of(secondRoundApplication.getApplicationId())
            )
        ));

        Application acceptedApplication = applicationRepository.findById(secondRoundApplication.getApplicationId())
            .orElseThrow(() -> new IllegalStateException("Application not found"));
        assertThat(acceptedApplication.getStatus()).isEqualTo(ApplicationStatus.ACCEPTED);

        List<ProjectMember> members = projectMemberRepository.findByProjectProjectCode(projectCode);
        assertThat(members).hasSize(1);
        ProjectMember member = members.get(0);
        assertThat(member.getStudent().getStudentId()).isEqualTo(acceptedApplication.getStudent().getStudentId());
        assertThat(member.getProject().getProjectCode()).isEqualTo(projectCode);
        assertThat(member.getStatus()).isEqualTo(ProjectMemberStatus.ACTIVE);

        Project afterAcceptance = projectRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalStateException("Project not found after acceptance"));
        assertThat(afterAcceptance.getCurrentMembers()).isEqualTo(1);
    }

    private Application onlyApplicationForProject() {
        List<Application> applications = applicationRepository.findByProjectProjectCode(projectCode).stream()
            .sorted(Comparator.comparing(Application::getApplicationId))
            .toList();
        assertThat(applications).hasSize(1);
        return applications.get(0);
    }

    private JsonNode postJson(String url, String token, Object body) throws Exception {
        var requestBuilder = post(url).header(HttpHeaders.AUTHORIZATION, bearer(token));
        if (body != null) {
            requestBuilder.contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
        }
        MvcResult result = mockMvc.perform(requestBuilder)
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String loginAndGetToken(String loginId, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"loginId":"%s","password":"%s"}
                    """.formatted(loginId, password)))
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
