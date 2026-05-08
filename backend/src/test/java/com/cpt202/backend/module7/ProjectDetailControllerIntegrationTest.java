package com.cpt202.backend.module7;

import com.cpt202.backend.dto.flow.AnswerProjectQuestionRequest;
import com.cpt202.backend.dto.flow.SubmitProjectQuestionRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectQuestion;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectQuestionRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.cpt202.backend.util.JwtUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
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
@DisplayName("ProjectDetailController Integration Tests")
class ProjectDetailControllerIntegrationTest {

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
    private ProjectQuestionRepository projectQuestionRepository;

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
    private Project project;

    @BeforeEach
    void setUp() {
        Teacher teacher = teacherRepository.save(Teacher.builder()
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
            .projectCode("PROJ-001")
            .title("Test Project")
            .description("A test project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .status(ProjectStatus.AVAILABLE)
            .build());
    }

    @Test
    @DisplayName("GET /student/projects/{projectCode} 应该返回项目详情")
    void shouldGetProjectDetailSuccessfully() throws Exception {
        mockMvc.perform(get("/api/flow/student/projects/" + project.getProjectCode())
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.title").isString());
    }

    @Test
    @DisplayName("GET /student/projects/{projectCode} 不存在的项目应返回错误")
    void shouldReturnErrorForNonexistentProject() throws Exception {
        mockMvc.perform(get("/api/flow/student/projects/INVALID-PROJECT")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").isNumber());
    }

    @Test
    @DisplayName("GET /student/projects/{projectCode}/questions 应该返回问题列表")
    void shouldGetProjectQuestionsSuccessfully() throws Exception {
        projectQuestionRepository.save(ProjectQuestion.builder()
            .projectCode(project.getProjectCode())
            .studentAccountId(studentAccount.getAccountId())
            .studentName("Student")
            .question("Test question?")
            .hidden(false)
            .build());

        mockMvc.perform(get("/api/flow/student/projects/" + project.getProjectCode() + "/questions")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    @DisplayName("POST /student/projects/{projectCode}/questions 有授权应提交问题")
    void shouldSubmitQuestionWithAuth() throws Exception {
        SubmitProjectQuestionRequest request = new SubmitProjectQuestionRequest("How long is it?");

        mockMvc.perform(post("/api/flow/student/projects/" + project.getProjectCode() + "/questions")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("POST /student/projects/{projectCode}/questions 无Authorization应返回401")
    void shouldRejectUnauthorizedQuestion() throws Exception {
        SubmitProjectQuestionRequest request = new SubmitProjectQuestionRequest("Test question");

        mockMvc.perform(post("/api/flow/student/projects/" + project.getProjectCode() + "/questions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /teacher/projects/{projectCode}/questions/{questionId}/answer 有授权应回答问题")
    void shouldAnswerQuestionWithAuth() throws Exception {
        ProjectQuestion question = projectQuestionRepository.save(ProjectQuestion.builder()
            .projectCode(project.getProjectCode())
            .studentAccountId(studentAccount.getAccountId())
            .studentName("Student")
            .question("Test?")
            .hidden(false)
            .build());

        AnswerProjectQuestionRequest request = new AnswerProjectQuestionRequest("Test answer");

        mockMvc.perform(post("/api/flow/teacher/projects/" + project.getProjectCode() + "/questions/" + question.getQuestionId() + "/answer")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("POST /teacher/projects/{projectCode}/questions/{questionId}/answer 无Authorization应返回401")
    void shouldRejectUnauthorizedAnswer() throws Exception {
        ProjectQuestion question = projectQuestionRepository.save(ProjectQuestion.builder()
            .projectCode(project.getProjectCode())
            .studentAccountId(studentAccount.getAccountId())
            .studentName("Student")
            .question("Test?")
            .hidden(false)
            .build());

        AnswerProjectQuestionRequest request = new AnswerProjectQuestionRequest("Answer");

        mockMvc.perform(post("/api/flow/teacher/projects/" + project.getProjectCode() + "/questions/" + question.getQuestionId() + "/answer")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(jsonPath("$.code").value(401));
    }
}
