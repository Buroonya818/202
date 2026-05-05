package com.cpt202.backend.module7.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.SubmitApplicationRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationQuestionAnswer;
import com.cpt202.backend.entity.ApplicationSubmission;
import com.cpt202.backend.entity.ApplicationWithdrawal;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectApplicationQuestion;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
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
import com.cpt202.backend.shared.service.ApplicationMembershipSupportService;
import com.cpt202.backend.shared.service.OperationLogService;
import com.cpt202.backend.util.ResumeMetadataUtils;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SecondRoundCollectionService {

    public record SecondRoundInitialization(
        List<Project> targetProjects,
        List<Account> unmatchedStudents,
        List<Account> targetTeachers,
        int closedOrdinaryApplicationCount,
        int expiredTerminationRequestCount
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
    private final ApplicationMembershipSupportService applicationMembershipSupportService;
    private final OperationLogService operationLogService;

    public SecondRoundCollectionService(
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
        ApplicationMembershipSupportService applicationMembershipSupportService,
        OperationLogService operationLogService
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
        this.applicationMembershipSupportService = applicationMembershipSupportService;
        this.operationLogService = operationLogService;
    }

    @Transactional
    public SecondRoundInitialization initializeSecondRound() {
        LocalDateTime now = LocalDateTime.now();
        List<Project> targetProjects = projectRepository.findAll().stream()
            .filter(project -> Boolean.TRUE.equals(project.getSecondRoundRequested()) && vacancyCount(project) > 0)
            .toList();

        List<ProjectMember> expiredTerminationRequests = projectMemberRepository.findByStatus(ProjectMemberStatus.PENDING_TERMINATION);
        for (ProjectMember member : expiredTerminationRequests) {
            member.setStatus(ProjectMemberStatus.ACTIVE);
            member.setTerminationReason(null);
            member.setTeacherFeedback("Exit request expired because second-round collection has opened.");
        }
        projectMemberRepository.saveAll(expiredTerminationRequests);

        List<Application> closedOrdinaryApplications = applicationRepository.findAll().stream()
            .filter(application -> application.getApplicationRound() != ApplicationRound.SECOND_ROUND)
            .filter(application -> Set.of(ApplicationStatus.PENDING, ApplicationStatus.PROVISIONAL_ACCEPTED).contains(application.getStatus()))
            .toList();
        for (Application application : closedOrdinaryApplications) {
            application.setStatus(ApplicationStatus.WITHDRAWN);
            recordWithdrawal(application, ApplicationWithdrawalReason.WITHDRAWN_BY_SECOND_ROUND_OPEN, now);
            applicationInterviewRepository.findById(application.getApplicationId())
                .ifPresent(applicationInterviewRepository::delete);
        }
        applicationRepository.saveAll(closedOrdinaryApplications);
        applicationOfferRepository.deleteAll(applicationOfferRepository.findAllById(closedOrdinaryApplications.stream()
            .map(Application::getApplicationId)
            .toList()));

        List<Account> unmatchedStudents = accountRepository.findAll().stream()
            .filter(account -> account.getIdentity() == AccountIdentity.STUDENT && Boolean.TRUE.equals(account.getIsActive()))
            .filter(account -> account.getStudent() != null)
            .filter(account -> projectMemberRepository.findByStudentStudentId(account.getStudent().getStudentId()).isEmpty())
            .toList();

        List<Account> targetTeachers = accountRepository.findAll().stream()
            .filter(account -> account.getIdentity() == AccountIdentity.TEACHER && Boolean.TRUE.equals(account.getIsActive()))
            .filter(account -> account.getTeacher() != null)
            .filter(account -> targetProjects.stream().anyMatch(project -> project.getTeacher() != null
                && project.getTeacher().getTeacherId().equals(account.getTeacher().getTeacherId())))
            .toList();

        SystemPolicySettings settings = getSettings();
        settings.setSecondRoundEnabled(true);
        settings.setSecondRoundInitializedAt(now);
        systemPolicySettingsRepository.save(settings);

        return new SecondRoundInitialization(
            targetProjects,
            unmatchedStudents,
            targetTeachers,
            closedOrdinaryApplications.size(),
            expiredTerminationRequests.size()
        );
    }

    @Transactional
    public Result<Void> requestSecondRound(Long accountId, String projectCode) {
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = projectRepository.findById(projectCode).orElseThrow(() -> new IllegalArgumentException("Project not found"));
        if (!Objects.equals(project.getTeacher().getTeacherId(), teacher.getTeacherId())) {
            return Result.failure(403, "You can only request second round for your own project");
        }
        if (!Boolean.TRUE.equals(getSettings().getSecondRoundEnabled())) {
            return Result.failure(400, "Admin must initialize second-round collection before this project can open");
        }
        if (vacancyCount(project) <= 0) {
            return Result.failure(400, "Only projects with vacancies can open second-round collection");
        }
        if (Boolean.TRUE.equals(project.getSecondRoundRequested())) {
            return Result.success("Second-round collection is already open for this project", null);
        }
        project.setSecondRoundRequested(true);
        project.setSecondRoundRequestedAt(LocalDateTime.now());
        projectRepository.save(project);
        return Result.success("Second-round collection opened for this project", null);
    }

    public boolean isSecondRoundActive(SystemPolicySettings settings, boolean eligibleStudent) {
        if (!Boolean.TRUE.equals(settings.getSecondRoundEnabled()) || !eligibleStudent) {
            return false;
        }
        LocalDateTime initializedAt = settings.getSecondRoundInitializedAt();
        return initializedAt != null && !initializedAt.isAfter(LocalDateTime.now());
    }

    public boolean isEligibleSecondRoundProject(Project project) {
        return Boolean.TRUE.equals(project.getSecondRoundRequested()) && vacancyCount(project) > 0;
    }

    public String validateStudentSecondRoundSubmission(Project project, List<Application> existingApplications) {
        if (!isEligibleSecondRoundProject(project)) {
            return "This project is not open for second-round selection";
        }
        if (existingApplications.stream().anyMatch(application -> application.getApplicationRound() == ApplicationRound.SECOND_ROUND)) {
            return "Students can only submit one second-round preference";
        }
        return null;
    }

    @Transactional
    public Result<Void> submitStudentSecondRoundApplication(
        Long actorAccountId,
        Student student,
        Project project,
        SubmitApplicationRequest request,
        List<Application> existingApplications
    ) {
        String validationMessage = validateStudentSecondRoundSubmission(project, existingApplications);
        if (validationMessage != null) {
            return Result.failure(400, validationMessage);
        }
        if (!studentResumeMetadataContainsUrl(student, request.getSelectedResumeUrl())) {
            return Result.failure(400, "You must choose one of your existing resume metadata items");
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
            .applicationRound(ApplicationRound.SECOND_ROUND)
            .build();
        application = applicationRepository.save(application);
        saveSubmissionSnapshot(application, request);
        saveQuestionAnswers(application, projectQuestions, request);
        logFlowEvent(actorAccountId, "APPLICATION_SUBMITTED", application, project, student.getName() + " submitted a second-round application");
        return Result.success("Application submitted", null);
    }

    public void acceptSecondRoundApplication(Application application) {
        application.setStatus(ApplicationStatus.ACCEPTED);
        applicationRepository.save(application);
        applicationOfferRepository.findById(application.getApplicationId())
            .ifPresent(applicationOfferRepository::delete);
        applicationMembershipSupportService.acceptApplicationIntoMembership(application);
    }

    public int vacancyCount(Project project) {
        return Math.max(0, (project.getCapacity() == null ? 0 : project.getCapacity()) - (project.getCurrentMembers() == null ? 0 : project.getCurrentMembers()));
    }

    private Teacher getTeacherByAccount(Long accountId) {
        Account account = accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
        if (account.getIdentity() != AccountIdentity.TEACHER || account.getTeacher() == null) {
            throw new IllegalArgumentException("Teacher account required");
        }
        return account.getTeacher();
    }

    private SystemPolicySettings getSettings() {
        return systemPolicySettingsRepository.findAll().stream()
            .findFirst()
            .orElseGet(() -> systemPolicySettingsRepository.save(SystemPolicySettings.builder().recommendationPolicy(RecommendationPolicy.DEFAULT).build()));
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

    private boolean studentResumeMetadataContainsUrl(Student student, String selectedResumeUrl) {
        String normalizedUrl = normalizeNullableText(selectedResumeUrl);
        if (normalizedUrl == null) {
            return false;
        }
        return ResumeMetadataUtils.normalize(student.getResumeMetadata()).stream()
            .map(item -> item.get("url"))
            .anyMatch(url -> normalizedUrl.equals(url));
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

    private List<SubmitApplicationRequest.QuestionAnswerRequest> optionalQuestionAnswers(SubmitApplicationRequest request) {
        return request.getQuestionAnswers() == null ? List.of() : request.getQuestionAnswers();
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
        String description
    ) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("applicationId", application.getApplicationId());
        metadata.put("projectCode", project.getProjectCode());
        metadata.put("projectTitle", project.getTitle());
        metadata.put("teacherId", application.getTeacher().getTeacherId());
        metadata.put("teacherName", application.getTeacher().getName());
        metadata.put("studentId", application.getStudent().getStudentId());
        metadata.put("studentName", application.getStudent().getName());
        metadata.put("selectedSlot", null);
        metadata.put("interviewSlots", null);
        operationLogService.log(actorAccountId, actionType, String.valueOf(application.getApplicationId()), description, true, null, metadata);
    }
}
