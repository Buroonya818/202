package com.cpt202.backend.module9.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.admin.AdminDashboardResponse;
import com.cpt202.backend.dto.admin.AdminProjectQaProjectResponse;
import com.cpt202.backend.dto.admin.AdminProjectQuestionResponse;
import com.cpt202.backend.dto.admin.OperationLogResponse;
import com.cpt202.backend.dto.admin.QaModerationRequest;
import com.cpt202.backend.dto.admin.SpecialRequestResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.EmergencyNotice;
import com.cpt202.backend.entity.OperationLog;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.ProjectQuestion;
import com.cpt202.backend.entity.QaPost;
import com.cpt202.backend.entity.SpecialProjectRequest;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.QaPostStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.enums.SpecialRequestStatus;
import com.cpt202.backend.module7.service.SecondRoundCollectionService;
import com.cpt202.backend.module7.service.SecondRoundCollectionService.SecondRoundInitialization;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.EmergencyNoticeRepository;
import com.cpt202.backend.repository.OperationLogRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectQuestionRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.QaPostRepository;
import com.cpt202.backend.repository.SpecialProjectRequestRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.cpt202.backend.shared.service.ApplicationMembershipSupportService;
import com.cpt202.backend.shared.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.TransactionSystemException;

@Service
public class AdminPolicyService {
    private static final Logger log = LoggerFactory.getLogger(AdminPolicyService.class);
    private static final int ACCOUNT_USERNAME_MAX_LENGTH = 50;
    private static final int ACCOUNT_EMAIL_MAX_LENGTH = 255;

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ProjectQuestionRepository projectQuestionRepository;
    private final ApplicationRepository applicationRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final SystemPolicySettingsRepository systemPolicySettingsRepository;
    private final QaPostRepository qaPostRepository;
    private final SpecialProjectRequestRepository specialProjectRequestRepository;
    private final OperationLogRepository operationLogRepository;
    private final EmergencyNoticeRepository emergencyNoticeRepository;
    private final OperationLogService operationLogService;
    private final SecondRoundCollectionService secondRoundCollectionService;
    private final ApplicationMembershipSupportService applicationMembershipSupportService;

