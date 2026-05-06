// Covers Module 6 teacher application tools: project publishing and interview scheduling entry points.
package com.cpt202.backend.module6;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationInterview;
import com.cpt202.backend.entity.ApplicationSubmission;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectApplicationQuestion;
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
import com.cpt202.backend.repository.ApplicationInterviewRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ApplicationSubmissionRepository;
import com.cpt202.backend.repository.ProjectApplicationQuestionRepository;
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
    "spring.datasource.url=jdbc:h2:mem:teacher-application-tools;MODE=MYSQL;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never",
    "app.seed.reset-on-startup=false"
})
@AutoConfigureMockMvc
@Transactional
class TeacherApplicationToolsIntegrationTest {

    private static final String PASSWORD = "Password123!";
    private static final List<String> SINGLE_INVITE_SLOTS = List.of(
        "2026-05-07 09:00:00",
        "2026-05-07 09:30:00"
    );
    private static final List<String> BATCH_SCHEDULE_SLOTS = List.of(
        "2026-05-08 10:00:00",
        "2026-05-08 10:30:00"
    );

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
    private ProjectApplicationQuestionRepository projectApplicationQuestionRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApplicationSubmissionRepository applicationSubmissionRepository;

    @Autowired
    private ApplicationInterviewRepository applicationInterviewRepository;

    @Autowired
    private SystemPolicySettingsRepository settingsRepository;

    private String studentUsername;
    private String teacherUsername;
    private String publishedProjectCode;
    private String secondRoundProjectCode;
    private String resumeUrl;
    private Teacher teacher;
    private Student student;

    @BeforeEach
    void setUpTeacherApplicationToolsData() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toLowerCase();
        publishedProjectCode = "TP" + suffix.toUpperCase().substring(0, 8);
        secondRoundProjectCode = "TS" + suffix.toUpperCase().substring(0, 8);
        resumeUrl = "/uploads/resumes/tools-" + suffix + ".pdf";

        SystemPolicySettings settings = settingsRepository.findById(1L).orElseGet(() ->
            SystemPolicySettings.builder()
                .settingsId(1L)
                .recommendationPolicy(RecommendationPolicy.DEFAULT)
                .build()
        );
        settings.setSecondRoundEnabled(true);
        settings.setSecondRoundInitializedAt(LocalDateTime.now().minusMinutes(5));
        settings.setBlindRecruiting(false);
        settings.setRecommendationPolicy(RecommendationPolicy.DEFAULT);
        settingsRepository.saveAndFlush(settings);

        student = studentRepository.saveAndFlush(Student.builder()
            .name("Teacher Tools Student")
            .department("Computer Science")
            .major("Software Engineering")
            .grade(StudentGrade.JUNIOR)
            .studentNo("TT-" + suffix)
            .skills(List.of("Spring Boot", "Vue"))
            .resumeMetadata(List.of(resumeMetadataItem("tools.pdf", resumeUrl, true)))
            .profileSummary("Student for Module 6 application tools coverage")
            .build());
        studentUsername = "tools.student." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(studentUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(studentUsername + "@example.test")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        teacher = teacherRepository.saveAndFlush(Teacher.builder()
            .name("Teacher Tools Supervisor")
            .department("Computer Science")
            .profileSummary("Teacher for Module 6 application tools coverage")
            .build());
        teacherUsername = "tools.teacher." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(teacherUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(teacherUsername + "@example.test")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .build());

        projectRepository.saveAndFlush(Project.builder()
            .projectCode(secondRoundProjectCode)
            .title("Second Round Tools Project " + suffix)
            .description("Project used to prove Module 6 scheduling ignores second-round applications.")
            .keywords("teacher-tools-second-round")
            .topicArea("Teacher Tools")
            .cycleCode("2026-Spring")
            .requiredSkills(List.of("Spring Boot"))
            .capacity(2)
            .currentMembers(0)
            .raPositions(1)
            .tags(List.of("Teacher Tools"))
            .status(ProjectStatus.AVAILABLE)
            .secondRoundRequested(true)
            .secondRoundRequestedAt(LocalDateTime.now().minusMinutes(3))
            .teacher(teacher)
            .build());
    }

