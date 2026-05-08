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
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.module4.service.StudentApplicationService;
import com.cpt202.backend.module4.service.StudentSecondRoundApplicationService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationInterviewRepository;
import com.cpt202.backend.repository.ApplicationOfferRepository;
import com.cpt202.backend.repository.ApplicationQuestionAnswerRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ApplicationSubmissionRepository;
import com.cpt202.backend.repository.ApplicationWithdrawalRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectApplicationQuestionRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.cpt202.backend.shared.service.ActionRateLimitService;
import com.cpt202.backend.shared.service.ApplicationMembershipSupportService;
import com.cpt202.backend.shared.service.ApplicationPhaseResolver;
import com.cpt202.backend.shared.service.OperationLogService;
import com.cpt202.backend.shared.service.SecondRoundPolicyService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("StudentApplicationService Unit Tests")
class StudentApplicationServiceUnitTest {

    @Test
    @DisplayName("应该在第二轮模式下正确委托给StudentSecondRoundApplicationService")
    void shouldDelegateSecondRoundSubmissionWriteToModule4StudentSecondRoundService() {
        Long accountId = 101L;
        Long studentId = 202L;
        String resumeUrl = "/uploads/resumes/second-round.pdf";

        Student student = Student.builder()
            .studentId(studentId)
            .name("Second Round Student")
            .resumeMetadata(List.of(resumeMetadataItem("second-round.pdf", resumeUrl, true)))
            .build();
        Account account = Account.builder()
            .accountId(accountId)
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build();
        Teacher teacher = Teacher.builder()
            .teacherId(303L)
            .name("Second Round Teacher")
            .build();
        Project project = Project.builder()
            .projectCode("PROJ-SECOND")
            .title("Second Round Project")
            .teacher(teacher)
            .capacity(2)
            .currentMembers(0)
            .secondRoundRequested(true)
            .build();
        SystemPolicySettings settings = SystemPolicySettings.builder()
            .recommendationPolicy(RecommendationPolicy.DEFAULT)
            .secondRoundEnabled(true)
            .secondRoundInitializedAt(LocalDateTime.now().minusDays(1))
            .build();
        SubmitApplicationRequest request = new SubmitApplicationRequest();
        request.setProjectCode(project.getProjectCode());
        request.setSelectedResumeUrl(resumeUrl);
        request.setMotivation("Second round motivation");
        request.setGroupLeaderRequest(false);

        AccountRepository accountRepository = mock(AccountRepository.class);
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        ApplicationInterviewRepository applicationInterviewRepository = mock(ApplicationInterviewRepository.class);
        ApplicationOfferRepository applicationOfferRepository = mock(ApplicationOfferRepository.class);
        ApplicationSubmissionRepository applicationSubmissionRepository = mock(ApplicationSubmissionRepository.class);
        ApplicationWithdrawalRepository applicationWithdrawalRepository = mock(ApplicationWithdrawalRepository.class);
        ProjectApplicationQuestionRepository projectApplicationQuestionRepository = mock(ProjectApplicationQuestionRepository.class);
        ApplicationQuestionAnswerRepository applicationQuestionAnswerRepository = mock(ApplicationQuestionAnswerRepository.class);
        ProjectMemberRepository projectMemberRepository = mock(ProjectMemberRepository.class);
        SystemPolicySettingsRepository settingsRepository = mock(SystemPolicySettingsRepository.class);
        ActionRateLimitService actionRateLimitService = mock(ActionRateLimitService.class);
        OperationLogService operationLogService = mock(OperationLogService.class);
        ApplicationMembershipSupportService membershipSupportService = mock(ApplicationMembershipSupportService.class);
        StudentSecondRoundApplicationService studentSecondRoundApplicationService = mock(StudentSecondRoundApplicationService.class);
        SecondRoundPolicyService secondRoundPolicyService = mock(SecondRoundPolicyService.class);
        ApplicationPhaseResolver applicationPhaseResolver = mock(ApplicationPhaseResolver.class);

        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(applicationRepository.existsByStudentStudentIdAndStatus(studentId, ApplicationStatus.ACCEPTED)).thenReturn(false);
        when(settingsRepository.findAll()).thenReturn(List.of(settings));
        when(projectRepository.findById(project.getProjectCode())).thenReturn(Optional.of(project));
        when(applicationRepository.findByStudentStudentId(studentId)).thenReturn(List.of());
        when(projectMemberRepository.findByStudentStudentId(studentId)).thenReturn(List.of());
        when(secondRoundPolicyService.isSecondRoundActive(settings, true)).thenReturn(true);
        Result<Void> delegatedResult = Result.success("Application submitted", null);
        when(studentSecondRoundApplicationService.submitStudentSecondRoundApplication(
            eq(accountId),
            same(student),
            same(project),
            same(request),
            anyList()
        )).thenReturn(delegatedResult);

        StudentApplicationService service = new StudentApplicationService(
            accountRepository,
            projectRepository,
            applicationRepository,
            applicationInterviewRepository,
            applicationOfferRepository,
            applicationSubmissionRepository,
            applicationWithdrawalRepository,
            projectApplicationQuestionRepository,
            applicationQuestionAnswerRepository,
            projectMemberRepository,
            settingsRepository,
            actionRateLimitService,
            operationLogService,
            membershipSupportService,
            studentSecondRoundApplicationService,
            secondRoundPolicyService,
            applicationPhaseResolver
        );

        Result<Void> result = service.submitApplication(accountId, request);

        assertThat(result).isSameAs(delegatedResult);
        verify(studentSecondRoundApplicationService).submitStudentSecondRoundApplication(
            eq(accountId),
            same(student),
            same(project),
            same(request),
            anyList()
        );
        verify(applicationRepository, never()).save(any(Application.class));
    }

