package com.cpt202.backend.shared.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.admin.SpecialRequestDecisionRequest;
import com.cpt202.backend.dto.admin.SpecialRequestResponse;
import com.cpt202.backend.dto.special.SpecialProjectRequestCreateRequest;
import com.cpt202.backend.dto.special.SpecialProjectRequestResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.SpecialProjectRequest;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.SpecialRequestStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.SpecialProjectRequestRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SpecialProjectRequestService {

    private final SpecialProjectRequestRepository specialProjectRequestRepository;
    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ApplicationRepository applicationRepository;
    private final ActionRateLimitService actionRateLimitService;
    private final OperationLogService operationLogService;

    public SpecialProjectRequestService(
        SpecialProjectRequestRepository specialProjectRequestRepository,
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ApplicationRepository applicationRepository,
        ActionRateLimitService actionRateLimitService,
        OperationLogService operationLogService
    ) {
        this.specialProjectRequestRepository = specialProjectRequestRepository;
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.applicationRepository = applicationRepository;
        this.actionRateLimitService = actionRateLimitService;
        this.operationLogService = operationLogService;
    }

    @Transactional
    public Result<SpecialProjectRequestResponse> create(Long accountId, SpecialProjectRequestCreateRequest request, HttpServletRequest servletRequest) {
        Account account = requireStudentAccount(accountId);
        Student student = account.getStudent();
        if (student.getResumeLinks() == null || !student.getResumeLinks().contains(request.getSelectedResumeUrl())) {
            return Result.failure(400, "You must choose one of your existing resume links");
        }
        Project project = projectRepository.findById(request.getProjectCode())
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        actionRateLimitService.assertAllowed(
            accountId,
            "SPECIAL_REQUEST_CREATE",
            project.getProjectCode(),
            3,
            24 * 60 * 60,
            "You have submitted too many special requests today. Please wait before trying again."
        );

        SpecialProjectRequest saved = specialProjectRequestRepository.save(SpecialProjectRequest.builder()
            .student(student)
            .project(project)
            .selectedResumeUrl(request.getSelectedResumeUrl().trim())
            .reasonText(request.getReasonText().trim())
            .evidenceImageDataUrl(normalizeImage(request.getEvidenceImageDataUrl()))
            .status(SpecialRequestStatus.PENDING)
            .build());
        operationLogService.log(accountId, "SPECIAL_REQUEST_SUBMITTED", String.valueOf(saved.getSpecialRequestId()), "Submitted special project request", true, servletRequest);
        return Result.success("Special request submitted", toStudentResponse(saved));
    }

    @Transactional(readOnly = true)
    public Result<List<SpecialProjectRequestResponse>> listMine(Long accountId) {
        Account account = requireStudentAccount(accountId);
        return Result.success(
            "Special requests fetched",
            specialProjectRequestRepository.findByStudentStudentIdOrderByCreatedAtDesc(account.getStudent().getStudentId()).stream()
                .map(this::toStudentResponse)
                .toList()
        );
    }

    @Transactional(readOnly = true)
    public Result<List<SpecialRequestResponse>> listForAdmin() {
        return Result.success(
            "Special requests fetched",
            specialProjectRequestRepository.findTop100ByOrderByCreatedAtDesc().stream().map(this::toAdminResponse).toList()
        );
    }

    @Transactional
    public Result<SpecialRequestResponse> decide(Long adminAccountId, Long requestId, SpecialRequestDecisionRequest decision, HttpServletRequest servletRequest) {
        SpecialProjectRequest specialRequest = specialProjectRequestRepository.findById(requestId)
            .orElseThrow(() -> new IllegalArgumentException("Special request not found"));
        if (specialRequest.getStatus() != SpecialRequestStatus.PENDING) {
            return Result.failure(400, "This special request has already been processed");
        }
        String action = decision.getAction().trim().toUpperCase();
        specialRequest.setAdminDecisionNote(decision.getAdminDecisionNote());
        specialRequest.setDecidedByAccountId(adminAccountId);
        specialRequest.setDecidedAt(LocalDateTime.now());

        if ("APPROVE".equals(action)) {
            if (applicationRepository.existsByStudentStudentIdAndProjectProjectCode(
                specialRequest.getStudent().getStudentId(),
                specialRequest.getProject().getProjectCode()
            )) {
                return Result.failure(400, "The student already has an application for this project");
            }
            Application application = applicationRepository.save(Application.builder()
                .project(specialRequest.getProject())
                .teacher(specialRequest.getProject().getTeacher())
                .student(specialRequest.getStudent())
                .applyTime(LocalDateTime.now())
                .status(ApplicationStatus.PENDING)
                .coverLetter(specialRequest.getReasonText())
                .selectedResumeUrl(specialRequest.getSelectedResumeUrl())
                .assignedRole(ProjectMemberRole.MEMBER)
                .specialApproval(true)
                .specialRequestId(specialRequest.getSpecialRequestId())
                .note("Special request approved by admin")
                .build());
            specialRequest.setCreatedApplicationId(application.getApplicationId());
            specialRequest.setStatus(SpecialRequestStatus.APPROVED);
            operationLogService.log(adminAccountId, "SPECIAL_REQUEST_APPROVED", String.valueOf(requestId), "Approved special project request", true, servletRequest);
        } else if ("REJECT".equals(action) || "REJECTED".equals(action)) {
            specialRequest.setStatus(SpecialRequestStatus.REJECTED);
            operationLogService.log(adminAccountId, "SPECIAL_REQUEST_REJECTED", String.valueOf(requestId), "Rejected special project request", true, servletRequest);
        } else {
            return Result.failure(400, "Unsupported action");
        }

        specialProjectRequestRepository.save(specialRequest);
        return Result.success("Special request processed", toAdminResponse(specialRequest));
    }

    @Transactional(readOnly = true)
    public long countPending() {
        return specialProjectRequestRepository.findByStatusOrderByCreatedAtDesc(SpecialRequestStatus.PENDING).size();
    }

    private Account requireStudentAccount(Long accountId) {
        Account account = accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
        if (account.getIdentity() != AccountIdentity.STUDENT || account.getStudent() == null) {
            throw new IllegalArgumentException("Current account is not a student");
        }
        return account;
    }

    private String normalizeImage(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (!value.startsWith("data:image/")) {
            throw new IllegalArgumentException("Uploaded evidence image must use a supported local image format");
        }
        return value;
    }

    private SpecialProjectRequestResponse toStudentResponse(SpecialProjectRequest item) {
        return SpecialProjectRequestResponse.builder()
            .specialRequestId(item.getSpecialRequestId())
            .projectCode(item.getProject().getProjectCode())
            .projectTitle(item.getProject().getTitle())
            .teacherName(item.getProject().getTeacher() == null ? null : item.getProject().getTeacher().getName())
            .selectedResumeUrl(item.getSelectedResumeUrl())
            .reasonText(item.getReasonText())
            .evidenceImageDataUrl(item.getEvidenceImageDataUrl())
            .status(item.getStatus())
            .adminDecisionNote(item.getAdminDecisionNote())
            .createdApplicationId(item.getCreatedApplicationId())
            .createdAt(item.getCreatedAt())
            .decidedAt(item.getDecidedAt())
            .build();
    }

    private SpecialRequestResponse toAdminResponse(SpecialProjectRequest item) {
        return SpecialRequestResponse.builder()
            .specialRequestId(item.getSpecialRequestId())
            .studentId(item.getStudent().getStudentId())
            .studentName(item.getStudent().getName())
            .studentDepartment(item.getStudent().getDepartment())
            .projectCode(item.getProject().getProjectCode())
            .projectTitle(item.getProject().getTitle())
            .teacherName(item.getProject().getTeacher() == null ? null : item.getProject().getTeacher().getName())
            .selectedResumeUrl(item.getSelectedResumeUrl())
            .reasonText(item.getReasonText())
            .evidenceImageDataUrl(item.getEvidenceImageDataUrl())
            .status(item.getStatus())
            .adminDecisionNote(item.getAdminDecisionNote())
            .createdApplicationId(item.getCreatedApplicationId())
            .createdAt(item.getCreatedAt())
            .decidedAt(item.getDecidedAt())
            .build();
    }
}