    public AdminPolicyService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ProjectQuestionRepository projectQuestionRepository,
        ApplicationRepository applicationRepository,
        ProjectMemberRepository projectMemberRepository,
        SystemPolicySettingsRepository systemPolicySettingsRepository,
        QaPostRepository qaPostRepository,
        SpecialProjectRequestRepository specialProjectRequestRepository,
        OperationLogRepository operationLogRepository,
        EmergencyNoticeRepository emergencyNoticeRepository,
        OperationLogService operationLogService,
        SecondRoundCollectionService secondRoundCollectionService,
        ApplicationMembershipSupportService applicationMembershipSupportService
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.projectQuestionRepository = projectQuestionRepository;
        this.applicationRepository = applicationRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.systemPolicySettingsRepository = systemPolicySettingsRepository;
        this.qaPostRepository = qaPostRepository;
        this.specialProjectRequestRepository = specialProjectRequestRepository;
        this.operationLogRepository = operationLogRepository;
        this.emergencyNoticeRepository = emergencyNoticeRepository;
        this.operationLogService = operationLogService;
        this.secondRoundCollectionService = secondRoundCollectionService;
        this.applicationMembershipSupportService = applicationMembershipSupportService;
    }

    @Transactional(readOnly = true)
    public Result<AdminDashboardResponse> getDashboard() {
        List<Account> accounts = accountRepository.findAll();
        List<Application> applications = applicationRepository.findAll();
        List<Account> activeStudentAccounts = accounts.stream()
            .filter(account -> account.getIdentity() == AccountIdentity.STUDENT && Boolean.TRUE.equals(account.getIsActive()))
            .filter(account -> account.getStudent() != null)
            .toList();
        List<Account> activeTeacherAccounts = accounts.stream()
            .filter(account -> account.getIdentity() == AccountIdentity.TEACHER && Boolean.TRUE.equals(account.getIsActive()))
            .filter(account -> account.getTeacher() != null)
            .toList();
        List<Project> vacancyProjects = projectRepository.findAll().stream()
            .filter(project -> project.getStatus() == ProjectStatus.AVAILABLE)
            .filter(project -> (project.getCapacity() == null ? 0 : project.getCapacity()) > (project.getCurrentMembers() == null ? 0 : project.getCurrentMembers()))
            .toList();
        List<Project> fullProjects = projectRepository.findAll().stream()
            .filter(project -> project.getStatus() == ProjectStatus.AVAILABLE)
            .filter(project -> (project.getCapacity() == null ? 0 : project.getCapacity()) > 0)
            .filter(project -> (project.getCurrentMembers() == null ? 0 : project.getCurrentMembers()) >= (project.getCapacity() == null ? 0 : project.getCapacity()))
            .toList();
        List<QaPost> flaggedPosts = qaPostRepository.findByStatusOrderByUpdatedAtDesc(QaPostStatus.MASKED);
        List<SpecialProjectRequest> specialRequests = specialProjectRequestRepository.findTop100ByOrderByCreatedAtDesc();
        List<OperationLog> recentLogs = operationLogRepository.findTop100ByOrderByCreatedAtDesc();
        List<ProjectMember> pendingExitRequests = projectMemberRepository.findByStatus(ProjectMemberStatus.PENDING_TERMINATION);
        EmergencyNotice activeNotice = emergencyNoticeRepository.findFirstByActiveTrueOrderByPublishedAtDesc().orElse(null);
        SystemPolicySettings settings = getSettings();

        long unmatchedStudents = activeStudentAccounts.stream()
            .filter(account -> projectMemberRepository.findByStudentStudentId(account.getStudent().getStudentId()).isEmpty())
            .count();
        long matchedStudents = activeStudentAccounts.size() - unmatchedStudents;
        long completedTeachers = activeTeacherAccounts.stream()
            .filter(account -> isTeacherSelectionComplete(account.getTeacher().getTeacherId()))
            .count();
        long incompleteTeachers = activeTeacherAccounts.size() - completedTeachers;
        long submittedStudents = applications.stream().map(application -> application.getStudent().getStudentId()).distinct().count();
        long acceptedStudents = applications.stream()
            .filter(application -> application.getStatus() == ApplicationStatus.ACCEPTED)
            .map(application -> application.getStudent().getStudentId())
            .distinct()
            .count();

        AdminDashboardResponse response = AdminDashboardResponse.builder()
            .summary(
                AdminDashboardResponse.Summary.builder()
                    .activeAccounts((int) accounts.stream().filter(account -> Boolean.TRUE.equals(account.getIsActive())).count())
                    .studentAccounts((int) accounts.stream().filter(account -> account.getIdentity() == AccountIdentity.STUDENT && Boolean.TRUE.equals(account.getIsActive())).count())
                    .teacherAccounts((int) accounts.stream().filter(account -> account.getIdentity() == AccountIdentity.TEACHER && Boolean.TRUE.equals(account.getIsActive())).count())
                    .matchedStudents((int) matchedStudents)
                    .unmatchedStudents((int) unmatchedStudents)
                    .completedTeachers((int) completedTeachers)
                    .incompleteTeachers((int) incompleteTeachers)
                    .vacancyProjects(vacancyProjects.size())
                    .flaggedPosts(flaggedPosts.size())
                    .submittedStudents((int) submittedStudents)
                    .acceptedStudents((int) acceptedStudents)
                    .underfilledProjects(vacancyProjects.size())
                    .pendingSpecialRequests((int) specialRequests.stream().filter(item -> item.getStatus() == SpecialRequestStatus.PENDING).count())
                    .pendingExitRequests(pendingExitRequests.size())
                    .activeEmergencyNotices(activeNotice == null ? 0 : 1)
                    .applicationCount(applications.size())
                    .build()
            )
            .policy(
                AdminDashboardResponse.PolicySnapshot.builder()
                    .blindRecruiting(Boolean.TRUE.equals(settings.getBlindRecruiting()))
                    .secondRoundEnabled(Boolean.TRUE.equals(settings.getSecondRoundEnabled()))
                    .recommendationPolicy(settings.getRecommendationPolicy())
                    .secondRoundInitializedAt(settings.getSecondRoundInitializedAt())
                    .studentPopulationTarget(settings.getStudentPopulationTarget() == null ? 4000 : settings.getStudentPopulationTarget())
                    .build()
            )
            .accounts(accounts.stream().map(this::toAccountCard).toList())
            .vacancyProjects(vacancyProjects.stream().map(this::toVacancyCard).toList())
            .flaggedPosts(flaggedPosts.stream().map(this::toFlaggedCard).toList())
            .specialRequests(specialRequests.stream().limit(8).map(this::toSpecialRequestCard).toList())
            .recentLogs(recentLogs.stream().limit(12).map(this::toOperationLogCard).toList())
            .fullProjects(fullProjects.stream().map(this::toFullProjectCard).toList())
            .pendingExitRequests(pendingExitRequests.stream().map(this::toPendingExitRequestCard).toList())
            .activeNotice(activeNotice == null ? null : AdminDashboardResponse.EmergencyNoticeCard.builder()
                .noticeId(activeNotice.getNoticeId())
                .title(activeNotice.getTitle())
                .severity(activeNotice.getSeverity())
                .publishedAt(activeNotice.getPublishedAt())
                .build())
            .build();
        return Result.success("Admin dashboard fetched", response);
    }

    @Transactional
    public Result<Void> deleteAccount(Long accountId, HttpServletRequest request) {
        Account account = accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
        if (account.getIdentity() == AccountIdentity.ADMIN) {
            return Result.failure(400, "Admin accounts cannot be deleted");
        }

        if (account.getIdentity() == AccountIdentity.TEACHER && account.getTeacher() != null) {
            List<Project> projects = projectRepository.findByTeacherTeacherId(account.getTeacher().getTeacherId());
            for (Project project : projects) {
                project.setStatus(ProjectStatus.ARCHIVED);
            }
            projectRepository.saveAll(projects);

            List<Application> applications = applicationRepository.findByTeacherTeacherId(account.getTeacher().getTeacherId());
            for (Application application : applications) {
                if (application.getStatus() != ApplicationStatus.ACCEPTED) {
                    application.setStatus(ApplicationStatus.REJECTED);
                    application.setOfferExpireAt(null);
                }
            }
            applicationRepository.saveAll(applications);
        }

        if (account.getIdentity() == AccountIdentity.STUDENT && account.getStudent() != null) {
            List<Application> applications = applicationRepository.findByStudentStudentId(account.getStudent().getStudentId());
            for (Application application : applications) {
                application.setStatus(ApplicationStatus.WITHDRAWN);
                application.setWithdrawnAt(LocalDateTime.now());
                application.setOfferExpireAt(null);
            }
            applicationRepository.saveAll(applications);

            List<ProjectMember> members = projectMemberRepository.findByStudentStudentId(account.getStudent().getStudentId());
            projectMemberRepository.deleteAll(members);
            members.stream()
                .map(member -> member.getProject().getProjectCode())
                .distinct()
                .forEach(applicationMembershipSupportService::syncProjectMemberCount);
        }

        account.setIsActive(false);
        account.setUsername(buildDeletedUsername(account.getAccountId()));
        account.setEmail(buildDeletedEmail(account.getAccountId()));
        account.setPhone(null);
        validateDeletedAccountFields(account);
        try {
            accountRepository.saveAndFlush(account);
        } catch (ConstraintViolationException exception) {
            throw invalidDeletedAccountState(accountId, "Deleted account fields violate validation rules", exception);
        } catch (TransactionSystemException exception) {
            throw invalidDeletedAccountState(accountId, "Deleted account fields could not be persisted", exception);
        } catch (DataIntegrityViolationException exception) {
            throw invalidDeletedAccountState(accountId, "Deleted account fields conflict with uniqueness or column length constraints", exception);
        }
        Long currentAdminId = request.getAttribute("currentAccountId") instanceof Number number ? number.longValue() : null;
        operationLogService.log(currentAdminId, "ACCOUNT_DELETED", String.valueOf(accountId), "Deleted account with cascading cleanup", true, request);
        return Result.success("Account deleted with cascading cleanup", null);
    }

    @Transactional
    public Result<Void> initializeSecondRound(HttpServletRequest request) {
        SecondRoundInitialization initialization = secondRoundCollectionService.initializeSecondRound();
        List<Project> targetProjects = initialization.targetProjects();
        List<Account> unmatchedStudents = initialization.unmatchedStudents();
        List<Account> targetTeachers = initialization.targetTeachers();

        Long currentAdminId = request.getAttribute("currentAccountId") instanceof Number number ? number.longValue() : null;
        for (Account studentAccount : unmatchedStudents) {
            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("studentId", studentAccount.getStudent().getStudentId());
            metadata.put("projectCount", targetProjects.size());
            metadata.put("projectCodes", targetProjects.stream().map(Project::getProjectCode).toList());
            metadata.put("projectTitles", targetProjects.stream().map(Project::getTitle).toList());
            operationLogService.log(
                currentAdminId,
                "SECOND_ROUND_STUDENT_NOTIFICATION",
                studentAccount.getUsername(),
                "Second-round notification dispatched to unmatched student",
                true,
                request,
                metadata
            );
        }

        for (Account teacherAccount : targetTeachers) {
            List<Project> ownedProjects = targetProjects.stream()
                .filter(project -> project.getTeacher() != null && project.getTeacher().getTeacherId().equals(teacherAccount.getTeacher().getTeacherId()))
                .toList();
            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("teacherId", teacherAccount.getTeacher().getTeacherId());
            metadata.put("projectCount", ownedProjects.size());
            metadata.put("projectCodes", ownedProjects.stream().map(Project::getProjectCode).toList());
            metadata.put("projectTitles", ownedProjects.stream().map(Project::getTitle).toList());
            operationLogService.log(
                currentAdminId,
                "SECOND_ROUND_TEACHER_NOTIFICATION",
                teacherAccount.getUsername(),
                "Second-round notification dispatched to underfilled project supervisor",
                true,
                request,
                metadata
            );
        }

        Map<String, Object> summaryMetadata = new LinkedHashMap<>();
        summaryMetadata.put("vacancyProjectCount", targetProjects.size());
        summaryMetadata.put("unmatchedStudentCount", unmatchedStudents.size());
        summaryMetadata.put("teacherCount", targetTeachers.size());
        summaryMetadata.put("closedOrdinaryApplicationCount", initialization.closedOrdinaryApplicationCount());
        summaryMetadata.put("expiredTerminationRequestCount", initialization.expiredTerminationRequestCount());
        summaryMetadata.put("projectCodes", targetProjects.stream().map(Project::getProjectCode).toList());
        operationLogService.log(
            currentAdminId,
            "SECOND_ROUND_INITIALIZED",
            "SECOND_ROUND",
            "Second round initialized and notifications dispatched",
            true,
            request,
            summaryMetadata
        );

        return Result.success("Second round initialized and notifications dispatched", null);
    }

    @Transactional
    public Result<Void> setBlindRecruiting(boolean enabled) {
        SystemPolicySettings settings = getSettings();
        settings.setBlindRecruiting(enabled);
        systemPolicySettingsRepository.save(settings);
        return Result.success("Blind recruiting policy updated", null);
    }

    @Transactional
    public Result<Void> setRecommendationPolicy(RecommendationPolicy policy) {
        SystemPolicySettings settings = getSettings();
        settings.setRecommendationPolicy(policy == null ? RecommendationPolicy.DEFAULT : policy);
        systemPolicySettingsRepository.save(settings);
        return Result.success("Recommendation policy updated", null);
    }

    @Transactional
    public Result<Void> moderateQaPost(Long postId, QaModerationRequest request) {
        QaPost post = qaPostRepository.findById(postId).orElseThrow(() -> new IllegalArgumentException("Post not found"));
        String action = request.getAction().trim().toUpperCase();
        if ("IGNORE".equals(action)) {
            post.setMasked(false);
            post.setStatus(QaPostStatus.ACTIVE);
        } else if ("MODIFY".equals(action)) {
            if (request.getContent() == null || request.getContent().isBlank()) {
                return Result.failure(400, "Modified content cannot be blank");
            }
            post.setContent(request.getContent().trim());
            post.setMasked(false);
            post.setStatus(QaPostStatus.ACTIVE);
        } else if ("WITHDRAW".equals(action)) {
            post.setStatus(QaPostStatus.WITHDRAWN);
            post.setMasked(true);
            post.setReportCount(0);
            post.setLastReportReason(null);
        } else {
            return Result.failure(400, "Unsupported moderation action");
        }
        post.setAdminNote(request.getAdminNote());
        qaPostRepository.save(post);
        return Result.success("Flagged Q&A content handled", null);
    }

    @Transactional(readOnly = true)
    public Result<List<AdminProjectQaProjectResponse>> getProjectQaProjects() {
        List<ProjectQuestion> questions = projectQuestionRepository.findAll();
        Map<String, Long> questionCounts = new LinkedHashMap<>();
        Map<String, Long> hiddenCounts = new LinkedHashMap<>();
        for (ProjectQuestion question : questions) {
            questionCounts.merge(question.getProjectCode(), 1L, Long::sum);
            if (Boolean.TRUE.equals(question.getHidden())) {
                hiddenCounts.merge(question.getProjectCode(), 1L, Long::sum);
            }
        }

        List<AdminProjectQaProjectResponse> projects = projectRepository.findAll().stream()
            .sorted(Comparator
                .comparing(Project::getTitle, Comparator.nullsLast(String::compareToIgnoreCase))
                .thenComparing(Project::getProjectCode, Comparator.nullsLast(String::compareTo)))
            .map(project -> AdminProjectQaProjectResponse.builder()
                .projectCode(project.getProjectCode())
                .title(project.getTitle())
                .teacherName(project.getTeacher() == null ? "" : project.getTeacher().getName())
                .questionCount(questionCounts.getOrDefault(project.getProjectCode(), 0L))
                .hiddenQuestionCount(hiddenCounts.getOrDefault(project.getProjectCode(), 0L))
                .build())
            .toList();
        return Result.success("Project Q&A projects fetched", projects);
    }

    @Transactional(readOnly = true)
    public Result<List<AdminProjectQuestionResponse>> getProjectQuestionsForAdmin(String projectCode) {
        if (!projectRepository.existsById(projectCode)) {
            return Result.failure(404, "Project not found");
        }

        List<AdminProjectQuestionResponse> questions = projectQuestionRepository.findByProjectCodeOrderByCreatedAtDesc(projectCode).stream()
            .map(this::toAdminProjectQuestion)
            .toList();
        return Result.success("Project Q&A fetched", questions);
    }

    @Transactional
    public Result<Void> hideProjectQuestion(String projectCode, Long questionId) {
        if (!projectRepository.existsById(projectCode)) {
            return Result.failure(404, "Project not found");
        }

        ProjectQuestion question = projectQuestionRepository.findById(questionId)
            .filter(item -> projectCode.equals(item.getProjectCode()))
            .orElseThrow(() -> new IllegalArgumentException("Question not found"));
        question.setHidden(true);
        projectQuestionRepository.save(question);
        return Result.success("Project Q&A item hidden", null);
    }

    @Transactional(readOnly = true)
    public Result<List<OperationLogResponse>> getOperationLogs() {
        return Result.success(
            "Operation logs fetched",
            operationLogRepository.findTop100ByOrderByCreatedAtDesc().stream().map(log -> OperationLogResponse.builder()
                .logId(log.getLogId())
                .accountId(log.getAccountId())
                .username(log.getUsername())
                .displayName(log.getDisplayName())
                .identity(log.getIdentity())
                .actionType(log.getActionType())
                .actionTarget(log.getActionTarget())
                .description(log.getDescription())
                .ipAddress(log.getIpAddress())
                .success(Boolean.TRUE.equals(log.getSuccess()))
                .metadata(log.getMetadata())
                .createdAt(log.getCreatedAt())
                .build()).toList()
        );
    }

    @Transactional(readOnly = true)
    public Result<List<SpecialRequestResponse>> getSpecialRequests() {
        return Result.success(
            "Special requests fetched",
            specialProjectRequestRepository.findTop100ByOrderByCreatedAtDesc().stream().map(item -> SpecialRequestResponse.builder()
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
                .build()).toList()
        );
    }

    @Transactional(readOnly = true)
    public byte[] exportAcceptedStudentsCsv(HttpServletRequest request) {
        List<Project> fullProjects = projectRepository.findAll().stream()
            .filter(project -> project.getStatus() == ProjectStatus.AVAILABLE)
            .filter(project -> (project.getCapacity() == null ? 0 : project.getCapacity()) > 0)
            .filter(project -> (project.getCurrentMembers() == null ? 0 : project.getCurrentMembers()) >= (project.getCapacity() == null ? 0 : project.getCapacity()))
            .toList();
        StringBuilder csv = new StringBuilder("project_code,project_title,teacher_name,student_id,student_name,department,status\n");
        for (Project project : fullProjects) {
            List<Application> acceptedApplications = applicationRepository.findByProjectProjectCode(project.getProjectCode()).stream()
                .filter(application -> Set.of(ApplicationStatus.ACCEPTED, ApplicationStatus.PROVISIONAL_ACCEPTED).contains(application.getStatus()))
                .toList();
            for (Application application : acceptedApplications) {
                csv.append(csvCell(project.getProjectCode())).append(',')
                    .append(csvCell(project.getTitle())).append(',')
                    .append(csvCell(project.getTeacher() == null ? "" : project.getTeacher().getName())).append(',')
                    .append(csvCell(String.valueOf(application.getStudent().getStudentId()))).append(',')
                    .append(csvCell(application.getStudent().getName())).append(',')
                    .append(csvCell(application.getStudent().getDepartment())).append(',')
                    .append(csvCell(application.getStatus().name())).append('\n');
            }
        }
        Long currentAdminId = request.getAttribute("currentAccountId") instanceof Number number ? number.longValue() : null;
        operationLogService.log(currentAdminId, "FULL_PROJECT_EXPORT", "ALL_FULL_PROJECTS", "Exported accepted student CSV", true, request);
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    public SystemPolicySettings getSettings() {
        return systemPolicySettingsRepository.findById(1L).orElseGet(() -> systemPolicySettingsRepository.save(
            SystemPolicySettings.builder().settingsId(1L).recommendationPolicy(RecommendationPolicy.DEFAULT).build()
        ));
    }

    private AdminDashboardResponse.AccountCard toAccountCard(Account account) {
        String displayName = account.getUsername();
        String department = "";
        int projectCount = 0;
        int applicationCount = 0;

        if (account.getStudent() != null) {
            displayName = account.getStudent().getName();
            department = account.getStudent().getDepartment();
            applicationCount = applicationRepository.findByStudentStudentId(account.getStudent().getStudentId()).size();
        } else if (account.getTeacher() != null) {
            displayName = account.getTeacher().getName();
            department = account.getTeacher().getDepartment();
            projectCount = projectRepository.findByTeacherTeacherId(account.getTeacher().getTeacherId()).size();
        }

        return AdminDashboardResponse.AccountCard.builder()
            .accountId(account.getAccountId())
            .username(account.getUsername())
            .displayName(displayName)
            .department(department)
            .identity(account.getIdentity())
            .active(Boolean.TRUE.equals(account.getIsActive()))
            .projectCount(projectCount)
            .applicationCount(applicationCount)
            .build();
    }

    private AdminDashboardResponse.VacancyProjectCard toVacancyCard(Project project) {
        int currentMembers = project.getCurrentMembers() == null ? 0 : project.getCurrentMembers();
        int capacity = project.getCapacity() == null ? 0 : project.getCapacity();
        return AdminDashboardResponse.VacancyProjectCard.builder()
            .projectCode(project.getProjectCode())
            .title(project.getTitle())
            .teacherName(project.getTeacher() == null ? "" : project.getTeacher().getName())
            .capacity(capacity)
            .currentMembers(currentMembers)
            .vacancies(Math.max(0, capacity - currentMembers))
            .secondRoundRequested(Boolean.TRUE.equals(project.getSecondRoundRequested()))
            .secondRoundRequestedAt(project.getSecondRoundRequestedAt())
            .delegatedReviewerName(resolveAccountDisplayName(project.getDelegatedReviewerAccountId()))
            .build();
    }

    private AdminDashboardResponse.FlaggedPostCard toFlaggedCard(QaPost post) {
        return AdminDashboardResponse.FlaggedPostCard.builder()
            .postId(post.getPostId())
            .title(post.getTitle())
            .content(post.getContent())
            .authorDisplayName(post.getAuthorDisplayName())
            .status(post.getStatus())
            .reportCount(post.getReportCount())
            .masked(Boolean.TRUE.equals(post.getMasked()))
            .updatedAt(post.getUpdatedAt())
            .build();
    }

    private AdminProjectQuestionResponse toAdminProjectQuestion(ProjectQuestion question) {
        return AdminProjectQuestionResponse.builder()
            .id(question.getQuestionId())
            .projectCode(question.getProjectCode())
            .question(question.getQuestion())
            .answer(question.getAnswer())
            .studentName(question.getStudentName())
            .teacherName(question.getTeacherName())
            .createdAt(question.getCreatedAt())
            .answeredAt(question.getAnsweredAt())
            .hidden(Boolean.TRUE.equals(question.getHidden()))
            .build();
    }

    private AdminDashboardResponse.SpecialRequestCard toSpecialRequestCard(SpecialProjectRequest item) {
        return AdminDashboardResponse.SpecialRequestCard.builder()
            .specialRequestId(item.getSpecialRequestId())
            .studentName(item.getStudent().getName())
            .projectTitle(item.getProject().getTitle())
            .teacherName(item.getProject().getTeacher() == null ? null : item.getProject().getTeacher().getName())
            .status(item.getStatus())
            .createdAt(item.getCreatedAt())
            .build();
    }

    private AdminDashboardResponse.OperationLogCard toOperationLogCard(OperationLog log) {
        return AdminDashboardResponse.OperationLogCard.builder()
            .logId(log.getLogId())
            .displayName(log.getDisplayName())
            .identity(log.getIdentity())
            .actionType(log.getActionType())
            .description(log.getDescription())
            .createdAt(log.getCreatedAt())
            .build();
    }

    private AdminDashboardResponse.FullProjectExportCard toFullProjectCard(Project project) {
        int acceptedStudents = (int) applicationRepository.findByProjectProjectCode(project.getProjectCode()).stream()
            .filter(application -> Set.of(ApplicationStatus.ACCEPTED, ApplicationStatus.PROVISIONAL_ACCEPTED).contains(application.getStatus()))
            .count();
        return AdminDashboardResponse.FullProjectExportCard.builder()
            .projectCode(project.getProjectCode())
            .title(project.getTitle())
            .teacherName(project.getTeacher() == null ? "" : project.getTeacher().getName())
            .acceptedStudents(acceptedStudents)
            .build();
    }

    private AdminDashboardResponse.PendingExitRequestCard toPendingExitRequestCard(ProjectMember member) {
        Project project = member.getProject();
        return AdminDashboardResponse.PendingExitRequestCard.builder()
            .memberId(member.getMemberId())
            .studentName(member.getStudent() == null ? "" : member.getStudent().getName())
            .projectCode(project == null ? "" : project.getProjectCode())
            .projectTitle(project == null ? "" : project.getTitle())
            .teacherName(project == null || project.getTeacher() == null ? "" : project.getTeacher().getName())
            .reason(member.getTerminationReason())
            .requestedAt(member.getCreatedAt())
            .build();
    }

    private String csvCell(String value) {
        String safe = value == null ? "" : value.replace("\"", "\"\"");
        return "\"" + safe + "\"";
    }

    private int vacancyCount(Project project) {
        return Math.max(0, (project.getCapacity() == null ? 0 : project.getCapacity()) - (project.getCurrentMembers() == null ? 0 : project.getCurrentMembers()));
    }

    private boolean isTeacherSelectionComplete(Long teacherId) {
        List<Project> availableProjects = projectRepository.findByTeacherTeacherIdAndStatus(teacherId, ProjectStatus.AVAILABLE);
        if (availableProjects.isEmpty()) {
            return false;
        }
        return availableProjects.stream().allMatch(project -> vacancyCount(project) == 0);
    }

    private String resolveAccountDisplayName(Long accountId) {
        if (accountId == null) {
            return null;
        }
        return accountRepository.findById(accountId)
            .map(account -> {
                if (account.getStudent() != null) return account.getStudent().getName();
                if (account.getTeacher() != null) return account.getTeacher().getName();
                return account.getUsername();
            })
            .orElse(null);
    }

    private String buildDeletedUsername(Long accountId) {
        return "deleted_u_" + safeAccountId(accountId);
    }

    private String buildDeletedEmail(Long accountId) {
        return "deleted." + safeAccountId(accountId) + "@invalid.local";
    }

    private void validateDeletedAccountFields(Account account) {
        if (account.getUsername() == null || account.getUsername().isBlank()) {
            throw new IllegalArgumentException("Deleted account username cannot be blank");
        }
        if (account.getUsername().length() > ACCOUNT_USERNAME_MAX_LENGTH) {
            throw new IllegalArgumentException("Deleted account username exceeds max length 50");
        }
        if (account.getEmail() == null || account.getEmail().isBlank()) {
            throw new IllegalArgumentException("Deleted account email cannot be blank");
        }
        if (account.getEmail().length() > ACCOUNT_EMAIL_MAX_LENGTH) {
            throw new IllegalArgumentException("Deleted account email exceeds max length 255");
        }
    }

    private IllegalArgumentException invalidDeletedAccountState(Long accountId, String message, Exception exception) {
        log.error("Failed to soft-delete account {}", accountId, exception);
        String detail = mostSpecificMessage(exception);
        if (detail == null || detail.isBlank()) {
            return new IllegalArgumentException(message);
        }
        return new IllegalArgumentException(message + ": " + detail);
    }

    private String mostSpecificMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current.getMessage();
    }

    private long safeAccountId(Long accountId) {
        return accountId == null ? 0L : Math.abs(accountId);
    }
}
