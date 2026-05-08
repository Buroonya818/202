package com.cpt202.backend.module4;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.SubmitApplicationRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.module4.service.StudentApplicationService;
import com.cpt202.backend.module4.service.StudentSecondRoundApplicationService;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@DisplayName("StudentSecondRoundApplicationService Integration Tests")
class StudentSecondRoundApplicationServiceIntegrationTest {

    @Autowired
    private StudentSecondRoundApplicationService studentSecondRoundApplicationService;

    @Autowired
    private StudentApplicationService studentApplicationService;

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

    private Account studentAccount;
    private Student student;
    private Project secondRoundProject;
    private Teacher teacher;
    private SystemPolicySettings settings;

    @BeforeEach
    void setUp() {
        systemPolicySettingsRepository.deleteAll();
        settings = systemPolicySettingsRepository.save(SystemPolicySettings.builder()
            .recommendationPolicy(RecommendationPolicy.DEFAULT)
            .secondRoundEnabled(true)
            .secondRoundInitializedAt(LocalDateTime.now().minusDays(1))
            .build());

        student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("CS")
            .resumeMetadata(List.of(Map.of(
                "url", "https://example.com/resume.pdf",
                "label", "Main Resume"
            )))
            .build());

        studentAccount = accountRepository.save(Account.builder()
            .username("student1")
            .password(passwordEncoder.encode("Password123"))
            .email("student@example.com")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        teacher = teacherRepository.save(Teacher.builder()
            .name("Dr. Test")
            .department("Engineering")
            .build());

        secondRoundProject = projectRepository.save(Project.builder()
            .projectCode("SECOND-001")
            .title("Second Round Project")
            .description("A second-round eligible project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .secondRoundRequested(true)
            .build());
    }

    private SubmitApplicationRequest createApplicationRequest(String projectCode) {
        SubmitApplicationRequest request = new SubmitApplicationRequest();
        request.setProjectCode(projectCode);
        request.setSelectedResumeUrl("https://example.com/resume.pdf");
        request.setSelectedResumeLabel("Main Resume");
        request.setMotivation("This is my motivation statement");
        request.setGroupLeaderRequest(false);
        return request;
    }

    @Test
    @DisplayName("应该验证第二轮项目资格")
    void shouldValidateSecondRoundProjectEligible() {
        List<Application> emptyApplications = List.of();
        String validationMessage = studentSecondRoundApplicationService.validateStudentSecondRoundSubmission(
            secondRoundProject, emptyApplications);

        assertThat(validationMessage).isNull();
    }

    @Test
    @DisplayName("应该拒绝非第二轮项目")
    void shouldRejectNonSecondRoundProject() {
        Project normalProject = projectRepository.save(Project.builder()
            .projectCode("NORMAL-001")
            .title("Normal Project")
            .description("Not eligible for second round")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .build());

        List<Application> emptyApplications = List.of();
        String validationMessage = studentSecondRoundApplicationService.validateStudentSecondRoundSubmission(
            normalProject, emptyApplications);

        assertThat(validationMessage).isNotNull();
        assertThat(validationMessage).contains("not open for second-round");
    }

    @Test
    @DisplayName("应该在项目没有容量时拒绝")
    void shouldRejectWhenProjectHasNoCapacity() {
        secondRoundProject.setCurrentMembers(secondRoundProject.getCapacity());
        projectRepository.save(secondRoundProject);

        List<Application> emptyApplications = List.of();
        String validationMessage = studentSecondRoundApplicationService.validateStudentSecondRoundSubmission(
            secondRoundProject, emptyApplications);

        assertThat(validationMessage).isNotNull();
        assertThat(validationMessage).contains("not open for second-round");
    }

    @Test
    @DisplayName("应该拒绝重复的第二轮申请")
    void shouldRejectDuplicateSecondRoundApplication() {
        Application existingSecondRound = applicationRepository.save(Application.builder()
            .project(secondRoundProject)
            .teacher(teacher)
            .student(student)
            .applyTime(LocalDateTime.now())
            .status(ApplicationStatus.PENDING)
            .applicationRound(ApplicationRound.SECOND_ROUND)
            .build());

        List<Application> existingApplications = List.of(existingSecondRound);
        String validationMessage = studentSecondRoundApplicationService.validateStudentSecondRoundSubmission(
            secondRoundProject, existingApplications);

        assertThat(validationMessage).isNotNull();
        assertThat(validationMessage).contains("only submit one second-round preference");
    }

    @Test
    @DisplayName("应该成功提交第二轮申请")
    void shouldSubmitSecondRoundApplicationSuccessfully() {
        SubmitApplicationRequest request = createApplicationRequest(secondRoundProject.getProjectCode());

        Result<Void> result = studentSecondRoundApplicationService.submitStudentSecondRoundApplication(
            studentAccount.getAccountId(),
            student,
            secondRoundProject,
            request,
            List.of()
        );

        assertThat(result.getCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("应该将申请记录为第二轮")
    void shouldRecordApplicationAsSecondRound() {
        SubmitApplicationRequest request = createApplicationRequest(secondRoundProject.getProjectCode());

        studentSecondRoundApplicationService.submitStudentSecondRoundApplication(
            studentAccount.getAccountId(),
            student,
            secondRoundProject,
            request,
            List.of()
        );

        Application savedApplication = applicationRepository.findByStudentStudentId(
            student.getStudentId()).stream()
            .filter(app -> app.getProject().getProjectCode().equals(secondRoundProject.getProjectCode()))
            .findFirst().orElse(null);
        assertThat(savedApplication).isNotNull();
        assertThat(savedApplication.getApplicationRound()).isEqualTo(ApplicationRound.SECOND_ROUND);
    }

    @Test
    @DisplayName("应该验证第二轮的简历和问题")
    void shouldValidateSecondRoundResumeAndQuestions() {
        SubmitApplicationRequest request = new SubmitApplicationRequest();
        request.setProjectCode(secondRoundProject.getProjectCode());
        request.setSelectedResumeUrl("https://nonexistent.com/resume.pdf");
        request.setSelectedResumeLabel("Nonexistent Resume");
        request.setMotivation("This is my motivation statement");
        request.setGroupLeaderRequest(false);

        Result<Void> result = studentSecondRoundApplicationService.submitStudentSecondRoundApplication(
            studentAccount.getAccountId(),
            student,
            secondRoundProject,
            request,
            List.of()
        );

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("existing resume");
    }

}
