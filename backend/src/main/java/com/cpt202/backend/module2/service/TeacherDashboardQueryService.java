package com.cpt202.backend.module2.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.TeacherDashboardResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationInterview;
import com.cpt202.backend.entity.ApplicationOffer;
import com.cpt202.backend.entity.ApplicationQuestionAnswer;
import com.cpt202.backend.entity.ApplicationSubmission;
import com.cpt202.backend.entity.ApplicationWithdrawal;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ApplicationWithdrawalReason;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationInterviewRepository;
import com.cpt202.backend.repository.ApplicationOfferRepository;
import com.cpt202.backend.repository.ApplicationQuestionAnswerRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ApplicationSubmissionRepository;
import com.cpt202.backend.repository.ApplicationWithdrawalRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.cpt202.backend.shared.service.ApplicationPhaseResolver;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeacherDashboardQueryService {

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationInterviewRepository applicationInterviewRepository;
    private final ApplicationOfferRepository applicationOfferRepository;
    private final ApplicationSubmissionRepository applicationSubmissionRepository;
    private final ApplicationWithdrawalRepository applicationWithdrawalRepository;
    private final ApplicationQuestionAnswerRepository applicationQuestionAnswerRepository;
    private final SystemPolicySettingsRepository systemPolicySettingsRepository;
    private final ApplicationPhaseResolver applicationPhaseResolver;

    public TeacherDashboardQueryService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ApplicationRepository applicationRepository,
        ApplicationInterviewRepository applicationInterviewRepository,
        ApplicationOfferRepository applicationOfferRepository,
        ApplicationSubmissionRepository applicationSubmissionRepository,
        ApplicationWithdrawalRepository applicationWithdrawalRepository,
        ApplicationQuestionAnswerRepository applicationQuestionAnswerRepository,
        SystemPolicySettingsRepository systemPolicySettingsRepository,
        ApplicationPhaseResolver applicationPhaseResolver
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.applicationRepository = applicationRepository;
        this.applicationInterviewRepository = applicationInterviewRepository;
        this.applicationOfferRepository = applicationOfferRepository;
        this.applicationSubmissionRepository = applicationSubmissionRepository;
        this.applicationWithdrawalRepository = applicationWithdrawalRepository;
        this.applicationQuestionAnswerRepository = applicationQuestionAnswerRepository;
        this.systemPolicySettingsRepository = systemPolicySettingsRepository;
        this.applicationPhaseResolver = applicationPhaseResolver;
    }

    @Transactional
    public Result<TeacherDashboardResponse> getTeacherDashboard(
        Long accountId,
        String projectCode,
        String department,
        String major,
        String grade
    ) {
        Account account = getTeacherAccount(accountId);
        Teacher teacher = account.getTeacher();

        SystemPolicySettings settings = getSettings();
        List<Project> projects = projectRepository.findByTeacherTeacherId(teacher.getTeacherId())
            .stream()
            .filter(p -> p.getStatus() != ProjectStatus.COMPLETED && p.getStatus() != ProjectStatus.ARCHIVED)
            .sorted(Comparator.comparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
        Set<String> ownedProjectCodes = projects.stream().map(Project::getProjectCode).collect(Collectors.toSet());

        List<Application> allVisibleApplications = applicationRepository.findByTeacherTeacherId(teacher.getTeacherId())
            .stream()
            .filter(this::isTeacherVisibleApplication)
            .filter(application -> ownedProjectCodes.contains(application.getProject().getProjectCode()))
            .filter(application -> isBlank(projectCode) || application.getProject().getProjectCode().equalsIgnoreCase(projectCode))
            .filter(application -> Boolean.TRUE.equals(settings.getBlindRecruiting()) || isBlank(department) || containsIgnoreCase(application.getStudent().getDepartment(), department))
            .filter(application -> Boolean.TRUE.equals(settings.getBlindRecruiting()) || isBlank(major) || containsIgnoreCase(application.getStudent().getMajor(), major))
            .filter(application -> Boolean.TRUE.equals(settings.getBlindRecruiting()) || isBlank(grade) || application.getStudent().getGrade().name().equalsIgnoreCase(grade))
            .sorted(applicationRecencyComparator())
            .toList();
        expireOverdueOffers(allVisibleApplications);
        List<Application> processingApplications = allVisibleApplications.stream()
            .filter(this::isTeacherProcessingListVisible)
            .toList();

        TeacherDashboardResponse response = TeacherDashboardResponse.builder()
            .teacher(
                TeacherDashboardResponse.TeacherSummary.builder()
                    .teacherId(teacher.getTeacherId())
                    .name(teacher.getName())
                    .department(teacher.getDepartment())
                    .email(account.getEmail())
                    .phone(account.getPhone())
                    .avatarUrl(teacher.getAvatarUrl())
                    .profileSummary(teacher.getProfileSummary())
                    .build()
            )
            .summary(
                TeacherDashboardResponse.TeacherFlowSummary.builder()
                    .totalApplications(processingApplications.size())
                    .totalOffers((int) allVisibleApplications.stream().filter(this::isActiveOffer).count())
                    .totalAccepted((int) allVisibleApplications.stream().filter(application -> application.getStatus() == ApplicationStatus.ACCEPTED).count())
                    .build()
            )
            .policy(
                TeacherDashboardResponse.PolicySnapshot.builder()
                    .blindRecruiting(Boolean.TRUE.equals(settings.getBlindRecruiting()))
                    .secondRoundEnabled(Boolean.TRUE.equals(settings.getSecondRoundEnabled()))
                    .recommendationPolicy(settings.getRecommendationPolicy())
                    .secondRoundInitializedAt(settings.getSecondRoundInitializedAt())
                    .build()
            )
            .departments(Boolean.TRUE.equals(settings.getBlindRecruiting()) ? List.of() : processingApplications.stream().map(application -> application.getStudent().getDepartment()).filter(Objects::nonNull).distinct().sorted().toList())
            .majors(Boolean.TRUE.equals(settings.getBlindRecruiting()) ? List.of() : processingApplications.stream().map(application -> application.getStudent().getMajor()).filter(Objects::nonNull).distinct().sorted().toList())
            .grades(Boolean.TRUE.equals(settings.getBlindRecruiting()) ? List.of() : processingApplications.stream().map(application -> application.getStudent().getGrade().name()).distinct().sorted().toList())
            .projects(projects.stream().map(this::toTeacherProjectCard).toList())
            .applications(allVisibleApplications.stream().map(application -> toTeacherApplicationCard(application, Boolean.TRUE.equals(settings.getBlindRecruiting()))).toList())
            .build();

        return Result.success("Teacher dashboard fetched", response);
    }

    private Comparator<Application> applicationRecencyComparator() {
        return Comparator
            .comparing(Application::getApplyTime, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Application::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Application::getApplicationId, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private TeacherDashboardResponse.ProjectCard toTeacherProjectCard(Project project) {
        List<Application> applications = applicationRepository.findByProjectProjectCode(project.getProjectCode()).stream()
            .filter(this::isTeacherVisibleApplication)
            .toList();
        return TeacherDashboardResponse.ProjectCard.builder()
            .projectCode(project.getProjectCode())
            .title(project.getTitle())
            .capacity(project.getCapacity())
            .currentMembers(project.getCurrentMembers())
            .secondRoundRequested(Boolean.TRUE.equals(project.getSecondRoundRequested()))
            .secondRoundRequestedAt(project.getSecondRoundRequestedAt())
            .offerLimit(calculateOfferLimit(project.getCapacity()))
            .activeOfferCount((int) applications.stream().filter(this::isActiveOffer).count())
            .build();
    }

    private TeacherDashboardResponse.ApplicationCard toTeacherApplicationCard(Application application, boolean blindRecruiting) {
        ApplicationInterview interview = findInterview(application);
        ApplicationOffer offer = findOffer(application);
        ApplicationSubmission submission = findSubmission(application);
        String name = blindRecruiting ? "Anonymous Candidate" : application.getStudent().getName();
        String department = blindRecruiting ? null : application.getStudent().getDepartment();
        String major = blindRecruiting ? null : application.getStudent().getMajor();
        var grade = blindRecruiting ? null : application.getStudent().getGrade();
        String profileSummary = blindRecruiting
            ? "Blind recruiting is active. Review the selected resume and motivation first."
            : application.getStudent().getProfileSummary();
        return TeacherDashboardResponse.ApplicationCard.builder()
            .applicationId(application.getApplicationId())
            .projectCode(application.getProject().getProjectCode())
            .projectTitle(application.getProject().getTitle())
            .phase(applicationPhaseResolver.resolve(application, interview))
            .status(application.getStatus())
            .visibleInProcessingList(isTeacherProcessingListVisible(application))
            .assignedRole(requestedRole(submission))
            .offerExpireAt(offerExpireAt(offer))
            .applyTime(application.getApplyTime())
            .selectedResumeUrl(selectedResumeUrl(submission))
            .selectedResumeLabel(selectedResumeLabel(submission))
            .coverLetter(coverLetter(submission))
            .interviewSlots(interviewSlots(interview))
            .selectedInterviewSlot(selectedInterviewSlot(interview))
            .interviewAccepted(interviewAccepted(interview))
            .interviewMode(interviewMode(interview))
            .interviewLocationOrLink(interviewLocationOrLink(interview))
            .secondRoundApplication(application.getApplicationRound() == ApplicationRound.SECOND_ROUND)
            .withdrawnDisplayType(resolveWithdrawnDisplayType(application))
            .additionalQuestionAnswers(toAdditionalQuestionAnswers(application))
            .student(
                TeacherDashboardResponse.StudentCard.builder()
                    .studentId(application.getStudent().getStudentId())
                    .name(name)
                    .department(department)
                    .major(major)
                    .grade(grade)
                    .skills(application.getStudent().getSkills())
                    .profileSummary(profileSummary)
                    .build()
            )
            .build();
    }

    private List<TeacherDashboardResponse.ApplicationQuestionAnswerCard> toAdditionalQuestionAnswers(Application application) {
        return applicationQuestionAnswerRepository
            .findByApplicationApplicationIdOrderByQuestionSortOrderAsc(application.getApplicationId())
            .stream()
            .map(this::toAdditionalQuestionAnswerCard)
            .toList();
    }

    private TeacherDashboardResponse.ApplicationQuestionAnswerCard toAdditionalQuestionAnswerCard(ApplicationQuestionAnswer answer) {
        return new TeacherDashboardResponse.ApplicationQuestionAnswerCard(
            answer.getQuestion().getQuestionId(),
            answer.getQuestion().getQuestionText(),
            answer.getAnswerText()
        );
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

    private boolean isActiveOffer(Application application) {
        return application.getStatus() == ApplicationStatus.PROVISIONAL_ACCEPTED || application.getStatus() == ApplicationStatus.ACCEPTED;
    }

    private boolean isTeacherVisibleApplication(Application application) {
        return isCurrentEffectiveApplication(application);
    }

    private boolean isTeacherProcessingListVisible(Application application) {
        return application != null && application.getStatus() == ApplicationStatus.PENDING;
    }

    private boolean isCurrentEffectiveApplication(Application application) {
        return application.getStatus() != ApplicationStatus.WITHDRAWN;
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

    private ApplicationSubmission findSubmission(Application application) {
        if (application == null || application.getApplicationId() == null) {
            return null;
        }
        return applicationSubmissionRepository.findById(application.getApplicationId()).orElse(null);
    }

    private java.util.Optional<ApplicationWithdrawal> findWithdrawal(Application application) {
        if (application == null || application.getApplicationId() == null) {
            return java.util.Optional.empty();
        }
        return applicationWithdrawalRepository.findById(application.getApplicationId());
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

    private String selectedResumeUrl(ApplicationSubmission submission) {
        return submission == null ? null : submission.getSelectedResumeUrl();
    }

    private String selectedResumeLabel(ApplicationSubmission submission) {
        return submission == null ? null : submission.getSelectedResumeLabel();
    }

    private String coverLetter(ApplicationSubmission submission) {
        return submission == null ? null : submission.getCoverLetter();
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

    private int calculateOfferLimit(Integer capacity) {
        return (int) Math.floor((capacity == null ? 0 : capacity) * 1.2d);
    }

    private String normalizeNullableText(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private boolean containsIgnoreCase(String source, String needle) {
        if (isBlank(needle)) {
            return true;
        }
        return source != null && source.toLowerCase(Locale.ROOT).contains(needle.toLowerCase(Locale.ROOT));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private Account getAccount(Long accountId) {
        return accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }

    private Teacher getTeacherByAccount(Long accountId) {
        return getTeacherAccount(accountId).getTeacher();
    }

    private Account getTeacherAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.TEACHER || account.getTeacher() == null) {
            throw new IllegalArgumentException("Teacher account required");
        }
        return account;
    }

    private SystemPolicySettings getSettings() {
        return systemPolicySettingsRepository.findAll().stream().findFirst().orElseGet(() -> systemPolicySettingsRepository.save(SystemPolicySettings.builder().recommendationPolicy(RecommendationPolicy.DEFAULT).build()));
    }
}
