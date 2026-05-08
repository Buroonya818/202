package com.cpt202.backend.module7;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectShowcaseProfile;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectLikeRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.ProjectShowcaseProfileRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.cpt202.backend.util.JwtUtils;
import jakarta.transaction.Transactional;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("ShowcaseController Integration Tests")
class ShowcaseControllerIntegrationTest {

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
    private ProjectShowcaseProfileRepository projectShowcaseProfileRepository;

    @Autowired
    private ProjectLikeRepository projectLikeRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    private Account studentAccount;
    private String studentToken;
    private Project project;

    @BeforeEach
    void setUp() {
        Teacher teacher = teacherRepository.save(Teacher.builder()
            .name("Dr. Test Teacher")
            .department("Engineering")
            .build());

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
            .projectCode("PROJ-001")
            .title("Showcase Project")
            .description("A showcase project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .status(ProjectStatus.COMPLETED)
            .requiredSkills(List.of("Java"))
            .tags(List.of("Backend"))
            .build());

        projectShowcaseProfileRepository.save(ProjectShowcaseProfile.builder()
            .project(project)
            .posterUrl("https://example.com/poster.jpg")
            .academicYear(2025)
            .build());
    }

    @Test
    @DisplayName("GET /showcase 有授权应返回展示柜仪表板")
    void shouldGetShowcaseDashboardWithAuth() throws Exception {
        mockMvc.perform(get("/api/flow/showcase")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.projects").isArray());
    }

    @Test
    @DisplayName("GET /showcase 无Authorization应返回401")
    void shouldRejectUnauthorizedDashboard() throws Exception {
        mockMvc.perform(get("/api/flow/showcase"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("GET /showcase 应该支持关键字查询")
    void shouldFilterByKeyword() throws Exception {
        mockMvc.perform(get("/api/flow/showcase")
                .header("Authorization", "Bearer " + studentToken)
                .param("keyword", "Showcase"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("GET /showcase 应该支持学年过滤")
    void shouldFilterByYear() throws Exception {
        mockMvc.perform(get("/api/flow/showcase")
                .header("Authorization", "Bearer " + studentToken)
                .param("year", "2025"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("POST /showcase/{projectCode}/like 有授权应点赞项目")
    void shouldLikeProjectWithAuth() throws Exception {
        mockMvc.perform(post("/api/flow/showcase/" + project.getProjectCode() + "/like")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("POST /showcase/{projectCode}/like 无Authorization应返回401")
    void shouldRejectUnauthorizedLike() throws Exception {
        mockMvc.perform(post("/api/flow/showcase/" + project.getProjectCode() + "/like"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("DELETE /showcase/{projectCode}/like 有授权应取消点赞项目")
    void shouldUnlikeProjectWithAuth() throws Exception {
        mockMvc.perform(post("/api/flow/showcase/" + project.getProjectCode() + "/like")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk());

        mockMvc.perform(delete("/api/flow/showcase/" + project.getProjectCode() + "/like")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("DELETE /showcase/{projectCode}/like 无Authorization应返回401")
    void shouldRejectUnauthorizedUnlike() throws Exception {
        mockMvc.perform(delete("/api/flow/showcase/" + project.getProjectCode() + "/like"))
            .andExpect(jsonPath("$.code").value(401));
    }
}
