package com.cpt202.backend.module5;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.InterviewInviteRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationInterview;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.module5.service.TeacherApplicationDecisionService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationInterviewRepository;
import com.cpt202.backend.repository.ApplicationOfferRepository;
import com.cpt202.backend.repository.ApplicationRepository;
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
@DisplayName("TeacherApplicationDecisionService Integration Tests")
class TeacherApplicationDecisionServiceIntegrationTest {

    @Autowired
    private TeacherApplicationDecisionService teacherApplicationDecisionService;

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
    private ApplicationInterviewRepository applicationInterviewRepository;

    @Autowired
    private ApplicationOfferRepository applicationOfferRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private Account teacherAccount;
    private Teacher teacher;
    private Project project;
    private Student student;
    private Application application;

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

        project = projectRepository.save(Project.builder()
            .projectCode("TEST-001")
            .title("Test Project")
            .description("A test project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .build());

        student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("CS")
            .resumeMetadata(List.of(Map.of(
                "url", "https://example.com/resume.pdf",
                "label", "Main Resume"
            )))
            .build());

        application = applicationRepository.save(Application.builder()
            .project(project)
            .teacher(teacher)
            .student(student)
            .applyTime(LocalDateTime.now())
            .status(ApplicationStatus.PENDING)
            .build());
    }

    @Test
    @DisplayName("应该成功邀请面试")
    void shouldInviteInterviewSuccessfully() {
        InterviewInviteRequest request = new InterviewInviteRequest();
        request.setSlots(List.of("2026-05-10 10:00", "2026-05-11 14:00"));

        Result<Void> result = teacherApplicationDecisionService.inviteInterview(
            teacherAccount.getAccountId(), application.getApplicationId(), request);

        assertThat(result.getCode()).isEqualTo(200);
        ApplicationInterview saved = applicationInterviewRepository.findById(application.getApplicationId()).orElse(null);
        assertThat(saved).isNotNull();
        assertThat(saved.getInterviewSlots()).hasSize(2);
    }

    @Test
    @DisplayName("应该拒绝第二轮应用的面试邀请")
    void shouldRejectSecondRoundApplicationForInterview() {
        application.setApplicationRound(ApplicationRound.SECOND_ROUND);
        applicationRepository.save(application);
        InterviewInviteRequest request = new InterviewInviteRequest();
        request.setSlots(List.of("2026-05-10 10:00", "2026-05-11 14:00"));

        Result<Void> result = teacherApplicationDecisionService.inviteInterview(
            teacherAccount.getAccountId(), application.getApplicationId(), request);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("Second-round applications skip the interview stage");
    }

    @Test
    @DisplayName("应该拒绝少于2个时间槽的面试邀请")
    void shouldRejectInterviewWithLessThanTwoSlots() {
        InterviewInviteRequest request = new InterviewInviteRequest();
        request.setSlots(List.of("2026-05-10 10:00"));

        Result<Void> result = teacherApplicationDecisionService.inviteInterview(
            teacherAccount.getAccountId(), application.getApplicationId(), request);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("At least two candidate interview slots are required");
    }

    @Test
    @DisplayName("应该拒绝超过5个时间槽的面试邀请")
    void shouldRejectInterviewWithMoreThanFiveSlots() {
        InterviewInviteRequest request = new InterviewInviteRequest();
        request.setSlots(List.of(
            "2026-05-10 10:00", "2026-05-10 11:00", "2026-05-10 12:00",
            "2026-05-10 13:00", "2026-05-10 14:00", "2026-05-10 15:00"
        ));

        Result<Void> result = teacherApplicationDecisionService.inviteInterview(
            teacherAccount.getAccountId(), application.getApplicationId(), request);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("No more than 5 candidate interview slots are allowed");
    }

    @Test
    @DisplayName("应该拒绝重复的面试时间槽")
    void shouldRejectInterviewWithDuplicateSlots() {
        InterviewInviteRequest request = new InterviewInviteRequest();
        request.setSlots(List.of("2026-05-10 10:00", "2026-05-10 10:00"));

        Result<Void> result = teacherApplicationDecisionService.inviteInterview(
            teacherAccount.getAccountId(), application.getApplicationId(), request);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("Duplicate interview slots are not allowed");
    }

    @Test
    @DisplayName("应该拒绝已临时接受的应用的面试邀请")
    void shouldRejectInterviewWhenProvisionallyAccepted() {
        application.setStatus(ApplicationStatus.PROVISIONAL_ACCEPTED);
        applicationRepository.save(application);
        InterviewInviteRequest request = new InterviewInviteRequest();
        request.setSlots(List.of("2026-05-10 10:00", "2026-05-11 14:00"));

        Result<Void> result = teacherApplicationDecisionService.inviteInterview(
            teacherAccount.getAccountId(), application.getApplicationId(), request);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("cannot be scheduled again");
    }

