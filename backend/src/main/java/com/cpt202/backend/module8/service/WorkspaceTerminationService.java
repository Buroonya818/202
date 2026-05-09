package com.cpt202.backend.module8.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.TerminationDecisionRequest;
import com.cpt202.backend.dto.flow.TerminationRequest;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationWithdrawal;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ApplicationWithdrawalReason;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.repository.ApplicationOfferRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ApplicationWithdrawalRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.shared.service.ApplicationMembershipSupportService;
import com.cpt202.backend.shared.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkspaceTerminationService {

    // 这里管 accepted member 的退出流程：学生申请，老师同意或拒绝。
    private final ApplicationRepository applicationRepository;
    private final ApplicationOfferRepository applicationOfferRepository;
    private final ApplicationWithdrawalRepository applicationWithdrawalRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final OperationLogService operationLogService;
    private final ApplicationMembershipSupportService applicationMembershipSupportService;
    private final WorkspaceAccessService workspaceAccessService;

    public WorkspaceTerminationService(
        ApplicationRepository applicationRepository,
        ApplicationOfferRepository applicationOfferRepository,
        ApplicationWithdrawalRepository applicationWithdrawalRepository,
        ProjectMemberRepository projectMemberRepository,
        OperationLogService operationLogService,
        ApplicationMembershipSupportService applicationMembershipSupportService,
        WorkspaceAccessService workspaceAccessService
    ) {
        this.applicationRepository = applicationRepository;
        this.applicationOfferRepository = applicationOfferRepository;
        this.applicationWithdrawalRepository = applicationWithdrawalRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.operationLogService = operationLogService;
        this.applicationMembershipSupportService = applicationMembershipSupportService;
        this.workspaceAccessService = workspaceAccessService;
    }

    // 学生只能在第二轮开启前申请退出；申请后 member 进入 PENDING_TERMINATION。
    @Transactional
    public Result<Void> requestProjectTermination(
        Long accountId,
        Long memberId,
        TerminationRequest body,
        HttpServletRequest request
    ) {
        Student student = workspaceAccessService.getStudentByAccount(accountId);
        if (Boolean.TRUE.equals(workspaceAccessService.getSettings().getSecondRoundEnabled())) {
            return Result.failure(400, "Termination requests must be submitted before second-round collection opens");
        }

        ProjectMember member = projectMemberRepository.findById(memberId)
            .orElseThrow(() -> new IllegalArgumentException("Project member not found"));
        if (!Objects.equals(member.getStudent().getStudentId(), student.getStudentId())) {
            return Result.failure(403, "You can only request termination for your own project membership");
        }
        if (member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION) {
            return Result.failure(400, "This project already has a pending termination request");
        }
        if (member.getStatus() != ProjectMemberStatus.ACTIVE) {
            return Result.failure(400, "Only active project memberships can request termination");
        }
        // 退出申请要能追到当初 accepted 的 application，方便后续日志和状态联动。
        Application acceptedApplication = findAcceptedApplicationForMember(member)
            .orElseThrow(() -> new IllegalArgumentException("Accepted application not found for this membership"));

        String reason = WorkspaceText.normalizeNullableText(body.getReason());
        if (reason == null) {
            return Result.failure(400, "Termination reason is required");
        }

        member.setStatus(ProjectMemberStatus.PENDING_TERMINATION);
        member.setTerminationReason(reason);
        member.setTeacherFeedback(null);
        projectMemberRepository.save(member);

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("memberId", member.getMemberId());
        metadata.put("projectCode", member.getProject().getProjectCode());
        metadata.put("studentId", student.getStudentId());
        operationLogService.log(accountId, "PROJECT_TERMINATION_REQUESTED", String.valueOf(member.getMemberId()), "Student requested project termination", true, request, metadata);
        logFlowEvent(accountId, "PROJECT_TERMINATION_REQUESTED", acceptedApplication, member.getProject(), student.getName() + " requested project termination", null, null);

        return Result.success("Termination request submitted", null);
    }

    // 老师处理退出申请。同意会撤回 application 并删除成员；拒绝会恢复 ACTIVE。
    @Transactional
    public Result<Void> decideProjectTermination(
        Long accountId,
        Long memberId,
        TerminationDecisionRequest body,
        HttpServletRequest request
    ) {
        Teacher teacher = workspaceAccessService.getTeacherByAccount(accountId);
        if (Boolean.TRUE.equals(workspaceAccessService.getSettings().getSecondRoundEnabled())) {
            return Result.failure(400, "Termination decisions must be completed before second-round collection opens");
        }

        ProjectMember member = projectMemberRepository.findById(memberId)
            .orElseThrow(() -> new IllegalArgumentException("Project member not found"));
        if (!Objects.equals(member.getProject().getTeacher().getTeacherId(), teacher.getTeacherId())) {
            return Result.failure(403, "You can only decide termination requests for your own project members");
        }
        if (member.getStatus() != ProjectMemberStatus.PENDING_TERMINATION) {
            return Result.failure(400, "This member does not have a pending termination request");
        }

        boolean approved = Boolean.TRUE.equals(body.getApproved());
        String feedback = WorkspaceText.normalizeNullableText(body.getFeedback());
        if (!approved && feedback == null) {
            return Result.failure(400, "Feedback is required when rejecting a termination request");
        }

        Application acceptedApplication = findAcceptedApplicationForMember(member)
            .orElseThrow(() -> new IllegalArgumentException("Accepted application not found for this membership"));

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("memberId", member.getMemberId());
        metadata.put("projectCode", member.getProject().getProjectCode());
        metadata.put("studentId", member.getStudent().getStudentId());
        metadata.put("approved", approved);

        // 同意退出：学生不再占项目名额，对应申请记录改为 WITHDRAWN。
        if (approved) {
            acceptedApplication.setStatus(ApplicationStatus.WITHDRAWN);
            recordWithdrawal(acceptedApplication, ApplicationWithdrawalReason.WITHDRAWN_AFTER_APPROVED_EXIT, LocalDateTime.now());
            applicationRepository.save(acceptedApplication);
            applicationOfferRepository.findById(acceptedApplication.getApplicationId())
                .ifPresent(applicationOfferRepository::delete);

            String projectCode = member.getProject().getProjectCode();
            projectMemberRepository.delete(member);
            applicationMembershipSupportService.syncProjectMemberCount(projectCode);

            operationLogService.log(accountId, "PROJECT_TERMINATION_APPROVED", String.valueOf(memberId), "Teacher approved project termination", true, request, metadata);
            logFlowEvent(accountId, "PROJECT_TERMINATION_APPROVED", acceptedApplication, acceptedApplication.getProject(), teacher.getName() + " approved project termination", null, null);
            return Result.success("Termination approved", null);
        }

        // 拒绝退出：成员继续留在项目里，teacherFeedback 只作为退出处理反馈展示。
        member.setStatus(ProjectMemberStatus.ACTIVE);
        member.setTeacherFeedback(feedback);
        projectMemberRepository.save(member);

        operationLogService.log(accountId, "PROJECT_TERMINATION_REJECTED", String.valueOf(member.getMemberId()), "Teacher rejected project termination", true, request, metadata);
        logFlowEvent(accountId, "PROJECT_TERMINATION_REJECTED", acceptedApplication, member.getProject(), teacher.getName() + " rejected project termination", null, null);
        return Result.success("Termination rejected", null);
    }

    // Workspace 退出只认已经 ACCEPTED 的普通申请。
    private Optional<Application> findAcceptedApplicationForMember(ProjectMember member) {
        return applicationRepository.findByStudentStudentId(member.getStudent().getStudentId()).stream()
            .filter(application -> application.getStatus() == ApplicationStatus.ACCEPTED)
            .filter(application -> application.getProject().getProjectCode().equals(member.getProject().getProjectCode()))
            .findFirst();
    }

    // APPLICATION_WITHDRAWAL 是现在记录撤回原因和时间的地方，不再写回 Application.note。
    private void recordWithdrawal(
        Application application,
        ApplicationWithdrawalReason reason,
        LocalDateTime withdrawnAt
    ) {
        ApplicationWithdrawal withdrawal = applicationWithdrawalRepository.findById(application.getApplicationId())
            .orElseGet(() -> ApplicationWithdrawal.builder().application(application).build());
        withdrawal.setWithdrawnAt(withdrawnAt);
        withdrawal.setWithdrawnReason(reason);
        applicationWithdrawalRepository.save(withdrawal);
    }

    // 给通知/操作日志用的元数据，方便学生和老师看到退出申请的消息。
    private void logFlowEvent(
        Long actorAccountId,
        String actionType,
        Application application,
        Project project,
        String description,
        String selectedSlot,
        List<String> interviewSlots
    ) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("applicationId", application.getApplicationId());
        metadata.put("projectCode", project.getProjectCode());
        metadata.put("projectTitle", project.getTitle());
        metadata.put("teacherId", application.getTeacher().getTeacherId());
        metadata.put("teacherName", application.getTeacher().getName());
        metadata.put("studentId", application.getStudent().getStudentId());
        metadata.put("studentName", application.getStudent().getName());
        metadata.put("selectedSlot", selectedSlot);
        metadata.put("interviewSlots", interviewSlots);
        operationLogService.log(actorAccountId, actionType, String.valueOf(application.getApplicationId()), description, true, null, metadata);
    }
}
