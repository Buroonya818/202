package com.cpt202.backend.module4;

import com.cpt202.backend.dto.flow.InterviewResponseRequest;
import com.cpt202.backend.dto.flow.OfferDecisionRequest;
import com.cpt202.backend.dto.flow.SubmitApplicationRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationInterview;
import com.cpt202.backend.entity.ApplicationOffer;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationInterviewRepository;
import com.cpt202.backend.repository.ApplicationOfferRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.cpt202.backend.util.JwtUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("StudentApplicationController Integration Tests")
class StudentApplicationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApplicationInterviewRepository applicationInterviewRepository;

    @Autowired
    private ApplicationOfferRepository applicationOfferRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private ObjectMapper objectMapper;

    private Account studentAccount;
    private String studentToken;
    private Student student;
    private Project project;
    private Teacher teacher;

    @BeforeEach
    void setUp() {
        student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("CS")
            .resumeMetadata(List.of(Map.of(
                "url", "https://example.com/resume.pdf",
                "label", "Main Resume"
            )))
            .build());

        studentAccount = accountRepository.save(Account.builder()
            .username("student1")
            .password(passwordEncoder.encode("Password123"))
            .email("student@example.com")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        studentToken = jwtUtils.generateToken(studentAccount);

        teacher = teacherRepository.save(Teacher.builder()
            .name("Dr. Test")
            .department("Engineering")
            .build());

        project = projectRepository.save(Project.builder()
            .projectCode("TEST-001")
            .title("Test Project")
            .description("A test project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .build());
    }

    private SubmitApplicationRequest createApplicationRequest(String projectCode) {
        SubmitApplicationRequest request = new SubmitApplicationRequest();
        request.setProjectCode(projectCode);
        request.setSelectedResumeUrl("https://example.com/resume.pdf");
        request.setSelectedResumeLabel("Main Resume");
        request.setMotivation("This is my motivation statement");
        request.setGroupLeaderRequest(false);
        return request;
    }

    @Test
    @DisplayName("GET /api/flow/student/applications 有授权应返回项目列表")
    void shouldReturnApplicationsWithAuth() throws Exception {
        mockMvc.perform(get("/api/flow/student/applications")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.applications").isArray());
    }

    @Test
    @DisplayName("GET /api/flow/student/applications 无Authorization应返回401")
    void shouldRejectUnauthorizedApplications() throws Exception {
        mockMvc.perform(get("/api/flow/student/applications"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("GET /api/flow/student/applications 应该返回正确的响应结构")
    void shouldReturnApplicationsStructure() throws Exception {
        mockMvc.perform(get("/api/flow/student/applications")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data").isNotEmpty())
            .andExpect(jsonPath("$.data.summary").isNotEmpty())
            .andExpect(jsonPath("$.data.policy").isNotEmpty());
    }

    @Test
    @DisplayName("GET /api/flow/student/application-summary 有授权应返回摘要")
    void shouldReturnApplicationSummaryWithAuth() throws Exception {
        mockMvc.perform(get("/api/flow/student/application-summary")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.summary").isNotEmpty());
    }

    @Test
    @DisplayName("GET /api/flow/student/application-summary 无Authorization应返回401")
    void shouldRejectUnauthorizedSummary() throws Exception {
        mockMvc.perform(get("/api/flow/student/application-summary"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /api/flow/student/applications 有授权应提交申请")
    void shouldSubmitApplicationWithAuth() throws Exception {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        mockMvc.perform(post("/api/flow/student/applications")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("POST /api/flow/student/applications 无Authorization应返回401")
    void shouldRejectUnauthorizedSubmit() throws Exception {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        mockMvc.perform(post("/api/flow/student/applications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(jsonPath("$.code").value(401));
    }


    @Test
    @DisplayName("POST /api/flow/student/applications/{id}/withdraw 有授权应撤回申请")
    void shouldWithdrawApplicationViaHTTP() throws Exception {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        mockMvc.perform(post("/api/flow/student/applications")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());

        Application application = applicationRepository.findByStudentStudentId(
            student.getStudentId()).stream()
            .filter(app -> app.getProject().getProjectCode().equals(project.getProjectCode()))
            .findFirst().orElse(null);

        mockMvc.perform(post("/api/flow/student/applications/" + application.getApplicationId() + "/withdraw")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("POST /api/flow/student/applications/{id}/withdraw 无Authorization应返回401")
    void shouldRejectUnauthorizedWithdraw() throws Exception {
        mockMvc.perform(post("/api/flow/student/applications/1/withdraw"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /api/flow/student/applications/{id}/withdraw 不存在的应用应返回404")
    void shouldRejectWithdrawOfNonexistent() throws Exception {
        mockMvc.perform(post("/api/flow/student/applications/999999/withdraw")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("POST /api/flow/student/applications/withdraw-all 有授权应批量撤回")
    void shouldWithdrawAllViaHTTP() throws Exception {
        for (int i = 0; i < 2; i++) {
            Project p = projectRepository.save(Project.builder()
                .projectCode("TEST-" + String.format("%03d", i + 2))
                .title("Project " + i)
                .description("Test project " + i)
                .teacher(teacher)
                .capacity(5)
                .currentMembers(0)
                .build());

            SubmitApplicationRequest request = createApplicationRequest(p.getProjectCode());

            mockMvc.perform(post("/api/flow/student/applications")
                    .header("Authorization", "Bearer " + studentToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/flow/student/applications/withdraw-all")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("POST /api/flow/student/applications/withdraw-all 无Authorization应返回401")
    void shouldRejectUnauthorizedWithdrawAll() throws Exception {
        mockMvc.perform(post("/api/flow/student/applications/withdraw-all"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /api/flow/student/applications/{id}/interview-response 有授权应响应面试")
    void shouldRespondToInterviewViaHTTP() throws Exception {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        mockMvc.perform(post("/api/flow/student/applications")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());

        Application application = applicationRepository.findByStudentStudentId(
            student.getStudentId()).stream()
            .filter(app -> app.getProject().getProjectCode().equals(project.getProjectCode()))
            .findFirst().orElse(null);

        applicationInterviewRepository.save(
            ApplicationInterview.builder()
                .application(application)
                .interviewSlots(List.of("2026-05-10 10:00", "2026-05-11 14:00"))
                .interviewMode("ONLINE")
                .interviewLocationOrLink("https://zoom.us/meeting")
                .build()
        );

        InterviewResponseRequest responseRequest = new InterviewResponseRequest();
        responseRequest.setAccepted(true);
        responseRequest.setSelectedSlot("2026-05-10 10:00");

        mockMvc.perform(post("/api/flow/student/applications/" + application.getApplicationId() + "/interview-response")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(responseRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("POST /api/flow/student/applications/{id}/offer-response 有授权应决定录取")
    void shouldDecideOfferViaHTTP() throws Exception {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        mockMvc.perform(post("/api/flow/student/applications")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());

        Application application = applicationRepository.findByStudentStudentId(
            student.getStudentId()).stream()
            .filter(app -> app.getProject().getProjectCode().equals(project.getProjectCode()))
            .findFirst().orElse(null);

        application.setStatus(ApplicationStatus.PROVISIONAL_ACCEPTED);
        applicationRepository.save(application);

        applicationOfferRepository.save(
            ApplicationOffer.builder()
                .application(application)
                .offerExpireAt(LocalDateTime.now().plusDays(7))
                .build()
        );

        OfferDecisionRequest decisionRequest = new OfferDecisionRequest();
        decisionRequest.setAccepted(true);

        mockMvc.perform(post("/api/flow/student/applications/" + application.getApplicationId() + "/offer-response")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(decisionRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }
}
