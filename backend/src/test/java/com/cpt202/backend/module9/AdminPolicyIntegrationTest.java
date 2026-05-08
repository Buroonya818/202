package com.cpt202.backend.module9;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationSubmission;
import com.cpt202.backend.entity.ApplicationWithdrawal;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ApplicationWithdrawalReason;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ApplicationSubmissionRepository;
import com.cpt202.backend.repository.ApplicationWithdrawalRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminPolicyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApplicationSubmissionRepository applicationSubmissionRepository;

    @Autowired
    private ApplicationWithdrawalRepository applicationWithdrawalRepository;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("管理员删除学生账号时应完成级联清理而不是返回 Invalid request")
    void shouldDeleteStudentAccountWithCascadeCleanup() throws Exception {
        Account studentAccount = accountRepository.findByUsernameIgnoreCase("kanon.zhang24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        Project project = projectRepository.findByStatus(com.cpt202.backend.enums.ProjectStatus.AVAILABLE).stream()
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Available project not found"));
        List<Map<String, Object>> resumeMetadata = studentAccount.getStudent().getResumeMetadata();
        assertThat(resumeMetadata).as("seeded student resume metadata").isNotEmpty();
        Object resumeUrl = resumeMetadata.getFirst().get("url");
        assertThat(resumeUrl).isInstanceOf(String.class);

        Application application = applicationRepository.save(Application.builder()
            .student(studentAccount.getStudent())
            .teacher(project.getTeacher())
            .project(project)
            .status(ApplicationStatus.PENDING)
            .applyTime(LocalDateTime.now())
            .build());
        applicationSubmissionRepository.save(ApplicationSubmission.builder()
            .application(application)
            .selectedResumeUrl((String) resumeUrl)
            .coverLetter("Delete cascade test")
            .groupLeaderRequest(false)
            .requestedRole(ProjectMemberRole.MEMBER)
            .build());

        project.setCurrentMembers(1);
        projectRepository.save(project);
        projectMemberRepository.save(ProjectMember.builder()
            .student(studentAccount.getStudent())
            .project(project)
            .build());

        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        mockMvc.perform(delete("/api/admin/accounts/{accountId}", studentAccount.getAccountId())
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.message").value("Account deleted with cascading cleanup"));

        entityManager.flush();
        entityManager.clear();

        Account deletedAccount = accountRepository.findById(studentAccount.getAccountId())
            .orElseThrow(() -> new IllegalStateException("Deleted account record missing"));
        Application deletedApplication = applicationRepository.findById(application.getApplicationId())
            .orElseThrow(() -> new IllegalStateException("Application record missing"));
        Project updatedProject = projectRepository.findById(project.getProjectCode())
            .orElseThrow(() -> new IllegalStateException("Project record missing"));

        assertThat(deletedAccount.getIsActive()).isFalse();
        assertThat(deletedAccount.getUsername()).isEqualTo("deleted_u_" + studentAccount.getAccountId());
        assertThat(deletedAccount.getEmail()).isEqualTo("deleted." + studentAccount.getAccountId() + "@invalid.local");
        assertThat(deletedAccount.getPhone()).isNull();
        assertThat(deletedApplication.getStatus()).isEqualTo(ApplicationStatus.WITHDRAWN);
        // Regression coverage for the major Application database redesign.
        ApplicationWithdrawal withdrawal = applicationWithdrawalRepository.findById(application.getApplicationId())
            .orElseThrow(() -> new IllegalStateException("Withdrawal row missing"));
        assertThat(withdrawal.getWithdrawnAt()).isNotNull();
        assertThat(withdrawal.getWithdrawnReason()).isEqualTo(ApplicationWithdrawalReason.STUDENT_WITHDRAWN);
        assertThat(projectMemberRepository.findByStudentStudentId(studentAccount.getStudent().getStudentId())).isEmpty();
        assertThat(updatedProject.getCurrentMembers()).isZero();
    }

    @Test
    @DisplayName("管理员删除长用户名账号时不应触发长度校验错误")
    void shouldDeleteAccountWithMaxLengthUsername() throws Exception {
        Account studentAccount = accountRepository.findByUsernameIgnoreCase("li.hua24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        studentAccount.setUsername("u".repeat(50));
        studentAccount.setEmail("max.username.student@xjtlu.edu.cn");
        studentAccount.setPhone("+86 13910000999");
        accountRepository.saveAndFlush(studentAccount);
        entityManager.clear();

        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        mockMvc.perform(delete("/api/admin/accounts/{accountId}", studentAccount.getAccountId())
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.message").value("Account deleted with cascading cleanup"));

        entityManager.flush();
        entityManager.clear();

        Account deletedAccount = accountRepository.findById(studentAccount.getAccountId())
            .orElseThrow(() -> new IllegalStateException("Deleted account record missing"));
        assertThat(deletedAccount.getIsActive()).isFalse();
        assertThat(deletedAccount.getUsername()).isEqualTo("deleted_u_" + studentAccount.getAccountId());
        assertThat(deletedAccount.getEmail()).isEqualTo("deleted." + studentAccount.getAccountId() + "@invalid.local");
        assertThat(deletedAccount.getPhone()).isNull();
    }

    @Test
    @DisplayName("管理员删除教师账号时应归档其名下项目")
    void shouldArchiveTeacherProjectsWhenDeletingTeacherAccount() throws Exception {
        Account teacherAccount = accountRepository.findByUsernameIgnoreCase("prof.sun")
            .orElseThrow(() -> new IllegalStateException("Teacher account not found"));
        List<Project> teacherProjects = projectRepository.findByTeacherTeacherId(teacherAccount.getTeacher().getTeacherId());
        assertThat(teacherProjects).isNotEmpty();

        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        mockMvc.perform(delete("/api/admin/accounts/{accountId}", teacherAccount.getAccountId())
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        entityManager.flush();
        entityManager.clear();

        Account deletedTeacher = accountRepository.findById(teacherAccount.getAccountId())
            .orElseThrow(() -> new IllegalStateException("Teacher account missing"));
        List<Project> archivedProjects = projectRepository.findByTeacherTeacherId(teacherAccount.getTeacher().getTeacherId());

        assertThat(deletedTeacher.getIsActive()).isFalse();
        assertThat(archivedProjects)
            .extracting(Project::getStatus)
            .containsOnly(com.cpt202.backend.enums.ProjectStatus.ARCHIVED);
    }

    @Test
    @DisplayName("管理员账号不可删除并应返回明确业务错误")
    void shouldRejectDeletingAdminAccount() throws Exception {
        Account adminAccount = accountRepository.findByUsernameIgnoreCase("ADMIN")
            .orElseThrow(() -> new IllegalStateException("Admin account not found"));
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        mockMvc.perform(delete("/api/admin/accounts/{accountId}", adminAccount.getAccountId())
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(400))
            .andExpect(jsonPath("$.message").value("Admin accounts cannot be deleted"));
    }

    @Test
    @DisplayName("管理员公告应进入学生和教师通知历史，且确认最新公告后更早公告视为已读")
    void shouldExposeRecentEmergencyNoticesToStudentAndTeacher() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");
        String studentToken = loginAndGetToken("mia.wang24", "Password123!");
        String teacherToken = loginAndGetToken("prof.sun", "Password123!");

        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"First notice","content":"First content","severity":"WARNING"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Latest notice","content":"Latest content","severity":"CRITICAL"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        JsonNode studentRecentNotices = fetchRecentNotices(studentToken);
        assertThat(studentRecentNotices.size()).isGreaterThanOrEqualTo(2);
        assertThat(studentRecentNotices.get(0).get("title").asText()).isEqualTo("Latest notice");
        assertThat(studentRecentNotices.get(0).get("active").asBoolean()).isTrue();
        assertThat(studentRecentNotices.get(0).get("acknowledged").asBoolean()).isFalse();
        assertThat(studentRecentNotices.get(1).get("title").asText()).isEqualTo("First notice");
        assertThat(studentRecentNotices.get(1).get("active").asBoolean()).isFalse();

        JsonNode teacherRecentNotices = fetchRecentNotices(teacherToken);
        assertThat(teacherRecentNotices.get(0).get("title").asText()).isEqualTo("Latest notice");
        assertThat(teacherRecentNotices.get(1).get("title").asText()).isEqualTo("First notice");

        Long latestNoticeId = studentRecentNotices.get(0).get("noticeId").asLong();
        mockMvc.perform(post("/api/notices/acknowledge")
                .header(HttpHeaders.AUTHORIZATION, bearer(studentToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"noticeId":%d}
                    """.formatted(latestNoticeId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        JsonNode acknowledgedRecentNotices = fetchRecentNotices(studentToken);
        assertThat(acknowledgedRecentNotices.get(0).get("acknowledged").asBoolean()).isTrue();
        assertThat(acknowledgedRecentNotices.get(1).get("acknowledged").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("推荐策略应真实影响学生端项目排序")
    void shouldApplyRecommendationPolicyToStudentProjectOrdering() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");
        String studentToken = loginAndGetToken("mia.wang24", "Password123!");
        Account studentAccount = accountRepository.findByUsernameIgnoreCase("mia.wang24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));

        mockMvc.perform(post("/api/admin/recommendation-policy")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"policy":"INTERDISCIPLINARY_HORIZON_BROADENING"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        JsonNode vacancySortedProjects = fetchStudentProjects(studentToken);
        Project expectedVacancyProject = expectedTopProject(studentAccount, RecommendationPolicy.INTERDISCIPLINARY_HORIZON_BROADENING);
        assertThat(vacancySortedProjects.get(0).get("projectCode").asText()).isEqualTo(expectedVacancyProject.getProjectCode());
        assertThat(vacancySortedProjects.get(0).get("title").asText()).isEqualTo(expectedVacancyProject.getTitle());
        String studentDept = studentAccount.getStudent().getDepartment() == null
            ? "" : studentAccount.getStudent().getDepartment();
        String topTeacherDept = expectedVacancyProject.getTeacher() == null
            || expectedVacancyProject.getTeacher().getDepartment() == null
            ? "" : expectedVacancyProject.getTeacher().getDepartment();
        assertThat(topTeacherDept).isNotEqualToIgnoringCase(studentDept);
        assertThat(fetchRecommendationPolicy(studentToken)).isEqualTo("INTERDISCIPLINARY_HORIZON_BROADENING");

        mockMvc.perform(post("/api/admin/recommendation-policy")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"policy":"TECHNICAL_DEEP_DIVE"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        JsonNode skillSortedProjects = fetchStudentProjects(studentToken);
        Project expectedSkillProject = expectedTopProject(studentAccount, RecommendationPolicy.TECHNICAL_DEEP_DIVE);
        assertThat(skillSortedProjects.get(0).get("projectCode").asText()).isEqualTo(expectedSkillProject.getProjectCode());
        assertThat(skillSortedProjects.get(0).get("title").asText()).isEqualTo(expectedSkillProject.getTitle());
        assertThat(fetchRecommendationPolicy(studentToken)).isEqualTo("TECHNICAL_DEEP_DIVE");
        assertThat(overlappingSkillCount(studentAccount, expectedSkillProject))
            .isGreaterThanOrEqualTo(overlappingSkillCount(studentAccount, expectedVacancyProject));
    }

    private JsonNode fetchStudentProjects(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/flow/student/projects")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("projects");
    }

    private JsonNode fetchRecentNotices(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/notices/recent")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data");
    }

    private String fetchRecommendationPolicy(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/flow/student/projects")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("policy").path("recommendationPolicy").asText();
    }

    private Project expectedTopProject(Account studentAccount, RecommendationPolicy policy) {
        return projectRepository.findAll().stream()
            .filter(project -> project.getStatus() == ProjectStatus.AVAILABLE)
            .sorted(projectComparator(studentAccount, policy))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No available project found"));
    }

    private Comparator<Project> projectComparator(Account studentAccount, RecommendationPolicy policy) {
        Comparator<Project> defaultComparator = Comparator
            .comparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Project::getProjectCode, Comparator.nullsLast(String::compareTo));
        if (policy == RecommendationPolicy.INTERDISCIPLINARY_HORIZON_BROADENING) {
            String studentDept = (studentAccount.getStudent() == null || studentAccount.getStudent().getDepartment() == null)
                ? "" : studentAccount.getStudent().getDepartment();
            return Comparator
                .comparingInt((Project p) -> {
                    String td = (p.getTeacher() == null || p.getTeacher().getDepartment() == null)
                        ? "" : p.getTeacher().getDepartment();
                    return studentDept.equalsIgnoreCase(td) ? 1 : 0;
                })
                .thenComparing(defaultComparator);
        }
        if (policy == RecommendationPolicy.TECHNICAL_DEEP_DIVE) {
            return Comparator
                .comparingInt((Project project) -> overlappingSkillCount(studentAccount, project))
                .reversed()
                .thenComparing(Comparator.comparingInt(this::vacancyCount).reversed())
                .thenComparing(defaultComparator);
        }
        return defaultComparator;
    }

    private int vacancyCount(Project project) {
        return Math.max(0, (project.getCapacity() == null ? 0 : project.getCapacity()) - (project.getCurrentMembers() == null ? 0 : project.getCurrentMembers()));
    }

    private int overlappingSkillCount(Account studentAccount, Project project) {
        Set<String> studentSkills = (studentAccount.getStudent() == null || studentAccount.getStudent().getSkills() == null)
            ? Set.of()
            : studentAccount.getStudent().getSkills().stream()
                .map(value -> value.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        return (int) (project.getRequiredSkills() == null ? List.<String>of() : project.getRequiredSkills()).stream()
            .map(value -> value.toLowerCase(Locale.ROOT))
            .filter(studentSkills::contains)
            .distinct()
            .count();
    }

    private String loginAndGetToken(String loginId, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"loginId":"%s","password":"%s"}
                    """.formatted(loginId, password)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = root.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