    @Test
    @DisplayName("应该拒绝已接受的应用的面试邀请")
    void shouldRejectInterviewWhenAccepted() {
        application.setStatus(ApplicationStatus.ACCEPTED);
        applicationRepository.save(application);
        InterviewInviteRequest request = new InterviewInviteRequest();
        request.setSlots(List.of("2026-05-10 10:00", "2026-05-11 14:00"));

        Result<Void> result = teacherApplicationDecisionService.inviteInterview(
            teacherAccount.getAccountId(), application.getApplicationId(), request);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("cannot be scheduled again");
    }

    @Test
    @DisplayName("应该拒绝已拒绝的应用的面试邀请")
    void shouldRejectInterviewWhenRejected() {
        application.setStatus(ApplicationStatus.REJECTED);
        applicationRepository.save(application);
        InterviewInviteRequest request = new InterviewInviteRequest();
        request.setSlots(List.of("2026-05-10 10:00", "2026-05-11 14:00"));

        Result<Void> result = teacherApplicationDecisionService.inviteInterview(
            teacherAccount.getAccountId(), application.getApplicationId(), request);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("cannot be scheduled again");
    }

    @Test
    @DisplayName("应该标准化时间槽（去除T字符）")
    void shouldNormalizeSlots() {
        InterviewInviteRequest request = new InterviewInviteRequest();
        request.setSlots(List.of("2026-05-10T10:00", "2026-05-11T14:00"));

        Result<Void> result = teacherApplicationDecisionService.inviteInterview(
            teacherAccount.getAccountId(), application.getApplicationId(), request);

        assertThat(result.getCode()).isEqualTo(200);
        ApplicationInterview saved = applicationInterviewRepository.findById(application.getApplicationId()).orElse(null);
        assertThat(saved).isNotNull();
        assertThat(saved.getInterviewSlots()).contains("2026-05-10 10:00", "2026-05-11 14:00");
    }

    @Test
    @DisplayName("应该排序和去重时间槽")
    void shouldSortAndDistinctSlots() {
        InterviewInviteRequest request = new InterviewInviteRequest();
        request.setSlots(List.of("2026-05-11 14:00", "2026-05-10 10:00"));

        Result<Void> result = teacherApplicationDecisionService.inviteInterview(
            teacherAccount.getAccountId(), application.getApplicationId(), request);

        assertThat(result.getCode()).isEqualTo(200);
        ApplicationInterview saved = applicationInterviewRepository.findById(application.getApplicationId()).orElse(null);
        assertThat(saved).isNotNull();
        assertThat(saved.getInterviewSlots()).hasSize(2);
    }

    @Test
    @DisplayName("应该保存邀请时间和状态")
    void shouldSaveInvitationMetadata() {
        InterviewInviteRequest request = new InterviewInviteRequest();
        request.setSlots(List.of("2026-05-10 10:00", "2026-05-11 14:00"));

        Result<Void> result = teacherApplicationDecisionService.inviteInterview(
            teacherAccount.getAccountId(), application.getApplicationId(), request);

        assertThat(result.getCode()).isEqualTo(200);
        ApplicationInterview saved = applicationInterviewRepository.findById(application.getApplicationId()).orElse(null);
        assertThat(saved).isNotNull();
        assertThat(saved.getInvitedAt()).isNotNull();
        assertThat(saved.getInterviewAccepted()).isNull();
        assertThat(saved.getSelectedInterviewSlot()).isNull();
    }

    @Test
    @DisplayName("应该在同一应用多次邀请时覆盖")
    void shouldOverwritePreviousInvitation() {
        InterviewInviteRequest request1 = new InterviewInviteRequest();
        request1.setSlots(List.of("2026-05-10 10:00", "2026-05-11 14:00"));

        teacherApplicationDecisionService.inviteInterview(
            teacherAccount.getAccountId(), application.getApplicationId(), request1);

        InterviewInviteRequest request2 = new InterviewInviteRequest();
        request2.setSlots(List.of("2026-05-20 09:00", "2026-05-21 15:00"));

        Result<Void> result = teacherApplicationDecisionService.inviteInterview(
            teacherAccount.getAccountId(), application.getApplicationId(), request2);

        assertThat(result.getCode()).isEqualTo(200);
        ApplicationInterview saved = applicationInterviewRepository.findById(application.getApplicationId()).orElse(null);
        assertThat(saved).isNotNull();
        assertThat(saved.getInterviewSlots()).contains("2026-05-20 09:00", "2026-05-21 15:00");
    }
}
