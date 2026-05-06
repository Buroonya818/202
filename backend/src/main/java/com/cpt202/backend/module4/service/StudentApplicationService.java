package com.cpt202.backend.module4.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.InterviewResponseRequest;
import com.cpt202.backend.dto.flow.OfferDecisionRequest;
import com.cpt202.backend.dto.flow.StudentApplicationsResponse;
import com.cpt202.backend.dto.flow.StudentApplicationSummaryResponse;
import com.cpt202.backend.dto.flow.StudentDashboardResponse;
import com.cpt202.backend.dto.flow.SubmitApplicationRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationInterview;
import com.cpt202.backend.entity.ApplicationOffer;
import com.cpt202.backend.entity.ApplicationQuestionAnswer;
import com.cpt202.backend.entity.ApplicationSubmission;
import com.cpt202.backend.entity.ApplicationWithdrawal;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.ProjectApplicationQuestion;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ApplicationWithdrawalReason;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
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
import com.cpt202.backend.shared.service.ApplicationPhaseResolver;
import com.cpt202.backend.shared.service.ApplicationMembershipSupportService;
import com.cpt202.backend.shared.service.OperationLogService;
import com.cpt202.backend.shared.service.SecondRoundPolicyService;
import com.cpt202.backend.util.ResumeMetadataUtils;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.stream.Collectors;

@Service
public class StudentApplicationService {

    private static final int MAX_ACTIVE_APPLICATIONS = 5;

    private record StudentApplicationReadSnapshot(
        Student student,
        SystemPolicySettings settings,
        List<Application> applications,
        Map<String, Application> currentApplicationsByProjectCode,
        List<ProjectMember> memberships,
        boolean hasAcceptedOffer,
        boolean slided,
        boolean secondRoundMode,
        boolean secondRoundChanceUsed,
        int occupiedApplicationCount,
        int applicationSlotLimit
    ) {}

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationInterviewRepository applicationInterviewRepository;
    private final ApplicationOfferRepository applicationOfferRepository;
    private final ApplicationSubmissionRepository applicationSubmissionRepository;
    private final ApplicationWithdrawalRepository applicationWithdrawalRepository;
    private final ProjectApplicationQuestionRepository projectApplicationQuestionRepository;
    private final ApplicationQuestionAnswerRepository applicationQuestionAnswerRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final SystemPolicySettingsRepository systemPolicySettingsRepository;
    private final ActionRateLimitService actionRateLimitService;
    private final OperationLogService operationLogService;
    private final ApplicationMembershipSupportService applicationMembershipSupportService;
    private final StudentSecondRoundApplicationService studentSecondRoundApplicationService;
    private final SecondRoundPolicyService secondRoundPolicyService;
    private final ApplicationPhaseResolver applicationPhaseResolver;

