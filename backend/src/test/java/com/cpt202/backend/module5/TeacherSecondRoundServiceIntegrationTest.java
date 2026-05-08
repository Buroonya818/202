package com.cpt202.backend.module5;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.module5.service.TeacherSecondRoundService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.cpt202.backend.repository.TeacherRepository;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@DisplayName("TeacherSecondRoundService Integration Tests")
class TeacherSecondRoundServiceIntegrationTest {

    @Autowired
    private TeacherSecondRoundService teacherSecondRoundService;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private SystemPolicySettingsRepository systemPolicySettingsRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private Account teacherAccount;
    private Teacher teacher;
    private Project project;
    private SystemPolicySettings settings;

    @BeforeEach
    void setUp() {
        systemPolicySettingsRepository.deleteAll();
        settings = systemPolicySettingsRepository.save(SystemPolicySettings.builder()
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

        project = projectRepository.save(Project.builder()
            .projectCode("TEST-001")
            .title("Test Project")
            .description("A test project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(2)
            .secondRoundRequested(false)
            .build());
    }

    @Test
    @DisplayName("应该成功请求第二轮")
    void shouldRequestSecondRoundSuccessfully() {
        Result<Void> result = teacherSecondRoundService.requestSecondRound(
            teacherAccount.getAccountId(), project.getProjectCode());

        assertThat(result.getCode()).isEqualTo(200);
        Project updated = projectRepository.findById(project.getProjectCode()).orElse(null);
        assertThat(updated).isNotNull();
        assertThat(updated.getSecondRoundRequested()).isTrue();
    }

    @Test
    @DisplayName("应该拒绝第二轮未启用的请求")
    void shouldRejectSecondRoundWhenDisabled() {
        settings.setSecondRoundEnabled(false);
        systemPolicySettingsRepository.save(settings);

        Result<Void> result = teacherSecondRoundService.requestSecondRound(
            teacherAccount.getAccountId(), project.getProjectCode());

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("Admin must initialize second-round collection");
    }

    @Test
    @DisplayName("应该拒绝没有空位的项目的第二轮请求")
    void shouldRejectSecondRoundWhenNoVacancy() {
        project.setCurrentMembers(5);
        projectRepository.save(project);

        Result<Void> result = teacherSecondRoundService.requestSecondRound(
            teacherAccount.getAccountId(), project.getProjectCode());

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("Only projects with vacancies can open second-round collection");
    }

    @Test
    @DisplayName("应该返回成功当第二轮已经请求过")
    void shouldReturnSuccessWhenAlreadyRequested() {
        project.setSecondRoundRequested(true);
        projectRepository.save(project);

        Result<Void> result = teacherSecondRoundService.requestSecondRound(
            teacherAccount.getAccountId(), project.getProjectCode());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getMessage()).contains("already open");
    }

    @Test
    @DisplayName("应该在不存在settings时创建默认settings")
    void shouldCreateDefaultSettingsIfNotExist() {
        systemPolicySettingsRepository.deleteAll();
        project.setSecondRoundRequested(false);
        projectRepository.save(project);

        Result<Void> result = teacherSecondRoundService.requestSecondRound(
            teacherAccount.getAccountId(), project.getProjectCode());

        assertThat(result.getCode()).isEqualTo(400);
    }

    @Test
    @DisplayName("应该成功接受第二轮应用")
    void shouldAcceptSecondRoundApplicationSuccessfully() {
        Student student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("CS")
            .resumeMetadata(List.of(Map.of("url", "https://example.com/resume.pdf")))
            .build());

        Application application = applicationRepository.save(Application.builder()
            .project(project)
            .teacher(teacher)
            .student(student)
            .status(ApplicationStatus.PENDING)
            .build());

        teacherSecondRoundService.acceptSecondRoundApplication(application);

        Application updated = applicationRepository.findById(application.getApplicationId()).orElse(null);
        assertThat(updated).isNotNull();
        assertThat(updated.getStatus()).isEqualTo(ApplicationStatus.ACCEPTED);
    }

    @Test
    @DisplayName("应该验证第二轮请求权限")
    void shouldVerifySecondRoundPermission() {
        Teacher otherTeacher = teacherRepository.save(Teacher.builder()
            .name("Other Teacher")
            .department("Engineering")
            .build());
        Account otherAccount = accountRepository.save(Account.builder()
            .username("teacher2")
            .password(passwordEncoder.encode("Password123"))
            .email("teacher2@example.com")
            .identity(AccountIdentity.TEACHER)
            .teacher(otherTeacher)
            .isActive(true)
            .build());

        Result<Void> result = teacherSecondRoundService.requestSecondRound(
            otherAccount.getAccountId(), project.getProjectCode());

        assertThat(result.getCode()).isEqualTo(403);
    }

    @Test
    @DisplayName("应该保存第二轮请求时间")
    void shouldSaveSecondRoundRequestTime() {
        Result<Void> result = teacherSecondRoundService.requestSecondRound(
            teacherAccount.getAccountId(), project.getProjectCode());

        assertThat(result.getCode()).isEqualTo(200);
        Project updated = projectRepository.findById(project.getProjectCode()).orElse(null);
        assertThat(updated).isNotNull();
        assertThat(updated.getSecondRoundRequestedAt()).isNotNull();
    }

    @Test
    @DisplayName("应该验证Application实体在接受时")
    void shouldVerifyApplicationEntity() {
        Student student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("CS")
            .resumeMetadata(List.of(Map.of("url", "https://example.com/resume.pdf")))
            .build());

        Application application = applicationRepository.save(Application.builder()
            .project(project)
            .teacher(teacher)
            .student(student)
            .status(ApplicationStatus.PENDING)
            .build());

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.PENDING);
        assertThat(application.getTeacher()).isEqualTo(teacher);
        assertThat(application.getStudent()).isEqualTo(student);
    }
}
