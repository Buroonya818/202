package com.cpt202.backend.integration.flow;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationQuestionAnswer;
import com.cpt202.backend.entity.ApplicationSubmission;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectApplicationQuestion;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.enums.StudentGrade;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationQuestionAnswerRepository;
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
    "spring.datasource.url=jdbc:h2:mem:application-question-flow;MODE=MYSQL;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never",
    "app.seed.reset-on-startup=false"
})
@AutoConfigureMockMvc
@Transactional
class ApplicationQuestionFlowIntegrationTest {

    private static final String PASSWORD = "Password123!";
    private static final String INTEREST_QUESTION = "Why are you interested in this topic?";
    private static final String EXPERIENCE_QUESTION = "What relevant experience do you have?";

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
    private ProjectApplicationQuestionRepository projectApplicationQuestionRepository;

    @Autowired
    private ApplicationQuestionAnswerRepository applicationQuestionAnswerRepository;

    @Autowired
    private SystemPolicySettingsRepository settingsRepository;

    private String studentUsername;
    private String teacherUsername;
    private String projectCode;
    private String uniqueKeyword;
    private String resumeUrl;

    @BeforeEach
    void setUpApplicationQuestionFlowData() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toLowerCase();
        uniqueKeyword = "ApplicationQuestion" + suffix;
        projectCode = "AQ" + suffix.toUpperCase();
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
            .name("Application Question Student")
            .department("Computer Science")
            .major("Software Engineering")
            .grade(StudentGrade.JUNIOR)
            .studentNo("AQ-" + suffix)
            .skills(List.of("Vue", "Spring Boot"))
            .resumeMetadata(List.of(resumeMetadataItem(uniqueKeyword + ".pdf", resumeUrl, true)))
            .profileSummary("Student for application question integration coverage")
            .build());
        studentUsername = "aq.student." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(studentUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(studentUsername + "@example.test")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        Teacher teacher = teacherRepository.saveAndFlush(Teacher.builder()
            .name("Application Question Teacher")
            .department("Computer Science")
            .profileSummary("Teacher for application question integration coverage")
            .build());
        teacherUsername = "aq.teacher." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(teacherUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(teacherUsername + "@example.test")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .build());
    }

    @Test
    @DisplayName("teacher-defined application questions are published, answered, and shown to teacher review")
    void shouldPersistAndReviewTeacherDefinedApplicationQuestions() throws Exception {
        String teacherToken = loginAndGetToken(teacherUsername);
        String studentToken = loginAndGetToken(studentUsername);

        assertBusinessSuccess(postJson(
            "/api/flow/teacher/projects",
            teacherToken,
            Map.of(
                "projectCode", projectCode,
                "title", uniqueKeyword + " Project",
                "capacity", 3,
                "offerLimit", 3,
                "department", "Computer Science",
                "location", "Online",
                "description", "A project with teacher-defined application questions.",
                "additionalQuestions", List.of(INTEREST_QUESTION, EXPERIENCE_QUESTION)
            )
        ));

        Project savedProject = projectRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalStateException("Published project not found"));
        assertThat(savedProject.getRequiredSkills()).doesNotContain(INTEREST_QUESTION, EXPERIENCE_QUESTION);

        List<ProjectApplicationQuestion> questions = projectApplicationQuestionRepository
            .findByProjectProjectCodeOrderBySortOrderAsc(projectCode);
        assertThat(questions)
            .extracting(ProjectApplicationQuestion::getQuestionText)
            .containsExactly(INTEREST_QUESTION, EXPERIENCE_QUESTION);
        assertThat(questions)
            .extracting(ProjectApplicationQuestion::getSortOrder)
            .containsExactly(0, 1);

        JsonNode hallProject = onlyProject(getJson("/api/browse-projects/student/projects", studentToken));
        assertThat(hallProject.path("applicationQuestions").findValuesAsText("questionText"))
            .containsExactly(INTEREST_QUESTION, EXPERIENCE_QUESTION);

        JsonNode missingAnswerResult = postJson(
            "/api/browse-projects/student/applications",
            studentToken,
            applicationPayload(List.of())
        );
        assertBusinessFailure(missingAnswerResult, "Please answer all additional project questions.");

        assertBusinessSuccess(postJson(
            "/api/browse-projects/student/applications",
            studentToken,
            applicationPayload(List.of(
                Map.of(
                    "questionId", questions.get(0).getQuestionId(),
                    "answerText", "I want to explore applied software engineering research."
                ),
                Map.of(
                    "questionId", questions.get(1).getQuestionId(),
                    "answerText", "I have built Vue and Spring Boot coursework projects."
                )
            ))
        ));

        Application savedApplication = onlyApplication();
        // Regression coverage for the major Application database redesign.
        assertThat(savedApplication.getApplicationRound()).isEqualTo(ApplicationRound.NORMAL);
        ApplicationSubmission submission = applicationSubmissionRepository.findById(savedApplication.getApplicationId())
            .orElseThrow(() -> new IllegalStateException("Submission row not found"));
        assertThat(submission.getSelectedResumeUrl()).isEqualTo(resumeUrl);
        assertThat(submission.getSelectedResumeLabel()).isEqualTo(uniqueKeyword + ".pdf");
        assertThat(submission.getCoverLetter()).isEqualTo("I want to join this project through the question-aware quick apply flow.");
        assertThat(submission.getGroupLeaderRequest()).isFalse();
        List<ApplicationQuestionAnswer> answers = applicationQuestionAnswerRepository
            .findByApplicationApplicationIdOrderByQuestionSortOrderAsc(savedApplication.getApplicationId());
        assertThat(answers)
            .extracting(answer -> answer.getQuestion().getQuestionText())
            .containsExactly(INTEREST_QUESTION, EXPERIENCE_QUESTION);
        assertThat(answers)
            .extracting(ApplicationQuestionAnswer::getAnswerText)
            .containsExactly(
                "I want to explore applied software engineering research.",
                "I have built Vue and Spring Boot coursework projects."
            );

        JsonNode teacherDashboard = getJson("/api/flow/teacher/dashboard", teacherToken);
        JsonNode teacherApplication = onlyApplicationCard(teacherDashboard);
        assertThat(teacherApplication.path("secondRoundApplication").asBoolean()).isFalse();
        assertThat(teacherApplication.path("selectedResumeUrl").asText()).isEqualTo(resumeUrl);
        assertThat(teacherApplication.path("selectedResumeLabel").asText()).isEqualTo(uniqueKeyword + ".pdf");
        assertThat(teacherApplication.path("coverLetter").asText()).isEqualTo("I want to join this project through the question-aware quick apply flow.");
        assertThat(teacherApplication.path("additionalQuestionAnswers").findValuesAsText("question"))
            .containsExactly(INTEREST_QUESTION, EXPERIENCE_QUESTION);
        assertThat(teacherApplication.path("additionalQuestionAnswers").findValuesAsText("answer"))
            .containsExactly(
                "I want to explore applied software engineering research.",
                "I have built Vue and Spring Boot coursework projects."
            );
    }

    private Map<String, Object> applicationPayload(List<Map<String, Object>> questionAnswers) {
        return Map.of(
            "projectCode", projectCode,
            "selectedResumeUrl", resumeUrl,
            "selectedResumeLabel", uniqueKeyword + ".pdf",
            "motivation", "I want to join this project through the question-aware quick apply flow.",
            "groupLeaderRequest", false,
            "questionAnswers", questionAnswers
        );
    }

    private JsonNode getJson(String url, String token) throws Exception {
        MvcResult result = mockMvc.perform(get(url)
                .param("keyword", uniqueKeyword)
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

    private void assertBusinessSuccess(JsonNode response) {
        assertThat(response.path("code").asInt()).isEqualTo(200);
    }

    private void assertBusinessFailure(JsonNode response, String message) {
        assertThat(response.path("code").asInt()).isEqualTo(400);
        assertThat(response.path("message").asText()).isEqualTo(message);
    }

    private JsonNode onlyProject(JsonNode response) {
        assertBusinessSuccess(response);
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
        assertBusinessSuccess(response);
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
        assertBusinessSuccess(response);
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