    public StudentApplicationService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ApplicationRepository applicationRepository,
        ApplicationInterviewRepository applicationInterviewRepository,
        ApplicationOfferRepository applicationOfferRepository,
        ApplicationSubmissionRepository applicationSubmissionRepository,
        ApplicationWithdrawalRepository applicationWithdrawalRepository,
        ProjectApplicationQuestionRepository projectApplicationQuestionRepository,
        ApplicationQuestionAnswerRepository applicationQuestionAnswerRepository,
        ProjectMemberRepository projectMemberRepository,
        SystemPolicySettingsRepository systemPolicySettingsRepository,
        ActionRateLimitService actionRateLimitService,
        OperationLogService operationLogService,
        ApplicationMembershipSupportService applicationMembershipSupportService,
        StudentSecondRoundApplicationService studentSecondRoundApplicationService,
        SecondRoundPolicyService secondRoundPolicyService,
        ApplicationPhaseResolver applicationPhaseResolver
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.applicationRepository = applicationRepository;
        this.applicationInterviewRepository = applicationInterviewRepository;
        this.applicationOfferRepository = applicationOfferRepository;
        this.applicationSubmissionRepository = applicationSubmissionRepository;
        this.applicationWithdrawalRepository = applicationWithdrawalRepository;
        this.projectApplicationQuestionRepository = projectApplicationQuestionRepository;
        this.applicationQuestionAnswerRepository = applicationQuestionAnswerRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.systemPolicySettingsRepository = systemPolicySettingsRepository;
        this.actionRateLimitService = actionRateLimitService;
        this.operationLogService = operationLogService;
        this.applicationMembershipSupportService = applicationMembershipSupportService;
        this.studentSecondRoundApplicationService = studentSecondRoundApplicationService;
        this.secondRoundPolicyService = secondRoundPolicyService;
        this.applicationPhaseResolver = applicationPhaseResolver;
    }

    @Transactional
    public Result<StudentApplicationsResponse> getStudentApplications(Long accountId) {
        StudentApplicationReadSnapshot snapshot = buildStudentApplicationReadSnapshot(accountId);
        StudentApplicationsResponse response = StudentApplicationsResponse.builder()
            .summary(buildStudentFlowSummary(snapshot))
            .policy(buildPolicySnapshot(snapshot.settings()))
            .applications(snapshot.applications().stream().map(this::toStudentApplicationCard).toList())
            .build();
        return Result.success("Student applications fetched", response);
    }

    @Transactional
    public Result<StudentApplicationSummaryResponse> getStudentApplicationSummary(Long accountId) {
        StudentApplicationReadSnapshot snapshot = buildStudentApplicationReadSnapshot(accountId);
        StudentApplicationSummaryResponse response = StudentApplicationSummaryResponse.builder()
            .summary(buildStudentFlowSummary(snapshot))
            .policy(buildPolicySnapshot(snapshot.settings()))
            .build();
        return Result.success("Student application summary fetched", response);
    }

    @Transactional
    public Result<Void> submitApplication(Long accountId, SubmitApplicationRequest request) {
        Student student = getStudentByAccount(accountId);
        ensureStudentHasNoConfirmedOffer(student.getStudentId());
        SystemPolicySettings settings = getSettings();

        Project project = projectRepository.findById(request.getProjectCode())
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));

        List<Application> existingApplications = sortApplicationsByRecency(
            applicationRepository.findByStudentStudentId(student.getStudentId())
        );
        expireOverdueOffers(existingApplications);
        existingApplications = sortApplicationsByRecency(existingApplications);
        boolean hasActiveMembership = !projectMemberRepository.findByStudentStudentId(student.getStudentId()).isEmpty();
        boolean secondRoundMode = secondRoundPolicyService.isSecondRoundActive(settings, !hasActiveMembership);

        Map<String, Application> currentApplicationsByProjectCode = mapCurrentEffectiveApplicationsByProject(existingApplications);
        Application currentProjectApplication = currentApplicationsByProjectCode.get(project.getProjectCode());
        if (currentProjectApplication != null) {
            if (currentProjectApplication.getStatus() == ApplicationStatus.REJECTED) {
                return Result.failure(400, "You cannot reapply to a project that has already rejected your application");
            }
            return Result.failure(400, "You have already applied to this project");
        }

        int occupiedApplicationCount = countOccupiedApplicationSlots(currentApplicationsByProjectCode.values());
        if (secondRoundMode) {
            String validationMessage = studentSecondRoundApplicationService.validateStudentSecondRoundSubmission(project, existingApplications);
            if (validationMessage != null) {
                return Result.failure(400, validationMessage);
            }
        } else if (occupiedApplicationCount >= MAX_ACTIVE_APPLICATIONS) {
            return Result.failure(400, "A student can only occupy 5 normal-round application slots at once");
        }

        if (!studentResumeMetadataContainsUrl(student, request.getSelectedResumeUrl())) {
            return Result.failure(400, "You must choose one of your existing resume metadata items");
        }

        if (countWords(request.getMotivation()) >= 150) {
            return Result.failure(400, "Motivation must be fewer than 150 words");
        }

        if (secondRoundMode) {
            return studentSecondRoundApplicationService.submitStudentSecondRoundApplication(
                accountId,
                student,
                project,
                request,
                existingApplications
            );
        }

        List<ProjectApplicationQuestion> projectQuestions = projectApplicationQuestionRepository
            .findByProjectProjectCodeOrderBySortOrderAsc(project.getProjectCode());
        Result<Void> questionValidation = validateQuestionAnswers(projectQuestions, request);
        if (questionValidation != null) {
            return questionValidation;
        }

        Application application = Application.builder()
            .project(project)
            .teacher(project.getTeacher())
            .student(student)
            .applyTime(LocalDateTime.now())
            .status(ApplicationStatus.PENDING)
            .applicationRound(ApplicationRound.NORMAL)
            .build();
        application = applicationRepository.save(application);
        saveSubmissionSnapshot(application, request);
        saveQuestionAnswers(application, projectQuestions, request);
        logFlowEvent(accountId, "APPLICATION_SUBMITTED", application, project, student.getName() + " submitted an application", null, null);

        return Result.success("Application submitted", null);
    }

    @Transactional
    public Result<Void> withdrawApplication(Long accountId, Long applicationId, HttpServletRequest servletRequest) {
        Student student = getStudentByAccount(accountId);
        actionRateLimitService.assertAllowed(
            accountId,
            "APPLICATION_WITHDRAW",
            "APP:" + applicationId,
            2,
            10 * 60,
            "You are withdrawing this application too frequently. Please stop repeated clicks and try again later."
        );
        actionRateLimitService.assertAllowed(
            accountId,
            "APPLICATION_WITHDRAW_GLOBAL",
            "GLOBAL",
            5,
            10 * 60,
            "You have reached the withdrawal frequency limit. Please wait before retrying."
        );
        Application application = getStudentOwnedApplication(student.getStudentId(), applicationId);
        if (application.getStatus() != ApplicationStatus.PENDING) {
            return Result.failure(400, "Only pending applications can be withdrawn");
        }

        application.setStatus(ApplicationStatus.WITHDRAWN);
        recordWithdrawal(application, ApplicationWithdrawalReason.STUDENT_WITHDRAWN, LocalDateTime.now());
        applicationRepository.save(application);
        operationLogService.log(accountId, "APPLICATION_WITHDRAWN", String.valueOf(applicationId), "Withdrew project application", true, servletRequest);
        logFlowEvent(accountId, "APPLICATION_WITHDRAWN", application, application.getProject(), student.getName() + " withdrew the application", null, null);
        return Result.success("Application withdrawn", null);
    }

    @Transactional
    public Result<Void> withdrawAllPendingApplications(Long accountId, HttpServletRequest servletRequest) {
        Student student = getStudentByAccount(accountId);
        actionRateLimitService.assertAllowed(
            accountId,
            "APPLICATION_WITHDRAW_ALL",
            "GLOBAL",
            2,
            30 * 60,
            "Bulk withdrawal was triggered too many times. Please wait before trying again."
        );
        List<Application> applications = applicationRepository.findByStudentStudentId(student.getStudentId());
        applications.stream()
            .filter(application -> application.getStatus() == ApplicationStatus.PENDING)
            .forEach(application -> {
                application.setStatus(ApplicationStatus.WITHDRAWN);
                recordWithdrawal(application, ApplicationWithdrawalReason.STUDENT_WITHDRAWN, LocalDateTime.now());
                logFlowEvent(accountId, "APPLICATION_WITHDRAWN", application, application.getProject(), student.getName() + " withdrew the application", null, null);
            });
        applicationRepository.saveAll(applications);
        operationLogService.log(accountId, "APPLICATIONS_WITHDRAWN_ALL", student.getStudentId().toString(), "Withdrew all pending applications", true, servletRequest);
        return Result.success("All pending applications withdrawn", null);
    }

    @Transactional
    public Result<Void> respondInterview(Long accountId, Long applicationId, InterviewResponseRequest request) {
        Student student = getStudentByAccount(accountId);
        Application application = getStudentOwnedApplication(student.getStudentId(), applicationId);
        ApplicationInterview interview = findInterview(application);
        if (application.getStatus() != ApplicationStatus.PENDING || interview == null || interview.getInterviewSlots() == null || interview.getInterviewSlots().isEmpty()) {
            return Result.failure(400, "This application is not waiting for interview feedback");
        }

        if (Boolean.TRUE.equals(request.getAccepted())) {
            if (isBlank(request.getSelectedSlot()) || !interview.getInterviewSlots().contains(request.getSelectedSlot())) {
                return Result.failure(400, "You must choose one of the provided interview slots");
            }
            interview.setSelectedInterviewSlot(request.getSelectedSlot());
            interview.setInterviewAccepted(true);
            interview.setRespondedAt(LocalDateTime.now());
            logFlowEvent(accountId, "INTERVIEW_ACCEPTED", application, application.getProject(), student.getName() + " accepted the interview invitation", request.getSelectedSlot(), interview.getInterviewSlots());
        } else {
            interview.setSelectedInterviewSlot(null);
            interview.setInterviewAccepted(false);
            interview.setRespondedAt(LocalDateTime.now());
            logFlowEvent(accountId, "INTERVIEW_DECLINED", application, application.getProject(), student.getName() + " declined the interview invitation", null, interview.getInterviewSlots());
        }

        applicationInterviewRepository.save(interview);
        return Result.success("Interview response submitted", null);
    }

    @Transactional
    public Result<Void> decideOffer(Long accountId, Long applicationId, OfferDecisionRequest request) {
        Student student = getStudentByAccount(accountId);
        Application application = getStudentOwnedApplication(student.getStudentId(), applicationId);
        if (application.getStatus() != ApplicationStatus.PROVISIONAL_ACCEPTED) {
            return Result.failure(400, "This application does not currently have an offer");
        }

        if (Boolean.TRUE.equals(request.getAccepted())) {
            application.setStatus(ApplicationStatus.ACCEPTED);
            applicationRepository.save(application);
            recordOfferResponse(application);
            applicationMembershipSupportService.createOrUpdateMember(application);
            applicationMembershipSupportService.rejectOtherApplications(student.getStudentId(), application.getApplicationId());
            ApplicationInterview interview = findInterview(application);
            logFlowEvent(accountId, "OFFER_ACCEPTED", application, application.getProject(), student.getName() + " accepted the offer", selectedInterviewSlot(interview), interviewSlots(interview));
        } else {
            application.setStatus(ApplicationStatus.REJECTED);
            applicationRepository.save(application);
            recordOfferResponse(application);
            ApplicationInterview interview = findInterview(application);
            logFlowEvent(accountId, "OFFER_REJECTED", application, application.getProject(), student.getName() + " rejected the offer", selectedInterviewSlot(interview), interviewSlots(interview));
        }

        applicationMembershipSupportService.syncProjectMemberCount(application.getProject().getProjectCode());
        return Result.success("Offer decision recorded", null);
    }

    private Account getAccount(Long accountId) {
        return accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }

    private Account getStudentAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.STUDENT || account.getStudent() == null) {
            throw new IllegalArgumentException("Student account required");
        }
        return account;
    }

    private Student getStudentByAccount(Long accountId) {
        return getStudentAccount(accountId).getStudent();
    }

    private Application getStudentOwnedApplication(Long studentId, Long applicationId) {
        return applicationRepository.findByApplicationIdAndStudentStudentId(applicationId, studentId)
            .orElseThrow(() -> new IllegalArgumentException("Application not found"));
    }

    private StudentApplicationReadSnapshot buildStudentApplicationReadSnapshot(Long accountId) {
        Student student = getStudentByAccount(accountId);
        SystemPolicySettings settings = getSettings();
        List<Application> applications = sortApplicationsByRecency(applicationRepository.findByStudentStudentId(student.getStudentId()));
        expireOverdueOffers(applications);
        applications = sortApplicationsByRecency(applications);

        Map<String, Application> currentApplicationsByProjectCode = mapCurrentEffectiveApplicationsByProject(applications);
        List<ProjectMember> memberships = projectMemberRepository.findByStudentStudentId(student.getStudentId()).stream()
            .sorted(Comparator.comparing(ProjectMember::getJoinTime, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
        int occupiedApplicationCount = countOccupiedApplicationSlots(currentApplicationsByProjectCode.values());
        boolean hasAcceptedOffer = !memberships.isEmpty();
        boolean slided = !hasAcceptedOffer && !applications.isEmpty() && applications.stream().allMatch(this::isTerminalForStudent);
        boolean secondRoundMode = secondRoundPolicyService.isSecondRoundActive(settings, !hasAcceptedOffer);
        boolean secondRoundChanceUsed = applications.stream()
            .anyMatch(application -> application.getApplicationRound() == ApplicationRound.SECOND_ROUND);
        int applicationSlotLimit = hasAcceptedOffer ? 0 : secondRoundMode ? 1 : MAX_ACTIVE_APPLICATIONS;

        return new StudentApplicationReadSnapshot(
            student,
            settings,
            applications,
            currentApplicationsByProjectCode,
            memberships,
            hasAcceptedOffer,
            slided,
            secondRoundMode,
            secondRoundChanceUsed,
            occupiedApplicationCount,
            applicationSlotLimit
        );
    }

    private StudentDashboardResponse.StudentFlowSummary buildStudentFlowSummary(StudentApplicationReadSnapshot snapshot) {
        int remainingSlots = snapshot.hasAcceptedOffer()
            ? 0
            : snapshot.secondRoundMode()
                ? Math.max(0, 1 - (snapshot.secondRoundChanceUsed() ? 1 : 0))
                : Math.max(0, MAX_ACTIVE_APPLICATIONS - snapshot.occupiedApplicationCount());
        return StudentDashboardResponse.StudentFlowSummary.builder()
            .activeApplicationCount(snapshot.occupiedApplicationCount())
            .applicationSlotLimit(snapshot.applicationSlotLimit())
            .remainingSlots(remainingSlots)
            .hasAcceptedOffer(snapshot.hasAcceptedOffer())
            .slided(snapshot.slided())
            .secondRoundMode(snapshot.secondRoundMode())
            .phaseLabel(snapshot.secondRoundMode() ? "SECOND_ROUND" : "NORMAL")
            .build();
    }

    private StudentDashboardResponse.PolicySnapshot buildPolicySnapshot(SystemPolicySettings settings) {
        return StudentDashboardResponse.PolicySnapshot.builder()
            .secondRoundEnabled(Boolean.TRUE.equals(settings.getSecondRoundEnabled()))
            .blindRecruiting(Boolean.TRUE.equals(settings.getBlindRecruiting()))
            .recommendationPolicy(settings.getRecommendationPolicy())
            .secondRoundInitializedAt(settings.getSecondRoundInitializedAt())
            .build();
    }

    private StudentDashboardResponse.ApplicationCard toStudentApplicationCard(Application application) {
        ApplicationInterview interview = findInterview(application);
        ApplicationSubmission submission = findSubmission(application);
        ApplicationOffer offer = findOffer(application);
        return StudentDashboardResponse.ApplicationCard.builder()
            .applicationId(application.getApplicationId())
            .projectCode(application.getProject().getProjectCode())
            .projectTitle(application.getProject().getTitle())
            .teacherId(application.getTeacher().getTeacherId())
            .teacherName(application.getTeacher().getName())
            .phase(applicationPhaseResolver.resolve(application, interview))
            .status(application.getStatus())
            .selectedResumeUrl(selectedResumeUrl(submission))
            .selectedResumeLabel(selectedResumeLabel(submission))
            .coverLetter(coverLetter(submission))
            .groupLeaderRequest(groupLeaderRequest(submission))
            .assignedRole(requestedRole(submission))
            .interviewSlots(interviewSlots(interview))
            .selectedInterviewSlot(selectedInterviewSlot(interview))
            .interviewAccepted(interviewAccepted(interview))
            .interviewMode(interviewMode(interview))
            .interviewLocationOrLink(interviewLocationOrLink(interview))
            .secondRoundApplication(application.getApplicationRound() == ApplicationRound.SECOND_ROUND)
            .withdrawnDisplayType(resolveWithdrawnDisplayType(application))
            .exitRequestStatus(resolveExitRequestStatus(application))
            .offerExpireAt(offerExpireAt(offer))
            .applyTime(application.getApplyTime())
            .build();
    }

    private SystemPolicySettings getSettings() {
        return systemPolicySettingsRepository.findAll().stream()
            .findFirst()
            .orElseGet(() -> systemPolicySettingsRepository.save(SystemPolicySettings.builder().recommendationPolicy(RecommendationPolicy.DEFAULT).build()));
    }

    private void ensureStudentHasNoConfirmedOffer(Long studentId) {
        if (applicationRepository.existsByStudentStudentIdAndStatus(studentId, ApplicationStatus.ACCEPTED)) {
            throw new IllegalArgumentException("You have already accepted an offer");
        }
    }

    private Comparator<Application> applicationRecencyComparator() {
        return Comparator
            .comparing(Application::getApplyTime, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Application::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Application::getApplicationId, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private List<Application> sortApplicationsByRecency(Collection<Application> applications) {
        return applications.stream().sorted(applicationRecencyComparator()).toList();
    }

    private Map<String, Application> mapCurrentEffectiveApplicationsByProject(Collection<Application> applications) {
        return sortApplicationsByRecency(applications).stream()
            .filter(this::isCurrentEffectiveApplication)
            .collect(Collectors.toMap(
                application -> application.getProject().getProjectCode(),
                application -> application,
                (left, right) -> left,
                LinkedHashMap::new
            ));
    }

    private void expireOverdueOffers(List<Application> applications) {
        LocalDateTime now = LocalDateTime.now();
        List<Application> expiredApplications = applications.stream()
            .filter(application -> application.getStatus() == ApplicationStatus.PROVISIONAL_ACCEPTED)
            .filter(application -> {
                ApplicationOffer offer = findOffer(application);
                return offerExpireAt(offer) != null && offerExpireAt(offer).isBefore(now);
            })
            .toList();
        if (expiredApplications.isEmpty()) {
            return;
        }

        for (Application application : expiredApplications) {
            application.setStatus(ApplicationStatus.REJECTED);
        }
        applicationRepository.saveAll(expiredApplications);
        applicationOfferRepository.deleteAll(applicationOfferRepository.findAllById(expiredApplications.stream()
            .map(Application::getApplicationId)
            .toList()));
    }

    private int countOccupiedApplicationSlots(Collection<Application> applications) {
        return (int) applications.stream().filter(this::occupiesApplicationSlot).count();
    }

    private boolean occupiesApplicationSlot(Application application) {
        return application.getStatus() == ApplicationStatus.PENDING || application.getStatus() == ApplicationStatus.PROVISIONAL_ACCEPTED;
    }

    private boolean isCurrentEffectiveApplication(Application application) {
        return application.getStatus() != ApplicationStatus.WITHDRAWN;
    }

    private boolean isTerminalForStudent(Application application) {
        return List.of(ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN).contains(application.getStatus());
    }

    private String resolveWithdrawnDisplayType(Application application) {
        if (application == null || application.getStatus() != ApplicationStatus.WITHDRAWN) {
            return null;
        }
        return findWithdrawal(application)
            .map(ApplicationWithdrawal::getWithdrawnReason)
            .map(ApplicationWithdrawalReason::name)
            .orElse(ApplicationWithdrawalReason.STUDENT_WITHDRAWN.name());
    }

    private String resolveExitRequestStatus(Application application) {
        if (application == null || application.getStatus() != ApplicationStatus.ACCEPTED) {
            return "NONE";
        }
        boolean pending = projectMemberRepository.findByStudentStudentId(application.getStudent().getStudentId()).stream()
            .filter(member -> member.getProject().getProjectCode().equals(application.getProject().getProjectCode()))
            .anyMatch(member -> member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION);
        return pending ? "PENDING" : "NONE";
    }

    private int countWords(String value) {
        if (isBlank(value)) {
            return 0;
        }
        return value.trim().split("\\s+").length;
    }

    private boolean studentResumeMetadataContainsUrl(Student student, String selectedResumeUrl) {
        String normalizedUrl = normalizeNullableText(selectedResumeUrl);
        if (normalizedUrl == null) {
            return false;
        }
        return ResumeMetadataUtils.normalize(student.getResumeMetadata()).stream()
            .map(item -> item.get("url"))
            .anyMatch(url -> normalizedUrl.equals(url));
    }

    private String resolveResumeLabel(String requestedLabel, String selectedResumeUrl) {
        String normalizedLabel = normalizeNullableText(requestedLabel);
        if (normalizedLabel != null) {
            return normalizedLabel.length() > 100 ? normalizedLabel.substring(0, 100) : normalizedLabel;
        }
        String normalizedUrl = normalizeNullableText(selectedResumeUrl);
        if (normalizedUrl == null) {
            return null;
        }
        int slash = normalizedUrl.lastIndexOf('/');
        String fallback = slash >= 0 ? normalizedUrl.substring(slash + 1) : normalizedUrl;
        int query = fallback.indexOf('?');
        if (query >= 0) {
            fallback = fallback.substring(0, query);
        }
        int hash = fallback.indexOf('#');
        if (hash >= 0) {
            fallback = fallback.substring(0, hash);
        }
        return fallback.length() > 100 ? fallback.substring(0, 100) : fallback;
    }

    private Result<Void> validateQuestionAnswers(List<ProjectApplicationQuestion> questions, SubmitApplicationRequest request) {
        Set<Long> projectQuestionIds = questions.stream()
            .map(ProjectApplicationQuestion::getQuestionId)
            .collect(Collectors.toSet());
        Map<Long, String> answerByQuestionId = new HashMap<>();
        for (SubmitApplicationRequest.QuestionAnswerRequest answer : optionalQuestionAnswers(request)) {
            Long questionId = answer.questionId();
            if (questionId == null || !projectQuestionIds.contains(questionId)) {
                return Result.failure(400, "Additional question does not belong to this project.");
            }
            String answerText = normalizeNullableText(answer.answerText());
            if (answerText != null && answerText.length() > 1000) {
                return Result.failure(400, "Additional question answer must be at most 1000 characters.");
            }
            answerByQuestionId.put(questionId, answerText);
        }

        for (ProjectApplicationQuestion question : questions) {
            if (Boolean.TRUE.equals(question.getRequired())
                && normalizeNullableText(answerByQuestionId.get(question.getQuestionId())) == null) {
                return Result.failure(400, "Please answer all additional project questions.");
            }
        }
        return null;
    }

    private void saveQuestionAnswers(
        Application application,
        List<ProjectApplicationQuestion> questions,
        SubmitApplicationRequest request
    ) {
        Map<Long, String> answerByQuestionId = new HashMap<>();
        for (SubmitApplicationRequest.QuestionAnswerRequest answer : optionalQuestionAnswers(request)) {
            answerByQuestionId.put(answer.questionId(), normalizeNullableText(answer.answerText()));
        }

        List<ApplicationQuestionAnswer> rows = questions.stream()
            .map(question -> {
                String answerText = answerByQuestionId.get(question.getQuestionId());
                if (answerText == null) {
                    return null;
                }
                return ApplicationQuestionAnswer.builder()
                    .application(application)
                    .question(question)
                    .answerText(answerText)
                    .build();
            })
            .filter(row -> row != null)
            .toList();
        applicationQuestionAnswerRepository.saveAll(rows);
    }

    private void saveSubmissionSnapshot(Application application, SubmitApplicationRequest request) {
        boolean groupLeaderRequest = Boolean.TRUE.equals(request.getGroupLeaderRequest());
        applicationSubmissionRepository.save(ApplicationSubmission.builder()
            .application(application)
            .coverLetter(request.getMotivation().trim())
            .selectedResumeUrl(request.getSelectedResumeUrl().trim())
            .selectedResumeLabel(resolveResumeLabel(request.getSelectedResumeLabel(), request.getSelectedResumeUrl()))
            .groupLeaderRequest(groupLeaderRequest)
            .requestedRole(groupLeaderRequest ? ProjectMemberRole.GROUP_LEADER : ProjectMemberRole.MEMBER)
            .build());
    }

    private ApplicationSubmission findSubmission(Application application) {
        if (application == null || application.getApplicationId() == null) {
            return null;
        }
        return applicationSubmissionRepository.findById(application.getApplicationId()).orElse(null);
    }

    private ApplicationInterview findInterview(Application application) {
        if (application == null || application.getApplicationId() == null) {
            return null;
        }
        return applicationInterviewRepository.findById(application.getApplicationId()).orElse(null);
    }

    private ApplicationOffer findOffer(Application application) {
        if (application == null || application.getApplicationId() == null) {
            return null;
        }
        return applicationOfferRepository.findById(application.getApplicationId()).orElse(null);
    }

    private java.util.Optional<ApplicationWithdrawal> findWithdrawal(Application application) {
        if (application == null || application.getApplicationId() == null) {
            return java.util.Optional.empty();
        }
        return applicationWithdrawalRepository.findById(application.getApplicationId());
    }

    private void recordWithdrawal(
        Application application,
        ApplicationWithdrawalReason reason,
        LocalDateTime withdrawnAt
    ) {
        ApplicationWithdrawal withdrawal = findWithdrawal(application)
            .orElseGet(() -> ApplicationWithdrawal.builder().application(application).build());
        withdrawal.setWithdrawnAt(withdrawnAt);
        withdrawal.setWithdrawnReason(reason);
        applicationWithdrawalRepository.save(withdrawal);
    }

    private void recordOfferResponse(Application application) {
        ApplicationOffer offer = findOffer(application);
        if (offer == null) {
            return;
        }
        offer.setRespondedAt(LocalDateTime.now());
        applicationOfferRepository.save(offer);
    }

    private String selectedResumeUrl(ApplicationSubmission submission) {
        return submission == null ? null : submission.getSelectedResumeUrl();
    }

    private String selectedResumeLabel(ApplicationSubmission submission) {
        return submission == null ? null : submission.getSelectedResumeLabel();
    }

    private String coverLetter(ApplicationSubmission submission) {
        return submission == null ? null : submission.getCoverLetter();
    }

    private Boolean groupLeaderRequest(ApplicationSubmission submission) {
        return submission != null && Boolean.TRUE.equals(submission.getGroupLeaderRequest());
    }

    private ProjectMemberRole requestedRole(ApplicationSubmission submission) {
        return submission == null || submission.getRequestedRole() == null
            ? ProjectMemberRole.MEMBER
            : submission.getRequestedRole();
    }

    private List<String> interviewSlots(ApplicationInterview interview) {
        return interview == null ? null : interview.getInterviewSlots();
    }

    private String selectedInterviewSlot(ApplicationInterview interview) {
        return interview == null ? null : interview.getSelectedInterviewSlot();
    }

    private Boolean interviewAccepted(ApplicationInterview interview) {
        return interview == null ? null : interview.getInterviewAccepted();
    }

    private String interviewMode(ApplicationInterview interview) {
        return interview == null ? null : interview.getInterviewMode();
    }

    private String interviewLocationOrLink(ApplicationInterview interview) {
        return interview == null ? null : interview.getInterviewLocationOrLink();
    }

    private LocalDateTime offerExpireAt(ApplicationOffer offer) {
        return offer == null ? null : offer.getOfferExpireAt();
    }

    private List<SubmitApplicationRequest.QuestionAnswerRequest> optionalQuestionAnswers(SubmitApplicationRequest request) {
        return request.getQuestionAnswers() == null ? List.of() : request.getQuestionAnswers();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String normalizeNullableText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void logFlowEvent(
        Long actorAccountId,
        String actionType,
        Application application,
        Project project,
        String description,
        String selectedSlot,
        List<String> interviewSlots
    ) {
        Map<String, Object> metadata = new HashMap<>();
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
