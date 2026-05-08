package com.cpt202.backend.module6;

import com.cpt202.backend.dto.flow.BatchScheduleRequest;
import com.cpt202.backend.dto.flow.InterviewInviteRequest;
import com.cpt202.backend.dto.flow.PublishProjectRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.repository.AccountRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("TeacherApplicationToolsController Integration Tests")
class TeacherApplicationToolsControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private ObjectMapper objectMapper;

    private Account teacherAccount;
    private String teacherToken;
    private Teacher teacher;
    private Project project;
    private Application application;

    @BeforeEach
    void setUp() {
        teacher = teacherRepository.save(Teacher.builder()
            .name("Dr. Test Teacher")
            .department("Engineering")
            .build());

        teacherAccount = accountRepository.save(Account.builder()
            .username("teacher1")
            .password(passwordEncoder.encode("Password123"))
            .email("teacher@example.com")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .build());

        teacherToken = jwtUtils.generateToken(teacherAccount);

        Student student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("CS")
            .resumeMetadata(List.of(Map.of("url", "https://example.com/resume.pdf")))
            .build());

        project = projectRepository.save(Project.builder()
            .projectCode("TEST-001")
            .title("Test Project")
            .description("A test project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .build());

        application = applicationRepository.save(Application.builder()
            .project(project)
            .teacher(teacher)
            .student(student)
            .applyTime(LocalDateTime.now())
            .status(ApplicationStatus.PENDING)
            .build());
    }

    @Test
    @DisplayName("POST /teacher/applications/{applicationId}/interview 有授权应邀请面试")
    void shouldInviteInterviewWithAuth() throws Exception {
        InterviewInviteRequest request = new InterviewInviteRequest();
        request.setSlots(List.of("2026-05-10 10:00", "2026-05-11 14:00"));

        mockMvc.perform(post("/api/flow/teacher/applications/" + application.getApplicationId() + "/interview")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").isNumber());
    }

    @Test
    @DisplayName("POST /teacher/applications/{applicationId}/interview 无Authorization应返回401")
    void shouldRejectUnauthorizedInterview() throws Exception {
        InterviewInviteRequest request = new InterviewInviteRequest();
        request.setSlots(List.of("2026-05-10 10:00", "2026-05-11 14:00"));

        mockMvc.perform(post("/api/flow/teacher/applications/" + application.getApplicationId() + "/interview")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /teacher/schedule 有授权应批量安排面试")
    void shouldBatchScheduleWithAuth() throws Exception {
        BatchScheduleRequest request = new BatchScheduleRequest(
            List.of(application.getApplicationId()),
            "online",
            "https://zoom.us/meeting",
            List.of("2026-05-10 10:00", "2026-05-11 14:00")
        );

        mockMvc.perform(post("/api/flow/teacher/schedule")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").isNumber());
    }

    @Test
    @DisplayName("POST /teacher/schedule 无Authorization应返回401")
    void shouldRejectUnauthorizedBatchSchedule() throws Exception {
        BatchScheduleRequest request = new BatchScheduleRequest(
            List.of(application.getApplicationId()),
            "online",
            "https://zoom.us/meeting",
            List.of("2026-05-10 10:00", "2026-05-11 14:00")
        );

        mockMvc.perform(post("/api/flow/teacher/schedule")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /teacher/projects 有授权应发布项目")
    void shouldPublishProjectWithAuth() throws Exception {
        PublishProjectRequest request = new PublishProjectRequest(
            "New Project",
            "NEW-PROJ-01",
            5,
            null,
            "Engineering",
            null,
            "Description",
            List.of("Question 1", "Question 2")
        );

        mockMvc.perform(post("/api/flow/teacher/projects")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("POST /teacher/projects 无Authorization应返回401")
    void shouldRejectUnauthorizedPublish() throws Exception {
        PublishProjectRequest request = new PublishProjectRequest(
            "New Project",
            "NEW-PROJ-02",
            5,
            null,
            "Engineering",
            null,
            "Description",
            List.of()
        );

        mockMvc.perform(post("/api/flow/teacher/projects")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /teacher/projects 重复项目代码应返回错误")
    void shouldRejectDuplicateProjectCode() throws Exception {
        PublishProjectRequest request = new PublishProjectRequest(
            "Duplicate Project",
            project.getProjectCode(),
            5,
            null,
            "Engineering",
            null,
            "Description",
            List.of()
        );

        mockMvc.perform(post("/api/flow/teacher/projects")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("POST /teacher/projects 验证JWT认证")
    void shouldVerifyJWTAuthentication() throws Exception {
        PublishProjectRequest request = new PublishProjectRequest(
            "New Project",
            "NEW-PROJ-03",
            5,
            null,
            "Engineering",
            null,
            "Description",
            List.of()
        );

        mockMvc.perform(post("/api/flow/teacher/projects")
                .header("Authorization", "Bearer invalid-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(jsonPath("$.code").value(401));
    }
}
