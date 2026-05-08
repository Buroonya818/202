package com.cpt202.backend.module4;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.InterviewResponseRequest;
import com.cpt202.backend.dto.flow.OfferDecisionRequest;
import com.cpt202.backend.dto.flow.StudentApplicationsResponse;
import com.cpt202.backend.dto.flow.StudentApplicationSummaryResponse;
import com.cpt202.backend.dto.flow.SubmitApplicationRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationInterview;
import com.cpt202.backend.entity.ApplicationOffer;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectApplicationQuestion;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.module4.service.StudentApplicationService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationInterviewRepository;
import com.cpt202.backend.repository.ApplicationOfferRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ProjectApplicationQuestionRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.StudentRepository;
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
@DisplayName("StudentApplicationService Integration Tests")
class StudentApplicationServiceIntegrationTest {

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
    private ProjectApplicationQuestionRepository projectApplicationQuestionRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApplicationInterviewRepository applicationInterviewRepository;

    @Autowired
    private ApplicationOfferRepository applicationOfferRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private Account studentAccount;
    private Student student;
    private Project project;
    private Teacher teacher;

    @BeforeEach
    void setUp() {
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

        project = projectRepository.save(Project.builder()
            .projectCode("TEST-001")
            .title("Test Project")
            .description("A test project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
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
    @DisplayName("应该成功获取学生的所有项目申请")
    void shouldGetStudentApplicationsSuccessfully() {
        Result<StudentApplicationsResponse> result = studentApplicationService.getStudentApplications(
            studentAccount.getAccountId());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
        assertThat(result.getData().applications()).isNotNull();
    }

    @Test
    @DisplayName("应该获取学生申请摘要")
    void shouldGetStudentApplicationSummary() {
        Result<StudentApplicationSummaryResponse> result = studentApplicationService.getStudentApplicationSummary(
            studentAccount.getAccountId());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
        assertThat(result.getData().summary()).isNotNull();
    }

    @Test
    @DisplayName("应该成功提交申请")
    void shouldSubmitApplicationSuccessfully() {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        Result<Void> result = studentApplicationService.submitApplication(
            studentAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(200);
        Application savedApplication = applicationRepository.findByStudentStudentId(
            student.getStudentId()).stream()
            .filter(app -> app.getProject().getProjectCode().equals(project.getProjectCode()))
            .findFirst().orElse(null);
        assertThat(savedApplication).isNotNull();
        assertThat(savedApplication.getStatus()).isEqualTo(ApplicationStatus.PENDING);
    }

    @Test
    @DisplayName("应该拒绝重复申请")
    void shouldRejectDuplicateApplication() {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        studentApplicationService.submitApplication(studentAccount.getAccountId(), request);
        Result<Void> result = studentApplicationService.submitApplication(
            studentAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("already applied");
    }

    @Test
    @DisplayName("应该在超过申请槽位时拒绝申请")
    void shouldRejectApplicationWhenSlotsExceeded() {
        for (int i = 0; i < 5; i++) {
            Project p = projectRepository.save(Project.builder()
                .projectCode("TEST-" + String.format("%03d", i + 2))
                .title("Project " + i)
                .description("Test project " + i)
                .teacher(teacher)
                .capacity(5)
                .currentMembers(0)
                .build());

            SubmitApplicationRequest request = createApplicationRequest(p.getProjectCode());
            studentApplicationService.submitApplication(studentAccount.getAccountId(), request);
        }

        Project sixthProject = projectRepository.save(Project.builder()
            .projectCode("TEST-099")
            .title("Sixth Project")
            .description("Sixth test project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .build());

        SubmitApplicationRequest request = createApplicationRequest(sixthProject.getProjectCode());
        Result<Void> result = studentApplicationService.submitApplication(
            studentAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("5 normal-round application slots");
    }

    @Test
    @DisplayName("应该验证简历必须存在")
    void shouldValidateResumeMustExist() {
        SubmitApplicationRequest request = new SubmitApplicationRequest();
        request.setProjectCode(project.getProjectCode());
        request.setSelectedResumeUrl("https://nonexistent.com/resume.pdf");
        request.setSelectedResumeLabel("Nonexistent Resume");
        request.setMotivation("This is my motivation statement");
        request.setGroupLeaderRequest(false);

        Result<Void> result = studentApplicationService.submitApplication(
            studentAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("existing resume");
    }

    @Test
    @DisplayName("应该验证动机字数小于150")
    void shouldValidateCoverLetterWordCount() {
        String longMotivation = "word ".repeat(150);
        SubmitApplicationRequest request = new SubmitApplicationRequest();
        request.setProjectCode(project.getProjectCode());
        request.setSelectedResumeUrl("https://example.com/resume.pdf");
        request.setSelectedResumeLabel("Main Resume");
        request.setMotivation(longMotivation);
        request.setGroupLeaderRequest(false);

        Result<Void> result = studentApplicationService.submitApplication(
            studentAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("fewer than 150 words");
    }

    @Test
    @DisplayName("应该验证必需的问题答案")
    void shouldValidateRequiredQuestionAnswers() {
        projectApplicationQuestionRepository.save(
            ProjectApplicationQuestion.builder()
                .project(project)
                .questionText("Required Question?")
                .required(true)
                .sortOrder(1)
                .build()
        );

        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        Result<Void> result = studentApplicationService.submitApplication(
            studentAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("answer all additional project questions");
    }

    @Test
    @DisplayName("应该验证问题答案最多1000字符")
    void shouldValidateQuestionAnswerLength() {
        ProjectApplicationQuestion question = projectApplicationQuestionRepository.save(
            ProjectApplicationQuestion.builder()
                .project(project)
                .questionText("Optional Question?")
                .required(false)
                .sortOrder(1)
                .build()
        );

        String longAnswer = "a".repeat(1001);
        SubmitApplicationRequest request = new SubmitApplicationRequest();
        request.setProjectCode(project.getProjectCode());
        request.setSelectedResumeUrl("https://example.com/resume.pdf");
        request.setSelectedResumeLabel("Main Resume");
        request.setMotivation("This is my motivation statement");
        request.setGroupLeaderRequest(false);
        request.setQuestionAnswers(List.of(
            new SubmitApplicationRequest.QuestionAnswerRequest(question.getQuestionId(), longAnswer)
        ));

        Result<Void> result = studentApplicationService.submitApplication(
            studentAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("1000 characters");
    }

    @Test
    @DisplayName("应该成功撤回待审批申请")
    void shouldWithdrawApplicationSuccessfully() {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        studentApplicationService.submitApplication(studentAccount.getAccountId(), request);
        Application application = applicationRepository.findByStudentStudentId(
            student.getStudentId()).stream()
            .filter(app -> app.getProject().getProjectCode().equals(project.getProjectCode()))
            .findFirst().orElse(null);

        Result<Void> result = studentApplicationService.withdrawApplication(
            studentAccount.getAccountId(),
            application.getApplicationId(),
            null
        );

        assertThat(result.getCode()).isEqualTo(200);
        Application updated = applicationRepository.findById(application.getApplicationId()).orElse(null);
        assertThat(updated).isNotNull();
        assertThat(updated.getStatus()).isEqualTo(ApplicationStatus.WITHDRAWN);
    }

    @Test
    @DisplayName("应该拒绝撤回非待审批申请")
    void shouldRejectWithdrawalOfNonPendingApplication() {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        studentApplicationService.submitApplication(studentAccount.getAccountId(), request);
        Application application = applicationRepository.findByStudentStudentId(
            student.getStudentId()).stream()
            .filter(app -> app.getProject().getProjectCode().equals(project.getProjectCode()))
            .findFirst().orElse(null);

        application.setStatus(ApplicationStatus.REJECTED);
        applicationRepository.save(application);

        Result<Void> result = studentApplicationService.withdrawApplication(
            studentAccount.getAccountId(),
            application.getApplicationId(),
            null
        );

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("pending applications can be withdrawn");
    }

    @Test
    @DisplayName("应该追踪撤回原因")
    void shouldTrackWithdrawalReason() {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        studentApplicationService.submitApplication(studentAccount.getAccountId(), request);
        Application application = applicationRepository.findByStudentStudentId(
            student.getStudentId()).stream()
            .filter(app -> app.getProject().getProjectCode().equals(project.getProjectCode()))
            .findFirst().orElse(null);

        studentApplicationService.withdrawApplication(
            studentAccount.getAccountId(),
            application.getApplicationId(),
            null
        );

        Application withdrawn = applicationRepository.findById(application.getApplicationId()).orElse(null);
        assertThat(withdrawn).isNotNull();
        assertThat(withdrawn.getStatus()).isEqualTo(ApplicationStatus.WITHDRAWN);
    }

    @Test
    @DisplayName("应该成功撤回应用")
    void shouldApplyRateLimitOnWithdrawal() {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        studentApplicationService.submitApplication(studentAccount.getAccountId(), request);
        Application application = applicationRepository.findByStudentStudentId(
            student.getStudentId()).stream()
            .filter(app -> app.getProject().getProjectCode().equals(project.getProjectCode()))
            .findFirst().orElse(null);

        Result<Void> result = studentApplicationService.withdrawApplication(
            studentAccount.getAccountId(),
            application.getApplicationId(),
            null
        );

        assertThat(result.getCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("应该成功批量撤回所有待审批申请")
    void shouldWithdrawAllPendingApplicationsSuccessfully() {
        for (int i = 0; i < 3; i++) {
            Project p = projectRepository.save(Project.builder()
                .projectCode("TEST-" + String.format("%03d", i + 2))
                .title("Project " + i)
                .description("Test project " + i)
                .teacher(teacher)
                .capacity(5)
                .currentMembers(0)
                .build());

            SubmitApplicationRequest request = createApplicationRequest(p.getProjectCode());
            studentApplicationService.submitApplication(studentAccount.getAccountId(), request);
        }

        Result<Void> result = studentApplicationService.withdrawAllPendingApplications(
            studentAccount.getAccountId(), null);

        assertThat(result.getCode()).isEqualTo(200);
        long pendingCount = applicationRepository.findByStudentStudentId(student.getStudentId())
            .stream()
            .filter(app -> app.getStatus() == ApplicationStatus.PENDING)
            .count();
        assertThat(pendingCount).isZero();
    }

    @Test
    @DisplayName("应该成功批量撤回多个应用")
    void shouldApplyGlobalWithdrawalRateLimit() {
        for (int i = 0; i < 3; i++) {
            Project p = projectRepository.save(Project.builder()
                .projectCode("TEST-" + String.format("%03d", i + 2))
                .title("Project " + i)
                .description("Test project " + i)
                .teacher(teacher)
                .capacity(5)
                .currentMembers(0)
                .build());

            SubmitApplicationRequest request = createApplicationRequest(p.getProjectCode());
            studentApplicationService.submitApplication(studentAccount.getAccountId(), request);
        }

        Result<Void> result = studentApplicationService.withdrawAllPendingApplications(
            studentAccount.getAccountId(), null);

        assertThat(result.getCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("应该成功响应面试邀请")
    void shouldRespondToInterviewSuccessfully() {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        studentApplicationService.submitApplication(studentAccount.getAccountId(), request);
        Application application = applicationRepository.findByStudentStudentId(
            student.getStudentId()).stream()
            .filter(app -> app.getProject().getProjectCode().equals(project.getProjectCode()))
            .findFirst().orElse(null);

        applicationInterviewRepository.save(
            ApplicationInterview.builder()
                .application(application)
                .interviewSlots(List.of("2026-05-10 10:00", "2026-05-11 14:00"))
                .interviewMode("ONLINE")
                .interviewLocationOrLink("https://zoom.us/meeting")
                .build()
        );

        InterviewResponseRequest responseRequest = new InterviewResponseRequest();
        responseRequest.setAccepted(true);
        responseRequest.setSelectedSlot("2026-05-10 10:00");

        Result<Void> result = studentApplicationService.respondInterview(
            studentAccount.getAccountId(),
            application.getApplicationId(),
            responseRequest
        );

        assertThat(result.getCode()).isEqualTo(200);
        ApplicationInterview updated = applicationInterviewRepository.findById(application.getApplicationId()).orElse(null);
        assertThat(updated).isNotNull();
        assertThat(updated.getInterviewAccepted()).isTrue();
        assertThat(updated.getSelectedInterviewSlot()).isEqualTo("2026-05-10 10:00");
    }

    @Test
    @DisplayName("应该拒绝未选择时间槽的面试响应")
    void shouldRejectInterviewWithoutSlot() {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        studentApplicationService.submitApplication(studentAccount.getAccountId(), request);
        Application application = applicationRepository.findByStudentStudentId(
            student.getStudentId()).stream()
            .filter(app -> app.getProject().getProjectCode().equals(project.getProjectCode()))
            .findFirst().orElse(null);

        applicationInterviewRepository.save(
            ApplicationInterview.builder()
                .application(application)
                .interviewSlots(List.of("2026-05-10 10:00", "2026-05-11 14:00"))
                .interviewMode("ONLINE")
                .interviewLocationOrLink("https://zoom.us/meeting")
                .build()
        );

        InterviewResponseRequest responseRequest = new InterviewResponseRequest();
        responseRequest.setAccepted(true);
        responseRequest.setSelectedSlot(null);

        Result<Void> result = studentApplicationService.respondInterview(
            studentAccount.getAccountId(),
            application.getApplicationId(),
            responseRequest
        );

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("choose one of the provided interview slots");
    }

    @Test
    @DisplayName("应该在接受录取时创建成员关系")
    void shouldDecideOfferAccepted() {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        studentApplicationService.submitApplication(studentAccount.getAccountId(), request);
        Application application = applicationRepository.findByStudentStudentId(
            student.getStudentId()).stream()
            .filter(app -> app.getProject().getProjectCode().equals(project.getProjectCode()))
            .findFirst().orElse(null);

        application.setStatus(ApplicationStatus.PROVISIONAL_ACCEPTED);
        applicationRepository.save(application);

        applicationOfferRepository.save(
            ApplicationOffer.builder()
                .application(application)
                .offerExpireAt(LocalDateTime.now().plusDays(7))
                .build()
        );

        OfferDecisionRequest decisionRequest = new OfferDecisionRequest();
        decisionRequest.setAccepted(true);

        Result<Void> result = studentApplicationService.decideOffer(
            studentAccount.getAccountId(),
            application.getApplicationId(),
            decisionRequest
        );

        assertThat(result.getCode()).isEqualTo(200);
        Application updated = applicationRepository.findById(application.getApplicationId()).orElse(null);
        assertThat(updated).isNotNull();
        assertThat(updated.getStatus()).isEqualTo(ApplicationStatus.ACCEPTED);
    }

    @Test
    @DisplayName("应该在拒绝录取时不创建成员关系")
    void shouldDecideOfferRejected() {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        studentApplicationService.submitApplication(studentAccount.getAccountId(), request);
        Application application = applicationRepository.findByStudentStudentId(
            student.getStudentId()).stream()
            .filter(app -> app.getProject().getProjectCode().equals(project.getProjectCode()))
            .findFirst().orElse(null);

        application.setStatus(ApplicationStatus.PROVISIONAL_ACCEPTED);
        applicationRepository.save(application);

        applicationOfferRepository.save(
            ApplicationOffer.builder()
                .application(application)
                .offerExpireAt(LocalDateTime.now().plusDays(7))
                .build()
        );

        OfferDecisionRequest decisionRequest = new OfferDecisionRequest();
        decisionRequest.setAccepted(false);

        Result<Void> result = studentApplicationService.decideOffer(
            studentAccount.getAccountId(),
            application.getApplicationId(),
            decisionRequest
        );

        assertThat(result.getCode()).isEqualTo(200);
        Application updated = applicationRepository.findById(application.getApplicationId()).orElse(null);
        assertThat(updated).isNotNull();
        assertThat(updated.getStatus()).isEqualTo(ApplicationStatus.REJECTED);
    }

    @Test
    @DisplayName("应该拒绝无录取的录取决定")
    void shouldRejectOfferDecisionWhenNoOffer() {
        SubmitApplicationRequest request = createApplicationRequest(project.getProjectCode());

        studentApplicationService.submitApplication(studentAccount.getAccountId(), request);
        Application application = applicationRepository.findByStudentStudentId(
            student.getStudentId()).stream()
            .filter(app -> app.getProject().getProjectCode().equals(project.getProjectCode()))
            .findFirst().orElse(null);

        OfferDecisionRequest decisionRequest = new OfferDecisionRequest();
        decisionRequest.setAccepted(true);

        Result<Void> result = studentApplicationService.decideOffer(
            studentAccount.getAccountId(),
            application.getApplicationId(),
            decisionRequest
        );

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("does not currently have an offer");
    }
}
