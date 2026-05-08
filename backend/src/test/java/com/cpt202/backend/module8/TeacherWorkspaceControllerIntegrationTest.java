package com.cpt202.backend.module8;

import com.cpt202.backend.dto.flow.PosterPublicationRequest;
import com.cpt202.backend.dto.flow.TeacherProjectEvaluationRequest;
import com.cpt202.backend.dto.flow.TerminationDecisionRequest;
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
@DisplayName("TeacherWorkspaceController Integration Tests")
class TeacherWorkspaceControllerIntegrationTest {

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

    private Account teacherAccount;
    private String teacherToken;
    private Project project;
    private ProjectMember projectMember;
    private Student student;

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

        student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("CS")
            .resumeMetadata(List.of(Map.of("url", "https://example.com/resume.pdf")))
            .build());

        project = projectRepository.save(Project.builder()
            .projectCode("PROJ-001")
            .title("Teacher Workspace Project")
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
    @DisplayName("GET /teacher/workspace 有授权应返回工作区")
    void shouldGetTeacherWorkspaceWithAuth() throws Exception {
        mockMvc.perform(get("/api/flow/teacher/workspace")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.summary").isMap());
    }

    @Test
    @DisplayName("GET /teacher/workspace 无Authorization应返回401")
    void shouldRejectUnauthorizedWorkspaceAccess() throws Exception {
        mockMvc.perform(get("/api/flow/teacher/workspace"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("GET /teacher/workspace 应返回项目列表")
    void shouldReturnProjectsList() throws Exception {
        mockMvc.perform(get("/api/flow/teacher/workspace")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.projects").isArray());
    }

    @Test
    @DisplayName("GET /teacher/workspace 应包含策略信息")
    void shouldIncludePolicyInformation() throws Exception {
        mockMvc.perform(get("/api/flow/teacher/workspace")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.policy").isMap());
    }

    @Test
    @DisplayName("GET /teacher/workspace/projects/{projectCode} 有授权应返回项目详情")
    void shouldGetTeacherProjectDetailWithAuth() throws Exception {
        mockMvc.perform(get("/api/flow/teacher/workspace/projects/" + project.getProjectCode())
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("GET /teacher/workspace/projects/{projectCode} 无Authorization应返回401")
    void shouldRejectUnauthorizedProjectDetail() throws Exception {
        mockMvc.perform(get("/api/flow/teacher/workspace/projects/" + project.getProjectCode()))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("PUT /teacher/workspace/projects/{projectCode}/summary 有授权应保存项目总结")
    void shouldSaveProjectSummaryWithAuth() throws Exception {
        mockMvc.perform(put("/api/flow/teacher/workspace/projects/" + project.getProjectCode() + "/summary")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("PUT /teacher/workspace/projects/{projectCode}/summary 无Authorization应返回401")
    void shouldRejectUnauthorizedSummaryUpdate() throws Exception {
        mockMvc.perform(put("/api/flow/teacher/workspace/projects/" + project.getProjectCode() + "/summary")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /teacher/workspace/projects/{projectCode}/poster-publication 有授权应决定海报发布")
    void shouldDecidePosterPublicationWithAuth() throws Exception {
        PosterPublicationRequest request = new PosterPublicationRequest(true);

        mockMvc.perform(post("/api/flow/teacher/workspace/projects/" + project.getProjectCode() + "/poster-publication")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /teacher/workspace/projects/{projectCode}/poster-publication 无Authorization应返回401")
    void shouldRejectUnauthorizedPosterPublication() throws Exception {
        PosterPublicationRequest request = new PosterPublicationRequest(true);

        mockMvc.perform(post("/api/flow/teacher/workspace/projects/" + project.getProjectCode() + "/poster-publication")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /teacher/workspace/projects/{projectCode}/members/{memberId}/evaluation 有授权应提交学生评价")
    void shouldSubmitStudentEvaluationWithAuth() throws Exception {
        TeacherProjectEvaluationRequest request = new TeacherProjectEvaluationRequest("Excellent performance", Map.of());

        mockMvc.perform(post("/api/flow/teacher/workspace/projects/" + project.getProjectCode() + "/members/" + projectMember.getMemberId() + "/evaluation")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /teacher/workspace/projects/{projectCode}/members/{memberId}/evaluation 无Authorization应返回401")
    void shouldRejectUnauthorizedStudentEvaluation() throws Exception {
        TeacherProjectEvaluationRequest request = new TeacherProjectEvaluationRequest("Good work", Map.of());

        mockMvc.perform(post("/api/flow/teacher/workspace/projects/" + project.getProjectCode() + "/members/" + projectMember.getMemberId() + "/evaluation")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /teacher/members/{memberId}/termination-decision 有授权应处理退出申请")
    void shouldDecideTerminationWithAuth() throws Exception {
        projectMember.setStatus(ProjectMemberStatus.PENDING_TERMINATION);
        projectMemberRepository.save(projectMember);

        TerminationDecisionRequest request = new TerminationDecisionRequest();
        request.setApproved(true);

        mockMvc.perform(post("/api/flow/teacher/members/" + projectMember.getMemberId() + "/termination-decision")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /teacher/members/{memberId}/termination-decision 无Authorization应返回401")
    void shouldRejectUnauthorizedTerminationDecision() throws Exception {
        TerminationDecisionRequest request = new TerminationDecisionRequest();
        request.setApproved(true);

        mockMvc.perform(post("/api/flow/teacher/members/" + projectMember.getMemberId() + "/termination-decision")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(jsonPath("$.code").value(401));
    }
}