    @Test
    @DisplayName("应该在正常模式下保存应用而不委托")
    void shouldSaveApplicationInNormalModeWithoutDelegation() {
        Long accountId = 101L;
        Long studentId = 202L;
        String resumeUrl = "/uploads/resumes/normal.pdf";

        Student student = Student.builder()
            .studentId(studentId)
            .name("Normal Student")
            .resumeMetadata(List.of(resumeMetadataItem("normal.pdf", resumeUrl, true)))
            .build();
        Account account = Account.builder()
            .accountId(accountId)
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build();
        Teacher teacher = Teacher.builder()
            .teacherId(303L)
            .name("Normal Teacher")
            .build();
        Project project = Project.builder()
            .projectCode("PROJ-NORMAL")
            .title("Normal Project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .build();
        SystemPolicySettings settings = SystemPolicySettings.builder()
            .recommendationPolicy(RecommendationPolicy.DEFAULT)
            .secondRoundEnabled(false)
            .build();
        SubmitApplicationRequest request = new SubmitApplicationRequest();
        request.setProjectCode(project.getProjectCode());
        request.setSelectedResumeUrl(resumeUrl);
        request.setMotivation("Normal motivation");
        request.setGroupLeaderRequest(false);

        AccountRepository accountRepository = mock(AccountRepository.class);
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        ApplicationInterviewRepository applicationInterviewRepository = mock(ApplicationInterviewRepository.class);
        ApplicationOfferRepository applicationOfferRepository = mock(ApplicationOfferRepository.class);
        ApplicationSubmissionRepository applicationSubmissionRepository = mock(ApplicationSubmissionRepository.class);
        ApplicationWithdrawalRepository applicationWithdrawalRepository = mock(ApplicationWithdrawalRepository.class);
        ProjectApplicationQuestionRepository projectApplicationQuestionRepository = mock(ProjectApplicationQuestionRepository.class);
        ApplicationQuestionAnswerRepository applicationQuestionAnswerRepository = mock(ApplicationQuestionAnswerRepository.class);
        ProjectMemberRepository projectMemberRepository = mock(ProjectMemberRepository.class);
        SystemPolicySettingsRepository settingsRepository = mock(SystemPolicySettingsRepository.class);
        ActionRateLimitService actionRateLimitService = mock(ActionRateLimitService.class);
        OperationLogService operationLogService = mock(OperationLogService.class);
        ApplicationMembershipSupportService membershipSupportService = mock(ApplicationMembershipSupportService.class);
        StudentSecondRoundApplicationService studentSecondRoundApplicationService = mock(StudentSecondRoundApplicationService.class);
        SecondRoundPolicyService secondRoundPolicyService = mock(SecondRoundPolicyService.class);
        ApplicationPhaseResolver applicationPhaseResolver = mock(ApplicationPhaseResolver.class);

        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(applicationRepository.existsByStudentStudentIdAndStatus(studentId, ApplicationStatus.ACCEPTED)).thenReturn(false);
        when(settingsRepository.findAll()).thenReturn(List.of(settings));
        when(projectRepository.findById(project.getProjectCode())).thenReturn(Optional.of(project));
        when(applicationRepository.findByStudentStudentId(studentId)).thenReturn(List.of());
        when(projectMemberRepository.findByStudentStudentId(studentId)).thenReturn(List.of());
        when(secondRoundPolicyService.isSecondRoundActive(settings, true)).thenReturn(false);
        when(projectApplicationQuestionRepository.findByProjectProjectCodeOrderBySortOrderAsc(project.getProjectCode()))
            .thenReturn(List.of());
        Application savedApp = Application.builder()
            .applicationId(999L)
            .project(project)
            .teacher(teacher)
            .student(student)
            .status(ApplicationStatus.PENDING)
            .build();
        when(applicationRepository.save(any(Application.class))).thenReturn(savedApp);

        StudentApplicationService service = new StudentApplicationService(
            accountRepository,
            projectRepository,
            applicationRepository,
            applicationInterviewRepository,
            applicationOfferRepository,
            applicationSubmissionRepository,
            applicationWithdrawalRepository,
            projectApplicationQuestionRepository,
            applicationQuestionAnswerRepository,
            projectMemberRepository,
            settingsRepository,
            actionRateLimitService,
            operationLogService,
            membershipSupportService,
            studentSecondRoundApplicationService,
            secondRoundPolicyService,
            applicationPhaseResolver
        );

        Result<Void> result = service.submitApplication(accountId, request);

        assertThat(result.getCode()).isEqualTo(200);
        verify(applicationRepository).save(any(Application.class));
        verify(studentSecondRoundApplicationService, never()).submitStudentSecondRoundApplication(
            any(), any(), any(), any(), any()
        );
    }

    private Map<String, Object> resumeMetadataItem(String name, String url, boolean isDefault) {
        return Map.of(
            "resumeId", "metadata-test",
            "name", name,
            "url", url,
            "uploadedAt", "2026-05-08T00:00:00",
            "size", 1024L,
            "isDefault", isDefault
        );
    }
}
