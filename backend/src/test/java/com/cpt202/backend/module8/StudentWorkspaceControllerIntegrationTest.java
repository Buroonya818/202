package com.cpt202.backend.module8;

import com.cpt202.backend.dto.flow.StudentProjectEvaluationRequest;
import com.cpt202.backend.dto.flow.TerminationRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("StudentWorkspaceController Integration Tests")
class StudentWorkspaceControllerIntegrationTest {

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
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private ObjectMapper objectMapper;

    private Account studentAccount;
    private String studentToken;
    private Project project;
    private ProjectMember projectMember;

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
            .title("Student Workspace Project")
            .description("A test project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(1)
            .status(ProjectStatus.AVAILABLE)
            .build());

        projectMember = projectMemberRepository.save(ProjectMember.builder()
            .project(project)
            .student(student)
            .status(ProjectMemberStatus.ACTIVE)
            .joinTime(LocalDateTime.now())
            .build());
    }

    @Test
    @DisplayName("GET /student/workspace 有授权应返回工作区")
    void shouldGetStudentWorkspaceWithAuth() throws Exception {
        mockMvc.perform(get("/api/flow/student/workspace")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.summary").isMap());
    }

    @Test
    @DisplayName("GET /student/workspace 无Authorization应返回401")
    void shouldRejectUnauthorizedWorkspaceAccess() throws Exception {
        mockMvc.perform(get("/api/flow/student/workspace"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("GET /student/workspace 应返回项目列表")
    void shouldReturnProjectsList() throws Exception {
        mockMvc.perform(get("/api/flow/student/workspace")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.activeProjects").isArray());
    }

    @Test
    @DisplayName("GET /student/workspace 应包含策略信息")
    void shouldIncludePolicyInformation() throws Exception {
        mockMvc.perform(get("/api/flow/student/workspace")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.policy").isMap());
    }

    @Test
    @DisplayName("POST /student/workspace/projects/{projectCode}/evaluation 有授权应提交评价")
    void shouldSubmitProjectEvaluationWithAuth() throws Exception {
        Project project2 = projectRepository.save(Project.builder()
            .projectCode("PROJ-002")
            .title("Another Project")
            .description("Another test project")
            .teacher(projectRepository.findById(project.getProjectCode()).get().getTeacher())
            .capacity(5)
            .currentMembers(0)
            .status(ProjectStatus.AVAILABLE)
            .build());

        StudentProjectEvaluationRequest request = new StudentProjectEvaluationRequest(5, "Great project experience", Map.of());

        mockMvc.perform(post("/api/flow/student/workspace/projects/" + project2.getProjectCode() + "/evaluation")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /student/workspace/projects/{projectCode}/evaluation 无Authorization应返回401")
    void shouldRejectUnauthorizedEvaluation() throws Exception {
        StudentProjectEvaluationRequest request = new StudentProjectEvaluationRequest(5, "Good", Map.of());

        mockMvc.perform(post("/api/flow/student/workspace/projects/" + project.getProjectCode() + "/evaluation")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("PUT /student/workspace/projects/{projectCode}/summary 有授权应保存项目总结")
    void shouldSaveProjectSummaryWithAuth() throws Exception {
        mockMvc.perform(put("/api/flow/student/workspace/projects/" + project.getProjectCode() + "/summary")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("PUT /student/workspace/projects/{projectCode}/summary 无Authorization应返回401")
    void shouldRejectUnauthorizedSummaryUpdate() throws Exception {
        mockMvc.perform(put("/api/flow/student/workspace/projects/" + project.getProjectCode() + "/summary")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /student/members/{memberId}/termination-request 有授权应申请退出")
    void shouldRequestTerminationWithAuth() throws Exception {
        TerminationRequest request = new TerminationRequest();
        request.setReason("Personal reasons");

        mockMvc.perform(post("/api/flow/student/members/" + projectMember.getMemberId() + "/termination-request")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /student/members/{memberId}/termination-request 无Authorization应返回401")
    void shouldRejectUnauthorizedTermination() throws Exception {
        TerminationRequest request = new TerminationRequest();
        request.setReason("Personal reasons");

        mockMvc.perform(post("/api/flow/student/members/" + projectMember.getMemberId() + "/termination-request")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(jsonPath("$.code").value(401));
    }
}
