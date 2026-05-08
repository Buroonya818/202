package com.cpt202.backend.module7;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.ShowcaseDashboardResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectShowcaseProfile;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.module7.service.ShowcaseService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectLikeRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.ProjectShowcaseProfileRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
@DisplayName("ShowcaseService Integration Tests")
class ShowcaseServiceIntegrationTest {

    @Autowired
    private ShowcaseService showcaseService;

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

    private Account studentAccount;
    private Account teacherAccount;
    private Teacher teacher;
    private Project project;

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

        project = projectRepository.save(Project.builder()
            .projectCode("PROJ-001")
            .title("Showcase Project")
            .description("A project for showcase")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .status(ProjectStatus.COMPLETED)
            .requiredSkills(List.of("Java"))
            .tags(List.of("Backend"))
            .build());
    }

    @Test
    @DisplayName("应该获取展示柜仪表板")
    void shouldGetShowcaseDashboardSuccessfully() {
        projectShowcaseProfileRepository.save(ProjectShowcaseProfile.builder()
            .project(project)
            .posterUrl("https://example.com/poster.jpg")
            .academicYear(2025)
            .build());

        Result<ShowcaseDashboardResponse> result = showcaseService.getShowcaseDashboard(
            studentAccount.getAccountId(), null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
        assertThat(result.getData().getProjects()).isNotEmpty();
    }

    @Test
    @DisplayName("应该拒绝非学生/教师账户访问展示柜")
    void shouldRejectNonStudentTeacherAccess() {
        Account adminAccount = accountRepository.save(Account.builder()
            .username("admin1")
            .password(passwordEncoder.encode("Password123"))
            .email("admin@example.com")
            .identity(AccountIdentity.ADMIN)
            .isActive(true)
            .build());

        Result<ShowcaseDashboardResponse> result = showcaseService.getShowcaseDashboard(
            adminAccount.getAccountId(), null, null);

        assertThat(result.getCode()).isNotEqualTo(200);
    }

    @Test
    @DisplayName("应该根据关键字过滤项目")
    void shouldFilterProjectsByKeyword() {
        projectShowcaseProfileRepository.save(ProjectShowcaseProfile.builder()
            .project(project)
            .posterUrl("https://example.com/poster.jpg")
            .academicYear(2025)
            .build());

        Result<ShowcaseDashboardResponse> result = showcaseService.getShowcaseDashboard(
            studentAccount.getAccountId(), "Showcase", null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData().getProjects()).isNotEmpty();
    }

    @Test
    @DisplayName("应该根据学年过滤项目")
    void shouldFilterProjectsByYear() {
        projectShowcaseProfileRepository.save(ProjectShowcaseProfile.builder()
            .project(project)
            .posterUrl("https://example.com/poster.jpg")
            .academicYear(2025)
            .build());

        Result<ShowcaseDashboardResponse> result = showcaseService.getShowcaseDashboard(
            studentAccount.getAccountId(), null, 2025);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData().getProjects()).isNotEmpty();
    }

    @Test
    @DisplayName("应该成功点赞项目")
    void shouldLikeProjectSuccessfully() {
        projectShowcaseProfileRepository.save(ProjectShowcaseProfile.builder()
            .project(project)
            .posterUrl("https://example.com/poster.jpg")
            .academicYear(2025)
            .build());

        Result<Void> result = showcaseService.likeShowcaseProject(
            studentAccount.getAccountId(), project.getProjectCode());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(projectLikeRepository.existsByAccountAccountIdAndProjectProjectCode(
            studentAccount.getAccountId(), project.getProjectCode())).isTrue();
    }

    @Test
    @DisplayName("应该成功取消点赞项目")
    void shouldUnlikeProjectSuccessfully() {
        ProjectShowcaseProfile profile = projectShowcaseProfileRepository.save(ProjectShowcaseProfile.builder()
            .project(project)
            .posterUrl("https://example.com/poster.jpg")
            .academicYear(2025)
            .build());

        showcaseService.likeShowcaseProject(studentAccount.getAccountId(), project.getProjectCode());

        Result<Void> result = showcaseService.unlikeShowcaseProject(
            studentAccount.getAccountId(), project.getProjectCode());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(projectLikeRepository.existsByAccountAccountIdAndProjectProjectCode(
            studentAccount.getAccountId(), project.getProjectCode())).isFalse();
    }

    @Test
    @DisplayName("应该更新点赞计数")
    void shouldUpdateLikesCount() {
        ProjectShowcaseProfile profile = projectShowcaseProfileRepository.save(ProjectShowcaseProfile.builder()
            .project(project)
            .posterUrl("https://example.com/poster.jpg")
            .academicYear(2025)
            .likesCount(0)
            .build());

        showcaseService.likeShowcaseProject(studentAccount.getAccountId(), project.getProjectCode());

        ProjectShowcaseProfile updated = projectShowcaseProfileRepository.findById(project.getProjectCode()).orElse(null);
        assertThat(updated).isNotNull();
        assertThat(updated.getLikesCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("应该拒绝非学生/教师点赞项目")
    void shouldRejectNonStudentTeacherLike() {
        projectShowcaseProfileRepository.save(ProjectShowcaseProfile.builder()
            .project(project)
            .posterUrl("https://example.com/poster.jpg")
            .academicYear(2025)
            .build());

        Account adminAccount = accountRepository.save(Account.builder()
            .username("admin1")
            .password(passwordEncoder.encode("Password123"))
            .email("admin@example.com")
            .identity(AccountIdentity.ADMIN)
            .isActive(true)
            .build());

        assertThrows(IllegalArgumentException.class, () ->
            showcaseService.likeShowcaseProject(adminAccount.getAccountId(), project.getProjectCode())
        );
    }

    @Test
    @DisplayName("应该返回可用的学年列表")
    void shouldReturnAvailableYears() {
        projectShowcaseProfileRepository.save(ProjectShowcaseProfile.builder()
            .project(project)
            .posterUrl("https://example.com/poster.jpg")
            .academicYear(2025)
            .build());

        Result<ShowcaseDashboardResponse> result = showcaseService.getShowcaseDashboard(
            studentAccount.getAccountId(), null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData().getAvailableYears()).contains(2025);
    }
}
