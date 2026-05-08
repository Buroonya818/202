package com.cpt202.backend.module3.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentDashboardResponse;
import com.cpt202.backend.dto.flow.StudentProjectsResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationInterview;
import com.cpt202.backend.entity.ApplicationOffer;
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
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationInterviewRepository;
import com.cpt202.backend.repository.ApplicationOfferRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ApplicationSubmissionRepository;
import com.cpt202.backend.repository.ApplicationWithdrawalRepository;
import com.cpt202.backend.repository.FavoriteProjectRepository;
import com.cpt202.backend.repository.ProjectApplicationQuestionRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.cpt202.backend.shared.service.ApplicationPhaseResolver;
import com.cpt202.backend.shared.service.SecondRoundPolicyService;
import com.cpt202.backend.util.ResumeMetadataUtils;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BrowseProjectsQuerySupport {

    private static final int MAX_ACTIVE_APPLICATIONS = 5;

    private record StudentHallSnapshot(
        Account account,
        Student student,
        SystemPolicySettings settings,
        List<Application> applications,
        Map<String, Application> currentApplicationsByProjectCode,
        List<ProjectMember> memberships,
        Set<String> joinedProjectCodes,
        Set<String> favoriteProjectCodes,
        boolean hasAcceptedOffer,
        boolean slided,
        boolean secondRoundMode,
        boolean secondRoundChanceUsed,
        int occupiedApplicationCount,
        int applicationSlotLimit
    ) {}

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ProjectApplicationQuestionRepository projectApplicationQuestionRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationInterviewRepository applicationInterviewRepository;
    private final ApplicationOfferRepository applicationOfferRepository;
    private final ApplicationSubmissionRepository applicationSubmissionRepository;
    private final ApplicationWithdrawalRepository applicationWithdrawalRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final FavoriteProjectRepository favoriteProjectRepository;
    private final SystemPolicySettingsRepository systemPolicySettingsRepository;
    private final SecondRoundPolicyService secondRoundPolicyService;
    private final ApplicationPhaseResolver applicationPhaseResolver;

    public BrowseProjectsQuerySupport(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ProjectApplicationQuestionRepository projectApplicationQuestionRepository,
        ApplicationRepository applicationRepository,
        ApplicationInterviewRepository applicationInterviewRepository,
        ApplicationOfferRepository applicationOfferRepository,
        ApplicationSubmissionRepository applicationSubmissionRepository,
        ApplicationWithdrawalRepository applicationWithdrawalRepository,
        ProjectMemberRepository projectMemberRepository,
        FavoriteProjectRepository favoriteProjectRepository,
        SystemPolicySettingsRepository systemPolicySettingsRepository,
        SecondRoundPolicyService secondRoundPolicyService,
        ApplicationPhaseResolver applicationPhaseResolver
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.projectApplicationQuestionRepository = projectApplicationQuestionRepository;
        this.applicationRepository = applicationRepository;
        this.applicationInterviewRepository = applicationInterviewRepository;
        this.applicationOfferRepository = applicationOfferRepository;
        this.applicationSubmissionRepository = applicationSubmissionRepository;
        this.applicationWithdrawalRepository = applicationWithdrawalRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.favoriteProjectRepository = favoriteProjectRepository;
        this.systemPolicySettingsRepository = systemPolicySettingsRepository;
        this.secondRoundPolicyService = secondRoundPolicyService;
        this.applicationPhaseResolver = applicationPhaseResolver;
    }

    @Transactional
    public Result<StudentProjectsResponse> getStudentProjects(
        Long accountId,
        String keyword,
        String department,
        String tag,
        String teacherName,
        Integer quota
    ) {
        StudentHallSnapshot snapshot = buildStudentHallSnapshot(accountId);
        List<Project> allProjects = loadVisibleStudentProjects(snapshot);
        List<Project> filteredProjects = filterProjects(
            allProjects,
            keyword,
            department,
            tag,
            teacherName,
            quota,
            false,
            snapshot.favoriteProjectCodes()
        );
        return Result.success("Student projects fetched", buildStudentProjectsResponse(snapshot, allProjects, filteredProjects));
    }

    @Transactional
    public Result<StudentProjectsResponse> getStudentFavoriteProjects(
        Long accountId,
        String keyword,
        String department,
        String tag,
        String teacherName,
        Integer quota
    ) {
        StudentHallSnapshot snapshot = buildStudentHallSnapshot(accountId);
        List<Project> allProjects = loadVisibleStudentProjects(snapshot);
        List<Project> filteredProjects = filterProjects(
            allProjects,
            keyword,
            department,
            tag,
            teacherName,
            quota,
            true,
            snapshot.favoriteProjectCodes()
        );
        return Result.success("Student favorite projects fetched", buildStudentProjectsResponse(snapshot, allProjects, filteredProjects));
    }

    @Transactional(readOnly = true)
    public Result<StudentProjectsResponse> getTeacherBrowseProjects(
        Long accountId,
        String keyword,
        String department,
        String tag,
        String teacherName,
        Integer quota
    ) {
        getTeacherByAccount(accountId);
        SystemPolicySettings settings = getSettings();
        List<Project> allProjects = projectRepository.findAll().stream()
            .filter(project -> project.getStatus() == ProjectStatus.AVAILABLE)
            .sorted(defaultProjectComparator())
            .toList();
        List<Project> filteredProjects = filterProjects(allProjects, keyword, department, tag, teacherName, quota, false, Set.of());

        StudentProjectsResponse response = StudentProjectsResponse.builder()
            .student(null)
            .summary(null)
            .policy(buildPolicySnapshot(settings))
            .departments(collectDepartments(allProjects))
            .tags(collectTags(allProjects))
            .teacherNames(collectTeacherNames(allProjects))
            .projects(buildProjectCards(filteredProjects, Map.of(), Set.of(), Set.of()))
            .build();
        return Result.success("Teacher browse projects fetched", response);
    }

    private StudentProjectsResponse buildStudentProjectsResponse(
        StudentHallSnapshot snapshot,
        List<Project> allProjects,
        List<Project> filteredProjects
    ) {
        Map<String, List<ProjectApplicationQuestion>> questionsByProjectCode = loadApplicationQuestionsByProjectCode(filteredProjects);
        return StudentProjectsResponse.builder()
            .student(buildStudentSummary(snapshot))
            .summary(buildStudentFlowSummary(snapshot))
            .policy(buildPolicySnapshot(snapshot.settings()))
            .departments(collectDepartments(allProjects))
            .tags(collectTags(allProjects))
            .teacherNames(collectTeacherNames(allProjects))
            .projects(filteredProjects.stream()
                .map(project -> toProjectCard(
                    project,
                    snapshot.currentApplicationsByProjectCode().get(project.getProjectCode()),
                    snapshot.joinedProjectCodes().contains(project.getProjectCode()),
                    snapshot.favoriteProjectCodes().contains(project.getProjectCode()),
                    questionsByProjectCode.getOrDefault(project.getProjectCode(), List.of())
                ))
                .toList())
            .build();
    }

    private StudentHallSnapshot buildStudentHallSnapshot(Long accountId) {
        Account account = getStudentAccount(accountId);
        Student student = account.getStudent();
        SystemPolicySettings settings = getSettings();
        List<Application> applications = sortApplicationsByRecency(applicationRepository.findByStudentStudentId(student.getStudentId()));
        expireOverdueOffers(applications);
        applications = sortApplicationsByRecency(applications);

        Map<String, Application> currentApplicationsByProjectCode = mapCurrentEffectiveApplicationsByProject(applications);
        List<ProjectMember> memberships = projectMemberRepository.findByStudentStudentId(student.getStudentId()).stream()
            .sorted(Comparator.comparing(ProjectMember::getJoinTime, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
        Set<String> joinedProjectCodes = memberships.stream()
            .map(member -> member.getProject().getProjectCode())
            .collect(Collectors.toSet());
        Set<String> favoriteProjectCodes = favoriteProjectRepository.findByAccountAccountId(accountId).stream()
            .map(favorite -> favorite.getProject().getProjectCode())
            .collect(Collectors.toSet());

        int occupiedApplicationCount = countOccupiedApplicationSlots(currentApplicationsByProjectCode.values());
        boolean hasAcceptedOffer = !memberships.isEmpty();
        boolean slided = !hasAcceptedOffer && !applications.isEmpty() && applications.stream().allMatch(this::isTerminalForStudent);
        boolean secondRoundMode = secondRoundPolicyService.isSecondRoundActive(settings, !hasAcceptedOffer);
        boolean secondRoundChanceUsed = applications.stream()
            .anyMatch(application -> application.getApplicationRound() == ApplicationRound.SECOND_ROUND);
        int applicationSlotLimit = hasAcceptedOffer ? 0 : secondRoundMode ? 1 : MAX_ACTIVE_APPLICATIONS;

        return new StudentHallSnapshot(
            account,
            student,
            settings,
            applications,
            currentApplicationsByProjectCode,
            memberships,
            joinedProjectCodes,
            favoriteProjectCodes,
            hasAcceptedOffer,
            slided,
            secondRoundMode,
            secondRoundChanceUsed,
            occupiedApplicationCount,
            applicationSlotLimit
        );
    }

    private List<Project> loadVisibleStudentProjects(StudentHallSnapshot snapshot) {
        return projectRepository.findAll().stream()
            .filter(project -> project.getStatus() == ProjectStatus.AVAILABLE)
            .filter(project -> !Boolean.TRUE.equals(snapshot.settings().getSecondRoundEnabled())
                || secondRoundPolicyService.isEligibleSecondRoundProject(project))
            .sorted(studentProjectComparator(snapshot.student(), snapshot.settings().getRecommendationPolicy()))
            .toList();
    }

    private StudentDashboardResponse.StudentSummary buildStudentSummary(StudentHallSnapshot snapshot) {
        Student student = snapshot.student();
        Account account = snapshot.account();
        return StudentDashboardResponse.StudentSummary.builder()
            .studentId(student.getStudentId())
            .name(student.getName())
            .department(student.getDepartment())
            .major(student.getMajor())
            .grade(student.getGrade())
            .studentNo(student.getStudentNo())
            .contactAddress(student.getContactAddress())
            .skills(student.getSkills())
            .resumeMetadata(ResumeMetadataUtils.normalize(student.getResumeMetadata()))
            .avatarUrl(student.getAvatarUrl())
            .profileSummary(student.getProfileSummary())
            .email(account.getEmail())
            .phone(account.getPhone())
            .build();
    }

    private StudentDashboardResponse.StudentFlowSummary buildStudentFlowSummary(StudentHallSnapshot snapshot) {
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

    private List<Project> filterProjects(
        List<Project> allProjects,
        String keyword,
        String department,
        String tag,
        String teacherName,
        Integer quota,
        boolean favoritedOnly,
        Set<String> favoriteProjectCodes
    ) {
        return allProjects.stream()
            .filter(project -> !favoritedOnly || favoriteProjectCodes.contains(project.getProjectCode()))
            .filter(project -> matchesKeyword(project, keyword))
            .filter(project -> isBlank(department) || containsIgnoreCase(project.getTeacher().getDepartment(), department))
            .filter(project -> isBlank(tag) || containsIgnoreCase(joinText(project.getTags()), tag))
            .filter(project -> isBlank(teacherName) || containsIgnoreCase(project.getTeacher().getName(), teacherName))
            .filter(project -> quota == null || Objects.equals(project.getCapacity(), quota))
            .toList();
    }

    private List<StudentDashboardResponse.ProjectCard> buildProjectCards(
        List<Project> projects,
        Map<String, Application> applicationByProjectCode,
        Set<String> joinedProjectCodes,
        Set<String> favoriteProjectCodes
    ) {
        Map<String, List<ProjectApplicationQuestion>> questionsByProjectCode = loadApplicationQuestionsByProjectCode(projects);
        return projects.stream()
            .map(project -> toProjectCard(
                project,
                applicationByProjectCode.get(project.getProjectCode()),
                joinedProjectCodes.contains(project.getProjectCode()),
                favoriteProjectCodes.contains(project.getProjectCode()),
                questionsByProjectCode.getOrDefault(project.getProjectCode(), List.of())
            ))
            .toList();
    }

    private Map<String, List<ProjectApplicationQuestion>> loadApplicationQuestionsByProjectCode(List<Project> projects) {
        List<String> projectCodes = projects.stream()
            .map(Project::getProjectCode)
            .toList();
        if (projectCodes.isEmpty()) {
            return Map.of();
        }
        return projectApplicationQuestionRepository
            .findByProjectProjectCodeInOrderByProjectProjectCodeAscSortOrderAsc(projectCodes)
            .stream()
            .collect(Collectors.groupingBy(
                question -> question.getProject().getProjectCode(),
                LinkedHashMap::new,
                Collectors.toList()
            ));
    }

    private StudentDashboardResponse.ProjectCard toProjectCard(
        Project project,
        Application application,
        boolean joined,
        boolean favorited,
        List<ProjectApplicationQuestion> applicationQuestions
    ) {
        boolean contactVisible = canStudentSeeTeacherContact(project.getTeacher(), joined);
        Account teacherAccount = contactVisible ? findTeacherAccount(project.getTeacher()) : null;
        return StudentDashboardResponse.ProjectCard.builder()
            .projectCode(project.getProjectCode())
            .title(project.getTitle())
            .description(project.getDescription())
            .capacity(project.getCapacity())
            .currentMembers(project.getCurrentMembers())
            .raPositions(project.getRaPositions())
            .createdAt(project.getCreatedAt())
            .requiredSkills(project.getRequiredSkills())
            .tags(project.getTags())
            .favorited(favorited)
            .secondRoundProject(Boolean.TRUE.equals(project.getSecondRoundRequested()))
            .applicationQuestions(applicationQuestions.stream()
                .map(question -> new StudentDashboardResponse.ApplicationQuestionCard(
                    question.getQuestionId(),
                    question.getQuestionText(),
                    question.getRequired(),
                    question.getSortOrder()
                ))
                .toList())
            .teacher(
                StudentDashboardResponse.TeacherCard.builder()
                    .teacherId(project.getTeacher().getTeacherId())
                    .name(project.getTeacher().getName())
                    .department(project.getTeacher().getDepartment())
                    .profileSummary(project.getTeacher().getProfileSummary())
                    .avatarUrl(project.getTeacher().getAvatarUrl())
                    .email(contactVisible ? contactEmail(teacherAccount) : "Hidden until formal acceptance")
                    .phone(contactVisible ? contactPhone(teacherAccount) : "Hidden until formal acceptance")
                    .contactVisible(contactVisible)
                    .build()
            )
            .application(application == null ? null : toApplicationCard(application))
            .build();
    }

    private StudentDashboardResponse.ApplicationCard toApplicationCard(Application application) {
        ApplicationInterview interview = findInterview(application);
        ApplicationOffer offer = findOffer(application);
        ApplicationSubmission submission = findSubmission(application);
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

    private List<String> collectDepartments(List<Project> projects) {
        return projects.stream()
            .map(project -> project.getTeacher().getDepartment())
            .filter(Objects::nonNull)
            .distinct()
            .sorted()
            .toList();
    }

    private List<String> collectTags(List<Project> projects) {
        return projects.stream()
            .map(Project::getTags)
            .filter(Objects::nonNull)
            .flatMap(Collection::stream)
            .distinct()
            .sorted()
            .toList();
    }

    private List<String> collectTeacherNames(List<Project> projects) {
        return projects.stream()
            .map(project -> project.getTeacher().getName())
            .filter(Objects::nonNull)
            .distinct()
            .sorted()
            .toList();
    }

    private Comparator<Project> studentProjectComparator(Student student, RecommendationPolicy policy) {
        Comparator<Project> defaultComparator = defaultProjectComparator();
        if (policy == RecommendationPolicy.INTERDISCIPLINARY_HORIZON_BROADENING) {
            String studentDept = student.getDepartment() == null ? "" : student.getDepartment();
            return Comparator
                .comparingInt((Project p) -> {
                    String td = (p.getTeacher() == null || p.getTeacher().getDepartment() == null)
                        ? "" : p.getTeacher().getDepartment();
                    return studentDept.equalsIgnoreCase(td) ? 1 : 0;
                })
                .thenComparing(defaultComparator);
        }
        if (policy == RecommendationPolicy.TECHNICAL_DEEP_DIVE) {
            return Comparator
                .comparingInt((Project project) -> overlappingSkillCount(student, project))
                .reversed()
                .thenComparing(Comparator.comparingInt(secondRoundPolicyService::vacancyCount).reversed())
                .thenComparing(defaultComparator);
        }
        return defaultComparator;
    }

    private Comparator<Project> defaultProjectComparator() {
        return Comparator
            .comparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Project::getProjectCode, Comparator.nullsLast(String::compareTo));
    }

    private int overlappingSkillCount(Student student, Project project) {
        Set<String> studentSkills = optionalStringList(student.getSkills()).stream()
            .map(value -> value.toLowerCase(Locale.ROOT))
            .collect(Collectors.toSet());
        return (int) optionalStringList(project.getRequiredSkills()).stream()
            .map(value -> value.toLowerCase(Locale.ROOT))
            .filter(studentSkills::contains)
            .distinct()
            .count();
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
        return Set.of(ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN).contains(application.getStatus());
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

    private boolean matchesKeyword(Project project, String keyword) {
        if (isBlank(keyword)) {
            return true;
        }
        String combined = String.join(
            " ",
            project.getTitle(),
            project.getDescription(),
            joinText(project.getRequiredSkills()),
            joinText(project.getTags()),
            project.getTeacher().getName()
        );
        return containsIgnoreCase(combined, keyword);
    }

    private boolean canStudentSeeTeacherContact(Teacher teacher, boolean joined) {
        if (teacher == null) {
            return false;
        }
        if (joined) {
            return true;
        }
        Map<String, Object> privacy = teacher.getPrivacySettings();
        if (privacy == null) {
            return false;
        }
        return Boolean.TRUE.equals(privacy.get("contactVisible"));
    }

    private Account findTeacherAccount(Teacher teacher) {
        if (teacher == null || teacher.getTeacherId() == null) {
            return null;
        }
        return accountRepository.findByTeacherTeacherId(teacher.getTeacherId()).orElse(null);
    }

    private String contactEmail(Account teacherAccount) {
        return teacherAccount == null ? null : teacherAccount.getEmail();
    }

    private String contactPhone(Account teacherAccount) {
        return teacherAccount == null ? null : teacherAccount.getPhone();
    }

    private String normalizeNullableText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private List<String> optionalStringList(List<String> values) {
        return values == null ? List.of() : values;
    }

    private String joinText(List<String> values) {
        return values == null ? "" : String.join(" ", values);
    }

    private boolean containsIgnoreCase(String source, String needle) {
        return source != null && needle != null && source.toLowerCase(Locale.ROOT).contains(needle.toLowerCase(Locale.ROOT));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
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

    private Teacher getTeacherByAccount(Long accountId) {
        Account account = getAccount(accountId);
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
}
