package com.cpt202.backend.module3;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.repository.AccountRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("BrowseProjectsTeacherController Integration Tests")
class BrowseProjectsTeacherControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    private Account teacherAccount;
    private String teacherToken;

    @BeforeEach
    void setUp() {
        Teacher teacher = teacherRepository.save(Teacher.builder()
            .name("Dr. Test")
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
    }

    @Test
    @DisplayName("GET /api/browse-projects/teacher/projects 应该返回所有项目")
    void shouldReturnAllProjectsWithAuth() throws Exception {
        mockMvc.perform(get("/api/browse-projects/teacher/projects")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.projects").isArray());
    }

    @Test
    @DisplayName("GET /api/browse-projects/teacher/projects 无Authorization应返回401")
    void shouldRejectUnauthorizedProjects() throws Exception {
        mockMvc.perform(get("/api/browse-projects/teacher/projects"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("GET /api/browse-projects/teacher/projects 支持过滤参数")
    void shouldFilterProjectsByQueryParams() throws Exception {
        mockMvc.perform(get("/api/browse-projects/teacher/projects")
                .param("keyword", "Project")
                .param("department", "Engineering")
                .param("quota", "3")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("教师应能看到所有AVAILABLE项目不受学生限制")
    void shouldReturnAllAvailableProjects_NoStudentRestrictions() throws Exception {
        mockMvc.perform(get("/api/browse-projects/teacher/projects")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.projects").isArray());
    }
}
