package com.cpt202.backend.module3;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.FavoriteProjectRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.cpt202.backend.util.JwtUtils;
import jakarta.transaction.Transactional;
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
@DisplayName("BrowseProjectsStudentController Integration Tests")
class BrowseProjectsStudentControllerIntegrationTest {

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
    private FavoriteProjectRepository favoriteProjectRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    private Account studentAccount;
    private String studentToken;
    private Project project;

    @BeforeEach
    void setUp() {
        Student student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("CS")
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

        Teacher teacher = teacherRepository.save(Teacher.builder()
            .name("Dr. Test")
            .department("Engineering")
            .build());

        project = projectRepository.save(Project.builder()
            .projectCode("TEST-001")
            .title("Test Project")
            .description("A test project")
            .status(ProjectStatus.AVAILABLE)
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .build());
    }

    @Test
    @DisplayName("GET /api/browse-projects/student/projects 应该返回项目列表")
    void shouldReturnProjectsWithAuth() throws Exception {
        mockMvc.perform(get("/api/browse-projects/student/projects")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.projects").isArray());
    }

    @Test
    @DisplayName("GET /api/browse-projects/student/projects 无Authorization应返回401")
    void shouldRejectUnauthorizedProjects() throws Exception {
        mockMvc.perform(get("/api/browse-projects/student/projects"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("GET /api/browse-projects/student/projects 支持过滤参数")
    void shouldFilterProjectsByQueryParams() throws Exception {
        mockMvc.perform(get("/api/browse-projects/student/projects")
                .param("keyword", "Test")
                .param("department", "Engineering")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("GET /api/browse-projects/student/favorites 应该返回收藏项目")
    void shouldReturnFavoriteProjects() throws Exception {
        mockMvc.perform(get("/api/browse-projects/student/favorites")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("GET /api/browse-projects/student/favorites 无Authorization应返回401")
    void shouldRejectUnauthorizedFavorites() throws Exception {
        mockMvc.perform(get("/api/browse-projects/student/favorites"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /api/browse-projects/student/favorites/{projectCode} 应该添加收藏")
    void shouldAddFavoriteWithAuth() throws Exception {
        mockMvc.perform(post("/api/browse-projects/student/favorites/" + project.getProjectCode())
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("POST /api/browse-projects/student/favorites/{projectCode} 无Authorization应返回401")
    void shouldRejectAddFavoriteUnauthorized() throws Exception {
        mockMvc.perform(post("/api/browse-projects/student/favorites/" + project.getProjectCode()))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /api/browse-projects/student/favorites/{projectCode} 重复添加也应成功")
    void shouldHandleDuplicateFavoriteSubmission() throws Exception {
        mockMvc.perform(post("/api/browse-projects/student/favorites/" + project.getProjectCode())
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(post("/api/browse-projects/student/favorites/" + project.getProjectCode())
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("DELETE /api/browse-projects/student/favorites/{projectCode} 应该删除收藏")
    void shouldRemoveFavoriteWithAuth() throws Exception {
        mockMvc.perform(post("/api/browse-projects/student/favorites/" + project.getProjectCode())
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk());

        mockMvc.perform(delete("/api/browse-projects/student/favorites/" + project.getProjectCode())
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("DELETE /api/browse-projects/student/favorites/{projectCode} 无Authorization应返回401")
    void shouldRejectRemoveFavoriteUnauthorized() throws Exception {
        mockMvc.perform(delete("/api/browse-projects/student/favorites/" + project.getProjectCode()))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("DELETE /api/browse-projects/student/favorites/{projectCode} 删除不存在也应成功")
    void shouldHandleRemoveNonexistentFavorite() throws Exception {
        mockMvc.perform(delete("/api/browse-projects/student/favorites/NONEXISTENT")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }
}