    @Test
    @DisplayName("teacher can publish projects and use interview scheduling tools for normal applications")
    void shouldPublishProjectAndScheduleNormalApplications() throws Exception {
        String teacherToken = loginAndGetToken(teacherUsername);

        assertBusinessSuccess(postJson(
            "/api/flow/teacher/projects",
            teacherToken,
            Map.of(
                "projectCode", publishedProjectCode,
                "title", "Teacher Tools Published Project",
                "capacity", 3,
                "offerLimit", 3,
                "department", "Computer Science",
                "location", "Online",
                "description", "Project published through Module 6 teacher tools.",
                "additionalQuestions", List.of("Why do you want to join this project?")
            )
        ));

        Project publishedProject = projectRepository.findById(publishedProjectCode)
            .orElseThrow(() -> new IllegalStateException("Published project not found"));
        assertThat(publishedProject.getStatus()).isEqualTo(ProjectStatus.AVAILABLE);
        assertThat(publishedProject.getTeacher().getTeacherId()).isEqualTo(teacher.getTeacherId());

        List<ProjectApplicationQuestion> questions = projectApplicationQuestionRepository
            .findByProjectProjectCodeOrderBySortOrderAsc(publishedProjectCode);
        assertThat(questions).extracting(ProjectApplicationQuestion::getQuestionText)
            .containsExactly("Why do you want to join this project?");

        JsonNode teacherDashboard = getJson("/api/flow/teacher/dashboard", teacherToken);
        assertBusinessSuccess(teacherDashboard);
        assertThat(teacherDashboard.path("data").path("projects").findValuesAsText("projectCode"))
            .contains(publishedProjectCode);

        Application normalApplication = saveApplication(publishedProject, ApplicationRound.NORMAL);
        assertBusinessSuccess(postJson(
            "/api/flow/teacher/applications/" + normalApplication.getApplicationId() + "/interview",
            teacherToken,
            Map.of("slots", SINGLE_INVITE_SLOTS)
        ));

        ApplicationInterview singleInvite = applicationInterviewRepository.findById(normalApplication.getApplicationId())
            .orElseThrow(() -> new IllegalStateException("Single invite interview row not found"));
        assertThat(singleInvite.getInterviewSlots()).containsExactlyElementsOf(SINGLE_INVITE_SLOTS);
        assertThat(singleInvite.getInterviewMode()).isNull();
        assertThat(singleInvite.getInterviewLocationOrLink()).isNull();
        assertThat(singleInvite.getInterviewAccepted()).isNull();

        assertBusinessSuccess(postJson(
            "/api/flow/teacher/schedule",
            teacherToken,
            Map.of(
                "applicationIds", List.of(normalApplication.getApplicationId()),
                "mode", "online",
                "locationOrLink", "https://meeting.example/module6",
                "slots", BATCH_SCHEDULE_SLOTS
            )
        ));

        ApplicationInterview batchSchedule = applicationInterviewRepository.findById(normalApplication.getApplicationId())
            .orElseThrow(() -> new IllegalStateException("Batch schedule interview row not found"));
        assertThat(batchSchedule.getInterviewSlots()).containsExactlyElementsOf(BATCH_SCHEDULE_SLOTS);
        assertThat(batchSchedule.getInterviewMode()).isEqualTo("online");
        assertThat(batchSchedule.getInterviewLocationOrLink()).isEqualTo("https://meeting.example/module6");
    }

    @Test
    @DisplayName("second-round applications are not handled by Module 6 interview scheduling")
    void shouldSkipSecondRoundApplicationsInTeacherSchedulingTools() throws Exception {
        String teacherToken = loginAndGetToken(teacherUsername);
        Project secondRoundProject = projectRepository.findById(secondRoundProjectCode)
            .orElseThrow(() -> new IllegalStateException("Second-round project not found"));
        Application secondRoundApplication = saveApplication(secondRoundProject, ApplicationRound.SECOND_ROUND);

        JsonNode singleInviteResult = postJson(
            "/api/flow/teacher/applications/" + secondRoundApplication.getApplicationId() + "/interview",
            teacherToken,
            Map.of("slots", SINGLE_INVITE_SLOTS)
        );
        assertBusinessFailure(singleInviteResult, "Second-round applications skip the interview stage");
        assertThat(applicationInterviewRepository.findById(secondRoundApplication.getApplicationId())).isEmpty();

        assertBusinessSuccess(postJson(
            "/api/flow/teacher/schedule",
            teacherToken,
            Map.of(
                "applicationIds", List.of(secondRoundApplication.getApplicationId()),
                "mode", "online",
                "locationOrLink", "https://meeting.example/second-round",
                "slots", BATCH_SCHEDULE_SLOTS
            )
        ));

        assertThat(applicationInterviewRepository.findById(secondRoundApplication.getApplicationId())).isEmpty();
        Application unchangedApplication = applicationRepository.findById(secondRoundApplication.getApplicationId())
            .orElseThrow(() -> new IllegalStateException("Second-round application not found"));
        assertThat(unchangedApplication.getApplicationRound()).isEqualTo(ApplicationRound.SECOND_ROUND);
        assertThat(unchangedApplication.getStatus()).isEqualTo(ApplicationStatus.PENDING);
    }

    private Application saveApplication(Project project, ApplicationRound round) {
        Application application = applicationRepository.saveAndFlush(Application.builder()
            .project(project)
            .teacher(project.getTeacher())
            .student(student)
            .applyTime(LocalDateTime.now().minusMinutes(5))
            .status(ApplicationStatus.PENDING)
            .applicationRound(round)
            .build());
        applicationSubmissionRepository.saveAndFlush(ApplicationSubmission.builder()
            .application(application)
            .selectedResumeUrl(resumeUrl)
            .selectedResumeLabel("tools.pdf")
            .coverLetter("Teacher application tools coverage")
            .groupLeaderRequest(false)
            .requestedRole(ProjectMemberRole.MEMBER)
            .build());
        return application;
    }

    private JsonNode getJson(String url, String token) throws Exception {
        MvcResult result = mockMvc.perform(get(url)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode postJson(String url, String token, Object body) throws Exception {
        MvcResult result = mockMvc.perform(post(url)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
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

    private void assertBusinessFailure(JsonNode response, String message) {
        assertThat(response.path("code").asInt()).isEqualTo(400);
        assertThat(response.path("message").asText()).isEqualTo(message);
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
