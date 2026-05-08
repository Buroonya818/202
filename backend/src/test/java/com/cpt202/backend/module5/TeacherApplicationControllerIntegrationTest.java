package com.cpt202.backend.module5;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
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
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("TeacherApplicationController Integration Tests")
class TeacherApplicationControllerIntegrationTest {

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
    private SystemPolicySettingsRepository systemPolicySettingsRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private ObjectMapper objectMapper;

    private Account teacherAccount;
    private String teacherToken;
    private Account studentAccount;
    private String studentToken;
    private Teacher teacher;
    private Project project;

    @BeforeEach
    void setUp() {
        systemPolicySettingsRepository.deleteAll();
        systemPolicySettingsRepository.save(SystemPolicySettings.builder()
            .recommendationPolicy(RecommendationPolicy.DEFAULT)
            .secondRoundEnabled(true)
            .secondRoundInitializedAt(LocalDateTime.now().minusDays(1))
            .build());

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

        studentAccount = accountRepository.save(Account.builder()
            .username("student1")
            .password(passwordEncoder.encode("Password123"))
            .email("student@example.com")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        studentToken = jwtUtils.generateToken(studentAccount);

        project = projectRepository.save(Project.builder()
            .projectCode("TEST-001")
            .title("Test Project")
            .description("A test project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .build());
    }

    @Test
    @DisplayName("POST /teacher/projects/{projectCode}/second-round-request 有授权应请求第二轮")
    void shouldRequestSecondRoundWithAuth() throws Exception {
        mockMvc.perform(post("/api/flow/teacher/projects/" + project.getProjectCode() + "/second-round-request")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("POST /teacher/projects/{projectCode}/second-round-request 无Authorization应返回401")
    void shouldRejectUnauthorizedSecondRound() throws Exception {
        mockMvc.perform(post("/api/flow/teacher/projects/" + project.getProjectCode() + "/second-round-request"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /teacher/projects/{projectCode}/second-round-request 不存在的项目应返回错误")
    void shouldReturnErrorForNonexistentProject() throws Exception {
        mockMvc.perform(post("/api/flow/teacher/projects/INVALID-PROJECT/second-round-request")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("POST /teacher/projects/{projectCode}/second-round-request 返回正确的响应结构")
    void shouldReturnCorrectResponseStructure() throws Exception {
        mockMvc.perform(post("/api/flow/teacher/projects/" + project.getProjectCode() + "/second-round-request")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").isNumber())
            .andExpect(jsonPath("$.message").isString());
    }

    @Test
    @DisplayName("POST /student/delegated/offers 有授权应发放delegated offer")
    void shouldDelegatedIssueOffersWithAuth() throws Exception {
        mockMvc.perform(post("/api/flow/student/delegated/offers")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /student/delegated/offers 无Authorization应返回401")
    void shouldRejectUnauthorizedDelegated() throws Exception {
        mockMvc.perform(post("/api/flow/student/delegated/offers"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /teacher/projects/{projectCode}/second-round-request 确认调用成功")
    void shouldConfirmSecondRoundSuccess() throws Exception {
        mockMvc.perform(post("/api/flow/teacher/projects/" + project.getProjectCode() + "/second-round-request")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        Project updated = projectRepository.findById(project.getProjectCode()).orElse(null);
        assert updated != null;
        assert updated.getSecondRoundRequested();
    }

    @Test
    @DisplayName("验证JWT认证是否生效")
    void shouldVerifyJWTAuthentication() throws Exception {
        mockMvc.perform(post("/api/flow/teacher/projects/" + project.getProjectCode() + "/second-round-request")
                .header("Authorization", "Bearer invalid-token"))
            .andExpect(jsonPath("$.code").value(401));
    }
}
