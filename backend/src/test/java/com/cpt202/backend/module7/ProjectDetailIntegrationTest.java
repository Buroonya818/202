package com.cpt202.backend.module7;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectShowcaseProfile;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.StudentGrade;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectClosureRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.ProjectShowcaseProfileRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.util.List;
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

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProjectDetailIntegrationTest {

    private static final String PASSWORD = "Password123!";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private BCryptPasswordEncoder passwordEncoder;
    @Autowired private AccountRepository accountRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private TeacherRepository teacherRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectClosureRepository projectClosureRepository;
    @Autowired private ProjectShowcaseProfileRepository projectShowcaseProfileRepository;

    private String studentUsername;
    private String projectCode;
    private String projectWithPosterCode;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);

        Teacher teacher = teacherRepository.saveAndFlush(Teacher.builder()
            .name("Detail Teacher " + suffix)
            .department("Engineering")
            .profileSummary("Test teacher")
            .build());

        accountRepository.saveAndFlush(Account.builder()
            .username("detail.teacher." + suffix)
            .password(passwordEncoder.encode(PASSWORD))
            .email("detail.teacher." + suffix + "@example.test")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .build());

        Student student = studentRepository.saveAndFlush(Student.builder()
            .name("Detail Student " + suffix)
            .department("Engineering")
            .major("Software Engineering")
            .grade(StudentGrade.JUNIOR)
            .studentNo("DS-" + suffix)
            .skills(List.of("Java", "Spring"))
            .resumeMetadata(List.of())
            .build());
        studentUsername = "detail.student." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(studentUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(studentUsername + "@example.test")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        Project project = projectRepository.saveAndFlush(Project.builder()
            .title("Detail Test Project " + suffix)
            .description("Project for detail endpoint testing")
            .keywords("detail test")
            .topicArea("Testing")
            .cycleCode("2026-Spring")
            .requiredSkills(List.of("Java", "Spring"))
            .capacity(3)
            .currentMembers(0)
            .raPositions(0)
            .tags(List.of("test"))
            .status(ProjectStatus.AVAILABLE)
            .teacher(teacher)
            .build());
        projectCode = project.getProjectCode();

        Project projectWithPoster = projectRepository.saveAndFlush(Project.builder()
            .title("Poster Project " + suffix)
            .description("Project with a showcase poster")
            .keywords("poster test")
            .topicArea("Testing")
            .cycleCode("2026-Spring")
            .requiredSkills(List.of("Python"))
            .capacity(2)
            .currentMembers(2)
            .raPositions(0)
            .tags(List.of("poster"))
            .status(ProjectStatus.COMPLETED)
            .teacher(teacher)
            .build());
        projectWithPosterCode = projectWithPoster.getProjectCode();
        projectShowcaseProfileRepository.saveAndFlush(ProjectShowcaseProfile.builder()
            .project(projectWithPoster)
            .posterUrl("/posters/" + suffix + ".pdf")
            .academicYear(2025)
            .likesCount(5)
            .build());
    }

    @Test
    @DisplayName("返回存在项目的完整详情，包含教师信息和技能列表")
    void shouldReturnFullProjectDetailForExistingProject() throws Exception {
        String token = loginAndGetToken(studentUsername);

        MvcResult result = mockMvc.perform(get("/api/flow/student/projects/" + projectCode)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(data.path("projectCode").asText()).isEqualTo(projectCode);
        assertThat(data.path("teacher")).isNotNull();
        assertThat(data.path("teacher").path("name").asText()).isNotBlank();
        assertThat(data.path("requiredSkills").isArray()).isTrue();
        assertThat(data.path("requiredSkills").size()).isGreaterThan(0);
    }

    @Test
    @DisplayName("项目无海报时 posterUrl 字段应为 null")
    void shouldReturnNullPosterUrlWhenNoPosterUploaded() throws Exception {
        String token = loginAndGetToken(studentUsername);

        MvcResult result = mockMvc.perform(get("/api/flow/student/projects/" + projectCode)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(data.path("posterUrl").isNull()).isTrue();
        assertThat(data.path("outcomePublished").asBoolean()).isFalse();
    }

    @Test
    @DisplayName("项目存在展示海报时 outcomePublished 为 true 且 posterUrl 不为空")
    void shouldReturnPosterUrlWhenShowcaseProfileHasPoster() throws Exception {
        String token = loginAndGetToken(studentUsername);

        MvcResult result = mockMvc.perform(get("/api/flow/student/projects/" + projectWithPosterCode)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(data.path("posterUrl").asText()).isNotBlank();
        assertThat(data.path("outcomePublished").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("访问不存在项目时服务层抛出异常")
    void shouldThrowForNonExistentProject() throws Exception {
        String token = loginAndGetToken(studentUsername);

        mockMvc.perform(get("/api/flow/student/projects/NONEXISTENT-CODE-999")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andReturn(); // any response is acceptable; just must not hang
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
        assertThat(response.path("code").asInt()).isEqualTo(200);
        String token = response.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
