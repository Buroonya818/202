package com.cpt202.backend.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.AssignRoleRequest;
import com.cpt202.backend.dto.flow.DelegateReviewerRequest;
import com.cpt202.backend.dto.flow.FlowNotificationResponse;
import com.cpt202.backend.dto.flow.PublishProjectRequest;
import com.cpt202.backend.dto.flow.StudentApplicationsResponse;
import com.cpt202.backend.dto.flow.StudentApplicationSummaryResponse;
import com.cpt202.backend.dto.flow.StudentDashboardResponse;
import com.cpt202.backend.dto.flow.StudentDelegatedReviewsResponse;
import com.cpt202.backend.dto.flow.StudentMessagesResponse;
import com.cpt202.backend.dto.flow.StudentOverviewResponse;
import com.cpt202.backend.dto.flow.StudentProjectsResponse;
import com.cpt202.backend.dto.flow.TeacherDashboardResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.FavoriteProject;
import com.cpt202.backend.entity.OperationLog;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.module7.service.SecondRoundCollectionService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.FavoriteProjectRepository;
import com.cpt202.backend.repository.OperationLogRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.cpt202.backend.util.ResumeMetadataUtils;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SelectionFlowService {

    private static final int MAX_ACTIVE_APPLICATIONS = 5;
    private static final String STUDENT_WITHDRAWN = "STUDENT_WITHDRAWN";
    private static final String WITHDRAWN_BY_SECOND_ROUND_OPEN = "WITHDRAWN_BY_SECOND_ROUND_OPEN";
    private static final String WITHDRAWN_AFTER_APPROVED_EXIT = "WITHDRAWN_AFTER_APPROVED_EXIT";

    private record StudentFlowSnapshot(
        Account account,
        Student student,
        SystemPolicySettings settings,
        List<Application> applications,
        Map<Long, Application> applicationById,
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
    private final ApplicationRepository applicationRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final FavoriteProjectRepository favoriteProjectRepository;
    private final SystemPolicySettingsRepository systemPolicySettingsRepository;
    private final OperationLogRepository operationLogRepository;
    private final ActionRateLimitService actionRateLimitService;
    private final OperationLogService operationLogService;
    private final ApplicationMembershipSupportService applicationMembershipSupportService;
    private final SecondRoundCollectionService secondRoundCollectionService;
    private final ApplicationPhaseResolver applicationPhaseResolver;

    public SelectionFlowService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ApplicationRepository applicationRepository,
        ProjectMemberRepository projectMemberRepository,
        FavoriteProjectRepository favoriteProjectRepository,
        SystemPolicySettingsRepository systemPolicySettingsRepository,
        OperationLogRepository operationLogRepository,
        ActionRateLimitService actionRateLimitService,
        OperationLogService operationLogService,
        ApplicationMembershipSupportService applicationMembershipSupportService,
        SecondRoundCollectionService secondRoundCollectionService,
        ApplicationPhaseResolver applicationPhaseResolver
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.applicationRepository = applicationRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.favoriteProjectRepository = favoriteProjectRepository;
        this.systemPolicySettingsRepository = systemPolicySettingsRepository;
        this.operationLogRepository = operationLogRepository;
        this.actionRateLimitService = actionRateLimitService;
        this.operationLogService = operationLogService;
        this.applicationMembershipSupportService = applicationMembershipSupportService;
        this.secondRoundCollectionService = secondRoundCollectionService;
        this.applicationPhaseResolver = applicationPhaseResolver;
    }

    @Transactional
    public Result<StudentDashboardResponse> getStudentDashboard(
        Long accountId,
        String keyword,
        String department,
        String tag,
        String teacherName,
        Integer quota
    ) {
        StudentFlowSnapshot snapshot = buildStudentFlowSnapshot(accountId);
        List<Project> allProjects = loadVisibleStudentProjects(snapshot);
        List<Project> filteredProjects = filterStudentProjects(
            allProjects,
            keyword,
            department,
            tag,
            teacherName,
            quota,
            false,
            snapshot.favoriteProjectCodes()
        );

        StudentDashboardResponse response = StudentDashboardResponse.builder()
            .student(buildStudentSummary(snapshot))
            .summary(buildStudentFlowSummary(snapshot))
            .policy(buildStudentPolicySnapshot(snapshot.settings()))
            .departments(collectStudentProjectDepartments(allProjects))
            .tags(collectStudentProjectTags(allProjects))
            .teacherNames(collectStudentTeacherNames(allProjects))
            .projects(buildStudentProjectCards(filteredProjects, snapshot))
            .applications(buildStudentApplicationCards(snapshot.applications()))
            .memberships(snapshot.memberships().stream().map(this::toMemberCard).toList())
            .messages(buildStudentDashboardMessages(snapshot))
            .delegatedReviews(buildDelegatedReviewProjects(accountId))
            .build();

        return Result.success("Student dashboard fetched", response);
    }

    @Transactional
    public Result<StudentOverviewResponse> getStudentOverview(Long accountId) {
        StudentFlowSnapshot snapshot = buildStudentFlowSnapshot(accountId);
        List<Project> allProjects = loadVisibleStudentProjects(snapshot);
        StudentOverviewResponse response = StudentOverviewResponse.builder()
            .student(buildStudentSummary(snapshot))
            .summary(buildStudentFlowSummary(snapshot))
            .policy(buildStudentPolicySnapshot(snapshot.settings()))
            .featuredProjects(buildStudentProjectCards(allProjects.stream().limit(3).toList(), snapshot))
            .applications(buildStudentApplicationCards(snapshot.applications().stream().limit(5).toList()))
            .messages(buildStudentDashboardMessages(snapshot))
            .build();
        return Result.success("Student overview fetched", response);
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
        StudentFlowSnapshot snapshot = buildStudentFlowSnapshot(accountId);
        List<Project> allProjects = loadVisibleStudentProjects(snapshot);
        List<Project> filteredProjects = filterStudentProjects(
            allProjects,
            keyword,
            department,
            tag,
            teacherName,
            quota,
            false,
            snapshot.favoriteProjectCodes()
        );
        StudentProjectsResponse response = StudentProjectsResponse.builder()
            .student(buildStudentSummary(snapshot))
            .summary(buildStudentFlowSummary(snapshot))
            .policy(buildStudentPolicySnapshot(snapshot.settings()))
            .departments(collectStudentProjectDepartments(allProjects))
            .tags(collectStudentProjectTags(allProjects))
            .teacherNames(collectStudentTeacherNames(allProjects))
            .projects(buildStudentProjectCards(filteredProjects, snapshot))
            .build();
        return Result.success("Student projects fetched", response);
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
            .sorted(
                Comparator.comparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(Project::getProjectCode, Comparator.nullsLast(String::compareTo))
            )
            .toList();
        List<Project> filteredProjects = filterStudentProjects(
            allProjects,
            keyword,
            department,
            tag,
            teacherName,
            quota,
            false,
            Set.of()
        );
        StudentProjectsResponse response = StudentProjectsResponse.builder()
            .summary(null)
            .student(null)
            .policy(buildStudentPolicySnapshot(settings))
            .departments(collectStudentProjectDepartments(allProjects))
            .tags(collectStudentProjectTags(allProjects))
            .teacherNames(collectStudentTeacherNames(allProjects))
            .projects(filteredProjects.stream().map(project -> toStudentProjectCard(project, null, true, false)).toList())
            .build();
        return Result.success("Teacher browse projects fetched", response);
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
        StudentFlowSnapshot snapshot = buildStudentFlowSnapshot(accountId);
        List<Project> allProjects = loadVisibleStudentProjects(snapshot);
        List<Project> filteredProjects = filterStudentProjects(
            allProjects,
            keyword,
            department,
            tag,
            teacherName,
            quota,
            true,
            snapshot.favoriteProjectCodes()
        );
        StudentProjectsResponse response = StudentProjectsResponse.builder()
            .student(buildStudentSummary(snapshot))
            .summary(buildStudentFlowSummary(snapshot))
            .policy(buildStudentPolicySnapshot(snapshot.settings()))
            .departments(collectStudentProjectDepartments(allProjects))
            .tags(collectStudentProjectTags(allProjects))
            .teacherNames(collectStudentTeacherNames(allProjects))
            .projects(buildStudentProjectCards(filteredProjects, snapshot))
            .build();
        return Result.success("Student favorite projects fetched", response);
    }

    @Transactional
    public Result<StudentApplicationsResponse> getStudentApplications(Long accountId) {
        StudentFlowSnapshot snapshot = buildStudentFlowSnapshot(accountId);
        StudentApplicationsResponse response = StudentApplicationsResponse.builder()
            .summary(buildStudentFlowSummary(snapshot))
            .policy(buildStudentPolicySnapshot(snapshot.settings()))
            .applications(buildStudentApplicationCards(snapshot.applications()))
            .build();
        return Result.success("Student applications fetched", response);
    }

    @Transactional
    public Result<StudentApplicationSummaryResponse> getStudentApplicationSummary(Long accountId) {
        StudentFlowSnapshot snapshot = buildStudentFlowSnapshot(accountId);
        StudentApplicationSummaryResponse response = StudentApplicationSummaryResponse.builder()
            .summary(buildStudentFlowSummary(snapshot))
            .policy(buildStudentPolicySnapshot(snapshot.settings()))
            .build();
        return Result.success("Student application summary fetched", response);
    }

    @Transactional
    public Result<StudentMessagesResponse> getStudentMessages(Long accountId) {
        StudentFlowSnapshot snapshot = buildStudentFlowSnapshot(accountId);
        StudentMessagesResponse response = StudentMessagesResponse.builder()
            .messages(buildStudentDashboardMessages(snapshot))
            .build();
        return Result.success("Student messages fetched", response);
    }

    @Transactional
    public Result<StudentDelegatedReviewsResponse> getStudentDelegatedReviews(Long accountId) {
        StudentDelegatedReviewsResponse response = StudentDelegatedReviewsResponse.builder()
            .delegatedReviews(buildDelegatedReviewProjects(accountId))
            .build();
        return Result.success("Student delegated reviews fetched", response);
    }

    private StudentFlowSnapshot buildStudentFlowSnapshot(Long accountId) {
        Account account = getStudentAccount(accountId);
        Student student = account.getStudent();
        SystemPolicySettings settings = getSettings();

        List<Application> applications = sortApplicationsByRecency(
            applicationRepository.findByStudentStudentId(student.getStudentId())
        );
        expireOverdueOffers(applications);
        applications = sortApplicationsByRecency(applications);

        Map<Long, Application> applicationById = applications.stream()
            .collect(Collectors.toMap(Application::getApplicationId, value -> value));
        Map<String, Application> currentApplicationsByProjectCode = mapCurrentEffectiveApplicationsByProject(applications);

        List<ProjectMember> memberships = projectMemberRepository.findByStudentStudentId(student.getStudentId())
            .stream()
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
        boolean secondRoundMode = secondRoundCollectionService.isSecondRoundActive(settings, !hasAcceptedOffer);
        boolean secondRoundChanceUsed = applications.stream()
            .anyMatch(application -> Boolean.TRUE.equals(application.getSecondRoundApplication()));
        int applicationSlotLimit = hasAcceptedOffer ? 0 : secondRoundMode ? 1 : MAX_ACTIVE_APPLICATIONS;

        return new StudentFlowSnapshot(
            account,
            student,
            settings,
            applications,
            applicationById,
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

    private StudentDashboardResponse.StudentSummary buildStudentSummary(StudentFlowSnapshot snapshot) {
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
            .resumeLinks(student.getResumeLinks())
            .resumeMetadata(ResumeMetadataUtils.normalize(student.getResumeMetadata(), student.getResumeLinks()))
            .avatarUrl(student.getAvatarUrl())
            .profileSummary(student.getProfileSummary())
            .email(account.getEmail())
            .phone(account.getPhone())
            .build();
    }

    private StudentDashboardResponse.StudentFlowSummary buildStudentFlowSummary(StudentFlowSnapshot snapshot) {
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

    private StudentDashboardResponse.PolicySnapshot buildStudentPolicySnapshot(SystemPolicySettings settings) {
        return StudentDashboardResponse.PolicySnapshot.builder()
            .secondRoundEnabled(Boolean.TRUE.equals(settings.getSecondRoundEnabled()))
            .blindRecruiting(Boolean.TRUE.equals(settings.getBlindRecruiting()))
            .recommendationPolicy(settings.getRecommendationPolicy())
            .secondRoundInitializedAt(settings.getSecondRoundInitializedAt())
            .build();
    }

    private List<Project> loadVisibleStudentProjects(StudentFlowSnapshot snapshot) {
        return projectRepository.findAll()
            .stream()
            .filter(project -> project.getStatus() == ProjectStatus.AVAILABLE)
            .filter(project -> !Boolean.TRUE.equals(snapshot.settings().getSecondRoundEnabled()) || secondRoundCollectionService.isEligibleSecondRoundProject(project))
            .sorted(studentProjectComparator(snapshot.student(), snapshot.settings().getRecommendationPolicy()))
            .toList();
    }

    private List<Project> filterStudentProjects(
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

    private List<String> collectStudentProjectDepartments(List<Project> projects) {
        return projects.stream()
            .map(project -> project.getTeacher().getDepartment())
            .filter(Objects::nonNull)
            .distinct()
            .sorted()
            .toList();
    }

    private List<String> collectStudentProjectTags(List<Project> projects) {
        return projects.stream()
            .map(Project::getTags)
            .filter(Objects::nonNull)
            .flatMap(Collection::stream)
            .distinct()
            .sorted()
            .toList();
    }

    private List<String> collectStudentTeacherNames(List<Project> projects) {
        return projects.stream()
            .map(project -> project.getTeacher().getName())
            .filter(Objects::nonNull)
            .distinct()
            .sorted()
            .toList();
    }

    private List<StudentDashboardResponse.ProjectCard> buildStudentProjectCards(List<Project> projects, StudentFlowSnapshot snapshot) {
        return projects.stream()
            .map(project -> toStudentProjectCard(
                project,
                snapshot.currentApplicationsByProjectCode().get(project.getProjectCode()),
                snapshot.joinedProjectCodes().contains(project.getProjectCode()),
                snapshot.favoriteProjectCodes().contains(project.getProjectCode())
            ))
            .toList();
    }

    private List<StudentDashboardResponse.ApplicationCard> buildStudentApplicationCards(List<Application> applications) {
        return applications.stream().map(this::toStudentApplicationCard).toList();
    }

    private List<StudentDashboardResponse.DashboardMessage> buildStudentDashboardMessages(StudentFlowSnapshot snapshot) {
        return buildStudentMessages(buildStudentTimelineItems(snapshot.applicationById(), snapshot.student().getStudentId()));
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

    @Transactional(readOnly = true)
    public Result<FlowNotificationResponse> getStudentNotifications(Long accountId) {
        Student student = getStudentByAccount(accountId);
        List<Application> applications = applicationRepository.findByStudentStudentId(student.getStudentId());
        Map<Long, Application> applicationById = applications.stream()
            .collect(Collectors.toMap(Application::getApplicationId, value -> value));
        List<FlowNotificationResponse.NotificationItem> items = buildStudentTimelineItems(applicationById, student.getStudentId());
        return Result.success("Student notifications fetched", FlowNotificationResponse.builder().items(items).build());
    }

    @Transactional(readOnly = true)
    public Result<FlowNotificationResponse> getTeacherNotifications(Long accountId) {
        Teacher teacher = getTeacherByAccount(accountId);
        Set<String> ownedProjects = projectRepository.findByTeacherTeacherId(teacher.getTeacherId()).stream()
            .map(Project::getProjectCode)
            .collect(Collectors.toSet());
        Map<Long, Application> applicationById = applicationRepository.findByTeacherTeacherId(teacher.getTeacherId()).stream()
            .collect(Collectors.toMap(Application::getApplicationId, value -> value));
        List<FlowNotificationResponse.NotificationItem> items = operationLogRepository.findTop300ByOrderByCreatedAtDesc().stream()
            .map(log -> toTeacherNotification(log, applicationById, ownedProjects))
            .filter(Objects::nonNull)
            .sorted(Comparator.comparing(FlowNotificationResponse.NotificationItem::createdAt).reversed())
            .toList();
        return Result.success("Teacher notifications fetched", FlowNotificationResponse.builder().items(items).build());
    }

    @Transactional
    public Result<Void> applyAllFavorites(Long accountId) {
        getStudentAccount(accountId);
        return Result.failure(410, "Favorite batch apply has been removed. Apply to projects one by one from the hall or favorites list.");
    }

    @Transactional
    public Result<TeacherDashboardResponse> getTeacherDashboard(
        Long accountId,
        String projectCode,
        String department,
        String major,
        String grade
    ) {
        Teacher teacher = getTeacherByAccount(accountId);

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
        List<Application> applications = allVisibleApplications.stream()
            .filter(this::isTeacherProcessingListVisible)
            .toList();

        TeacherDashboardResponse response = TeacherDashboardResponse.builder()
            .teacher(
                TeacherDashboardResponse.TeacherSummary.builder()
                    .teacherId(teacher.getTeacherId())
                    .name(teacher.getName())
                    .department(teacher.getDepartment())
                    .email(teacher.getEmail())
                    .phone(teacher.getPhone())
                    .avatarUrl(teacher.getAvatarUrl())
                    .profileSummary(teacher.getProfileSummary())
                    .build()
            )
            .summary(
                TeacherDashboardResponse.TeacherFlowSummary.builder()
                    .totalApplications(applications.size())
                    .totalOffers((int) allVisibleApplications.stream().filter(this::isActiveOffer).count())
                    .totalAccepted((int) allVisibleApplications.stream().filter(application -> application.getStatus() == ApplicationStatus.ACCEPTED).count())
                    .totalWaitlisted(0)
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
            .departments(Boolean.TRUE.equals(settings.getBlindRecruiting()) ? List.of() : applications.stream().map(application -> application.getStudent().getDepartment()).filter(Objects::nonNull).distinct().sorted().toList())
            .majors(Boolean.TRUE.equals(settings.getBlindRecruiting()) ? List.of() : applications.stream().map(application -> application.getStudent().getMajor()).filter(Objects::nonNull).distinct().sorted().toList())
            .grades(Boolean.TRUE.equals(settings.getBlindRecruiting()) ? List.of() : applications.stream().map(application -> application.getStudent().getGrade().name()).distinct().sorted().toList())
            .projects(projects.stream().map(this::toTeacherProjectCard).toList())
            .applications(applications.stream().map(application -> toTeacherApplicationCard(application, Boolean.TRUE.equals(settings.getBlindRecruiting()))).toList())
            .build();

        return Result.success("Teacher dashboard fetched", response);
    }

    @Transactional
    public Result<Void> publishProject(Long accountId, PublishProjectRequest request) {
        Teacher teacher = getTeacherByAccount(accountId);
        if (projectRepository.existsById(request.projectCode())) {
            return Result.failure(400, "Project code already exists: " + request.projectCode());
        }

        Project project = Project.builder()
            .projectCode(request.projectCode())
            .title(request.title())
            .description(request.description())
            .capacity(request.capacity())
            .currentMembers(0)
            .raPositions(request.offerLimit() != null ? request.offerLimit() : request.capacity())
            .requiredSkills(request.additionalQuestions() != null ? request.additionalQuestions() : List.of()) 
            .tags(request.department() != null ? List.of(request.department()) : List.of("General"))
            .status(ProjectStatus.AVAILABLE)
            .teacher(teacher)
            .createdAt(LocalDateTime.now())
            .build();

        projectRepository.save(project);
        return Result.success("Project published successfully", null);
    }

    @Transactional
    public Result<Void> addFavorite(Long accountId, String projectCode) {
        Account account = getStudentAccount(accountId);
        Project project = projectRepository.findById(projectCode).orElseThrow(() -> new IllegalArgumentException("Project not found"));
        if (!favoriteProjectRepository.existsByAccountAccountIdAndProjectProjectCode(account.getAccountId(), projectCode)) {
            favoriteProjectRepository.save(FavoriteProject.builder().account(account).project(project).build());
        }
        return Result.success("Project added to favorites", null);
    }

    @Transactional
    public Result<Void> removeFavorite(Long accountId, String projectCode) {
        getStudentAccount(accountId);
        favoriteProjectRepository.deleteByAccountAccountIdAndProjectProjectCode(accountId, projectCode);
        return Result.success("Project removed from favorites", null);
    }

    @Transactional
    public Result<Void> requestSecondRound(Long accountId, String projectCode) {
        return secondRoundCollectionService.requestSecondRound(accountId, projectCode);
    }

    @Transactional
    public Result<Void> delegateReviewer(Long accountId, String projectCode, DelegateReviewerRequest request) {
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = projectRepository.findById(projectCode).orElseThrow(() -> new IllegalArgumentException("Project not found"));
        if (!Objects.equals(project.getTeacher().getTeacherId(), teacher.getTeacherId())) {
            return Result.failure(403, "You can only delegate your own project");
        }
        if (!Boolean.TRUE.equals(getSettings().getSecondRoundEnabled())) {
            return Result.failure(400, "Delegation is only available after second-round initialization");
        }

        Long delegateAccountId = request.getDelegateAccountId();
        if (delegateAccountId == null) {
            project.setDelegatedReviewerAccountId(null);
            projectRepository.save(project);
            return Result.success("Delegated reviewer cleared", null);
        }

        Account delegateAccount = accountRepository.findById(delegateAccountId)
            .orElseThrow(() -> new IllegalArgumentException("Delegate account not found"));
        boolean isAcceptedProjectMember = delegateAccount.getStudent() != null
            && projectMemberRepository.findByStudentStudentId(delegateAccount.getStudent().getStudentId()).stream()
                .anyMatch(member -> member.getProject().getProjectCode().equals(projectCode));
        if (!isAcceptedProjectMember) {
            return Result.failure(400, "Only accepted students in this project can receive delegated approval rights");
        }

        project.setDelegatedReviewerAccountId(delegateAccountId);
        projectRepository.save(project);
        return Result.success("Approval rights delegated", null);
    }

    @Transactional
    public Result<Void> assignRole(Long accountId, Long applicationId, AssignRoleRequest request) {
        Teacher teacher = getTeacherByAccount(accountId);
        Application application = getTeacherOwnedApplication(teacher.getTeacherId(), applicationId);
        if (!Set.of(ApplicationStatus.PROVISIONAL_ACCEPTED, ApplicationStatus.ACCEPTED).contains(application.getStatus())) {
            return Result.failure(400, "Roles can only be assigned to provisionally accepted or accepted applicants");
        }

        application.setAssignedRole(request.getRole());
        applicationRepository.save(application);

        if (application.getStatus() == ApplicationStatus.ACCEPTED) {
            projectMemberRepository.findByStudentStudentId(application.getStudent().getStudentId()).stream()
                .filter(member -> member.getProject().getProjectCode().equals(application.getProject().getProjectCode()))
                .findFirst()
                .ifPresent(member -> {
                    member.setRole(request.getRole());
                    projectMemberRepository.save(member);
                });
        }

        return Result.success("Role updated", null);
    }

    private StudentDashboardResponse.ProjectCard toStudentProjectCard(Project project, Application application, boolean joined, boolean favorited) {
        boolean contactVisible = canStudentSeeTeacherContact(project.getTeacher(), joined);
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
            .teacher(
                StudentDashboardResponse.TeacherCard.builder()
                    .teacherId(project.getTeacher().getTeacherId())
                    .name(project.getTeacher().getName())
                    .department(project.getTeacher().getDepartment())
                    .profileSummary(project.getTeacher().getProfileSummary())
                    .avatarUrl(project.getTeacher().getAvatarUrl())
                    .email(contactVisible ? project.getTeacher().getEmail() : "Hidden until formal acceptance")
                    .phone(contactVisible ? project.getTeacher().getPhone() : "Hidden until formal acceptance")
                    .contactVisible(contactVisible)
                    .build()
            )
            .application(application == null ? null : toStudentApplicationCard(application))
            .build();
    }

    private StudentDashboardResponse.ApplicationCard toStudentApplicationCard(Application application) {
        return StudentDashboardResponse.ApplicationCard.builder()
            .applicationId(application.getApplicationId())
            .projectCode(application.getProject().getProjectCode())
            .projectTitle(application.getProject().getTitle())
            .teacherId(application.getTeacher().getTeacherId())
              .teacherName(application.getTeacher().getName())
            .phase(applicationPhaseResolver.resolve(application))
            .status(application.getStatus())
            .selectedResumeUrl(application.getSelectedResumeUrl())
            .coverLetter(application.getCoverLetter())
            .groupLeaderRequest(application.getIsGroupLeaderRequest())
            .assignedRole(application.getAssignedRole())
            .interviewSlots(application.getInterviewSlots())
            .selectedInterviewSlot(application.getSelectedInterviewSlot())
            .interviewAccepted(application.getInterviewAccepted())
            .interviewMode(application.getInterviewMode())
            .interviewLocationOrLink(application.getInterviewLocationOrLink())
            .waitingRank(application.getWaitingRank())
            .secondRoundApplication(Boolean.TRUE.equals(application.getSecondRoundApplication()))
            .specialApproval(Boolean.TRUE.equals(application.getSpecialApproval()))
            .specialRequestId(application.getSpecialRequestId())
            .withdrawnDisplayType(resolveWithdrawnDisplayType(application))
            .exitRequestStatus(resolveExitRequestStatus(application))
            .offerExpireAt(application.getOfferExpireAt())
            .applyTime(application.getApplyTime())
            .build();
    }

    private StudentDashboardResponse.MemberCard toMemberCard(ProjectMember member) {
        return StudentDashboardResponse.MemberCard.builder()
            .memberId(member.getMemberId())
            .projectCode(member.getProject().getProjectCode())
            .projectTitle(member.getProject().getTitle())
            .role(member.getRole())
            .status(member.getStatus())
            .terminationReason(member.getTerminationReason())
            .teacherFeedback(member.getTeacherFeedback())
            .joinTime(member.getJoinTime())
            .build();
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
            .delegatedReviewerAccountId(project.getDelegatedReviewerAccountId())
            .delegatedReviewerName(resolveAccountDisplayName(project.getDelegatedReviewerAccountId()))
            .reviewerOptions(buildReviewerOptions(project))
            .offerLimit(calculateOfferLimit(project.getCapacity()))
            .activeOfferCount((int) applications.stream().filter(this::isActiveOffer).count())
            .waitlistCount(0)
            .build();
    }

    private TeacherDashboardResponse.ApplicationCard toTeacherApplicationCard(Application application, boolean blindRecruiting) {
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
            .phase(applicationPhaseResolver.resolve(application))
            .status(application.getStatus())
            .visibleInProcessingList(isTeacherProcessingListVisible(application))
            .assignedRole(application.getAssignedRole())
            .waitingRank(application.getWaitingRank())
            .offerExpireAt(application.getOfferExpireAt())
            .applyTime(application.getApplyTime())
            .selectedResumeUrl(application.getSelectedResumeUrl())
            .coverLetter(application.getCoverLetter())
            .interviewSlots(application.getInterviewSlots())
            .selectedInterviewSlot(application.getSelectedInterviewSlot())
            .interviewAccepted(application.getInterviewAccepted())
            .interviewMode(application.getInterviewMode())
            .interviewLocationOrLink(application.getInterviewLocationOrLink())
            .secondRoundApplication(Boolean.TRUE.equals(application.getSecondRoundApplication()))
            .specialApproval(Boolean.TRUE.equals(application.getSpecialApproval()))
            .specialRequestId(application.getSpecialRequestId())
            .withdrawnDisplayType(resolveWithdrawnDisplayType(application))
            .note(application.getNote())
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

    private List<StudentDashboardResponse.DelegatedReviewProject> buildDelegatedReviewProjects(Long accountId) {
        return projectRepository.findAll().stream()
            .filter(project -> Objects.equals(project.getDelegatedReviewerAccountId(), accountId))
            .map(project -> StudentDashboardResponse.DelegatedReviewProject.builder()
                .projectCode(project.getProjectCode())
                .projectTitle(project.getTitle())
                .applications(
                    applicationRepository.findByProjectProjectCode(project.getProjectCode()).stream()
                        .filter(application -> Boolean.TRUE.equals(application.getSecondRoundApplication()))
                        .filter(application -> application.getStatus() == ApplicationStatus.PENDING)
                        .sorted(applicationRecencyComparator())
                        .map(application -> StudentDashboardResponse.DelegatedApplicationCard.builder()
                            .applicationId(application.getApplicationId())
                            .studentId(application.getStudent().getStudentId())
                            .studentName(application.getStudent().getName())
                            .department(application.getStudent().getDepartment())
                            .major(application.getStudent().getMajor())
                            .grade(application.getStudent().getGrade())
                            .selectedResumeUrl(application.getSelectedResumeUrl())
                            .coverLetter(application.getCoverLetter())
                            .applyTime(application.getApplyTime())
                            .status(application.getStatus())
                            .build())
                        .toList()
                )
                .build())
            .filter(project -> !project.applications().isEmpty())
            .toList();
    }

    private List<StudentDashboardResponse.DashboardMessage> buildStudentMessages(List<FlowNotificationResponse.NotificationItem> items) {
        return items.stream()
            .limit(5)
            .map(item -> StudentDashboardResponse.DashboardMessage.builder()
                .id(item.id())
                .category(item.category())
                .title(item.title())
                .content(item.message())
                .projectCode(item.projectCode())
                .applicationId(item.applicationId())
                .createdAt(item.createdAt())
                .build())
            .toList();
    }

    private List<FlowNotificationResponse.NotificationItem> buildStudentTimelineItems(
        Map<Long, Application> applications,
        Long currentStudentId
    ) {
        return operationLogRepository.findTop300ByOrderByCreatedAtDesc().stream()
            .map(log -> toStudentNotification(log, applications, currentStudentId))
            .filter(Objects::nonNull)
            .sorted(Comparator.comparing(FlowNotificationResponse.NotificationItem::createdAt).reversed())
            .toList();
    }

    private List<TeacherDashboardResponse.ReviewerOption> buildReviewerOptions(Project project) {
        return projectMemberRepository.findByProjectProjectCode(project.getProjectCode()).stream()
            .map(ProjectMember::getStudent)
            .map(student -> accountRepository.findByStudentStudentId(student.getStudentId()).orElse(null))
            .filter(Objects::nonNull)
            .map(account -> TeacherDashboardResponse.ReviewerOption.builder()
                .accountId(account.getAccountId())
                .displayName(account.getStudent().getName())
                .role("ACCEPTED_STUDENT")
                .build())
            .toList();
    }

    private FlowNotificationResponse.NotificationItem toStudentNotification(OperationLog log, Map<Long, Application> applications, Long currentStudentId) {
        Map<String, Object> metadata = log.getMetadata();
        if (metadata == null) {
            return null;
        }
        Long studentId = toLong(metadata.get("studentId"));
        if (!Objects.equals(studentId, currentStudentId)) {
            return null;
        }
        Long applicationId = toLong(metadata.get("applicationId"));
        Application application = applicationId == null ? null : applications.get(applicationId);
        String category = String.valueOf(log.getActionType());
        if (isTerminationCategory(category) && applicationId == null) {
            return null;
        }
        String projectTitle = valueOr(application == null ? null : application.getProject().getTitle(), metadata.get("projectTitle"));
        String projectCode = valueOr(application == null ? null : application.getProject().getProjectCode(), metadata.get("projectCode"));
        String teacherName = stringify(metadata.get("teacherName"));
        String slot = stringify(metadata.get("selectedSlot"));
        String actionTime = formatTimelineTime(log.getCreatedAt());
        String title;
        String message;
        switch (category) {
            case "APPLICATION_SUBMITTED" -> {
                title = "申请已提交";
                message = "你于 " + actionTime + " 提交了项目“" + projectTitle + "”的申请";
            }
            case "APPLICATION_WITHDRAWN" -> {
                title = "申请已撤回";
                message = "你于 " + actionTime + " 撤回了项目“" + projectTitle + "”的申请";
            }
            case "INTERVIEW_INVITED" -> {
                title = "面试邀请";
                message = teacherName + " 于 " + actionTime + " 为项目“" + projectTitle + "”发出了面试邀请" + buildSlotSuffix(metadata, slot);
            }
            case "INTERVIEW_ACCEPTED" -> {
                title = "已确认面试";
                message = "你已于 " + actionTime + " 确认项目“" + projectTitle + "”的面试" + (isBlank(slot) ? "" : "，时间：" + slot);
            }
            case "INTERVIEW_DECLINED" -> {
                title = "已拒绝面试";
                message = "你已于 " + actionTime + " 拒绝项目“" + projectTitle + "”的面试邀请";
            }
            case "OFFER_ISSUED" -> {
                title = "收到录取";
                message = teacherName + " 于 " + actionTime + " 向你发出项目“" + projectTitle + "”的录取通知";
            }
            case "APPLICATION_REJECTED" -> {
                title = "申请被拒绝";
                message = teacherName + " 于 " + actionTime + " 拒绝了你对项目“" + projectTitle + "”的申请";
            }
            case "OFFER_ACCEPTED" -> {
                title = "已接受录取";
                message = "你已于 " + actionTime + " 接受项目“" + projectTitle + "”的录取";
            }
            case "OFFER_REJECTED" -> {
                title = "已放弃录取";
                message = "你已于 " + actionTime + " 放弃项目“" + projectTitle + "”的录取";
            }
            case "PROJECT_TERMINATION_REQUESTED" -> {
                title = "退组申请已提交";
                message = "你于 " + actionTime + " 提交了项目“" + projectTitle + "”的退出申请，等待导师处理";
            }
            case "PROJECT_TERMINATION_APPROVED" -> {
                title = "退出申请已通过";
                message = teacherName + " 于 " + actionTime + " 同意了你退出项目“" + projectTitle + "”";
            }
            case "PROJECT_TERMINATION_REJECTED" -> {
                title = "退出申请被驳回";
                message = teacherName + " 于 " + actionTime + " 驳回了你退出项目“" + projectTitle + "”的申请";
            }
            default -> {
                return null;
            }
        }
        return FlowNotificationResponse.NotificationItem.builder()
            .id(String.valueOf(log.getLogId()))
            .category(category)
            .title(title)
            .message(message)
            .projectCode(projectCode)
            .projectTitle(projectTitle)
            .applicationId(applicationId)
            .createdAt(log.getCreatedAt())
            .build();
    }

    private FlowNotificationResponse.NotificationItem toTeacherNotification(
        OperationLog log,
        Map<Long, Application> applications,
        Set<String> ownedProjects
    ) {
        Map<String, Object> metadata = log.getMetadata();
        if (metadata == null) {
            return null;
        }
        String projectCode = stringify(metadata.get("projectCode"));
        if (isBlank(projectCode) || !ownedProjects.contains(projectCode)) {
            return null;
        }
        Long applicationId = toLong(metadata.get("applicationId"));
        Application application = applicationId == null ? null : applications.get(applicationId);
        String category = String.valueOf(log.getActionType());
        if (isTerminationCategory(category) && applicationId == null) {
            return null;
        }
        if (application != null && !isTeacherVisibleApplication(application)) {
            return null;
        }
        String projectTitle = stringify(metadata.get("projectTitle"));
        String studentName = stringify(metadata.get("studentName"));
        String slot = stringify(metadata.get("selectedSlot"));
        String actionTime = formatTimelineTime(log.getCreatedAt());
        String title;
        String message;
        switch (category) {
            case "APPLICATION_SUBMITTED" -> {
                title = "收到新申请";
                message = studentName + " 于 " + actionTime + " 向项目“" + projectTitle + "”提交了申请";
            }
            case "APPLICATION_WITHDRAWN" -> {
                title = "学生撤回申请";
                message = studentName + " 于 " + actionTime + " 撤回了项目“" + projectTitle + "”的申请";
            }
            case "PROJECT_TERMINATION_REQUESTED" -> {
                title = "收到退出申请";
                message = studentName + " 于 " + actionTime + " 申请退出项目“" + projectTitle + "”，请在 Workspace 中处理";
            }
            case "INTERVIEW_ACCEPTED" -> {
                title = "学生接受面试";
                message = studentName + " 于 " + actionTime + " 接受了项目“" + projectTitle + "”的面试" + (isBlank(slot) ? "" : "，时间：" + slot);
            }
            case "INTERVIEW_DECLINED" -> {
                title = "学生拒绝面试";
                message = studentName + " 于 " + actionTime + " 拒绝了项目“" + projectTitle + "”的面试邀请";
            }
            case "OFFER_ACCEPTED" -> {
                title = "学生接受录取";
                message = studentName + " 于 " + actionTime + " 接受了项目“" + projectTitle + "”的录取";
            }
            case "OFFER_REJECTED" -> {
                title = "学生放弃录取";
                message = studentName + " 于 " + actionTime + " 放弃了项目“" + projectTitle + "”的录取";
            }
            default -> {
                return null;
            }
        }
        return FlowNotificationResponse.NotificationItem.builder()
            .id(String.valueOf(log.getLogId()))
            .category(category)
            .title(title)
            .message(message)
            .projectCode(projectCode)
            .projectTitle(projectTitle)
            .applicationId(applicationId)
            .createdAt(log.getCreatedAt())
            .build();
    }

    private void expireOverdueOffers(List<Application> applications) {
        LocalDateTime now = LocalDateTime.now();
        List<Application> expiredApplications = applications.stream()
            .filter(application -> application.getStatus() == ApplicationStatus.PROVISIONAL_ACCEPTED)
            .filter(application -> application.getOfferExpireAt() != null && application.getOfferExpireAt().isBefore(now))
            .toList();
        if (expiredApplications.isEmpty()) {
            return;
        }

        for (Application application : expiredApplications) {
            application.setStatus(ApplicationStatus.REJECTED);
            application.setOfferExpireAt(null);
            application.setWaitingRank(null);
        }
        applicationRepository.saveAll(expiredApplications);
    }

    private Comparator<Project> studentProjectComparator(Student student, RecommendationPolicy policy) {
        Comparator<Project> defaultComparator = Comparator
            .comparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Project::getProjectCode, Comparator.nullsLast(String::compareTo));
        if (policy == RecommendationPolicy.INTERDISCIPLINARY_HORIZON_BROADENING) {
            return Comparator.comparingInt(this::vacancyCount).reversed().thenComparing(defaultComparator);
        }
        if (policy == RecommendationPolicy.TECHNICAL_DEEP_DIVE) {
            return Comparator
                .comparingInt((Project project) -> overlappingSkillCount(student, project))
                .reversed()
                .thenComparingInt(this::vacancyCount)
                .reversed()
                .thenComparing(defaultComparator);
        }
        return defaultComparator;
    }

    private int vacancyCount(Project project) {
        return Math.max(0, (project.getCapacity() == null ? 0 : project.getCapacity()) - (project.getCurrentMembers() == null ? 0 : project.getCurrentMembers()));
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

    private int countOccupiedApplicationSlots(Collection<Application> applications) {
        return (int) applications.stream().filter(this::occupiesApplicationSlot).count();
    }

    private boolean isStudentProjectCardVisible(Application application) {
        return isCurrentEffectiveApplication(application);
    }

    private boolean isActiveOffer(Application application) {
        return application.getStatus() == ApplicationStatus.PROVISIONAL_ACCEPTED || application.getStatus() == ApplicationStatus.ACCEPTED;
    }

    private boolean occupiesApplicationSlot(Application application) {
        return application.getStatus() == ApplicationStatus.PENDING || application.getStatus() == ApplicationStatus.PROVISIONAL_ACCEPTED;
    }

    private boolean isTeacherVisibleApplication(Application application) {
        return isCurrentEffectiveApplication(application);
    }

    private boolean isTerminationCategory(String category) {
        return category != null && category.startsWith("PROJECT_TERMINATION");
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
        String note = normalizeNullableText(application.getNote());
        if (WITHDRAWN_BY_SECOND_ROUND_OPEN.equals(note)) {
            return WITHDRAWN_BY_SECOND_ROUND_OPEN;
        }
        if (WITHDRAWN_AFTER_APPROVED_EXIT.equals(note)) {
            return WITHDRAWN_AFTER_APPROVED_EXIT;
        }
        return STUDENT_WITHDRAWN;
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

    private boolean isTerminalForStudent(Application application) {
        return Set.of(ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN).contains(application.getStatus());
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

    private String resolveAccountDisplayName(Long accountId) {
        if (accountId == null) {
            return null;
        }
        return accountRepository.findById(accountId).map(this::resolveActorName).orElse(null);
    }

    private String resolveActorName(Account account) {
        if (account == null) {
            return "System";
        }
        if (account.getTeacher() != null && !isBlank(account.getTeacher().getName())) {
            return account.getTeacher().getName();
        }
        if (account.getStudent() != null && !isBlank(account.getStudent().getName())) {
            return account.getStudent().getName();
        }
        return account.getUsername();
    }

    private String buildSlotSuffix(Map<String, Object> metadata, String selectedSlot) {
        if (!isBlank(selectedSlot)) {
            return "，时间：" + selectedSlot;
        }
        Object interviewSlots = metadata.get("interviewSlots");
        if (interviewSlots instanceof List<?> slots && !slots.isEmpty()) {
            return "，候选时间：" + slots.stream().map(String::valueOf).collect(Collectors.joining(" / "));
        }
        return "";
    }

    private String formatTimelineTime(LocalDateTime createdAt) {
        if (createdAt == null) {
            return "未知时间";
        }
        return createdAt.toLocalDate() + " " + createdAt.toLocalTime().withSecond(0).withNano(0);
    }

    private String valueOr(String primary, Object fallback) {
        return !isBlank(primary) ? primary : stringify(fallback);
    }

    private String stringify(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private boolean matchesKeyword(Project project, String keyword) {
        if (isBlank(keyword)) {
            return true;
        }
        String normalized = keyword.toLowerCase(Locale.ROOT);
        return containsIgnoreCase(project.getTitle(), normalized)
            || containsIgnoreCase(project.getDescription(), normalized)
            || containsIgnoreCase(project.getTeacher().getName(), normalized)
            || containsIgnoreCase(joinText(project.getRequiredSkills()), normalized)
            || containsIgnoreCase(joinText(project.getTags()), normalized);
    }

    private String joinText(List<String> values) {
        return optionalStringList(values).stream().collect(Collectors.joining(" "));
    }

    private boolean containsIgnoreCase(String source, String needle) {
        if (isBlank(needle)) {
            return true;
        }
        return source != null && source.toLowerCase(Locale.ROOT).contains(needle.toLowerCase(Locale.ROOT));
    }

    private boolean canStudentSeeTeacherContact(Teacher teacher, boolean joined) {
        Object visible = teacher.getPrivacySettings() == null ? null : teacher.getPrivacySettings().get("showContactsBeforeAcceptance");
        if (visible instanceof Boolean boolValue) {
            return boolValue || joined;
        }
        return joined;
    }

    private <T> List<T> optionalList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private List<String> optionalStringList(List<String> values) {
        return optionalList(values).stream().filter(Objects::nonNull).toList();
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

    private Student getStudentByAccount(Long accountId) {
        return getStudentAccount(accountId).getStudent();
    }

    private Teacher getTeacherByAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.TEACHER || account.getTeacher() == null) {
            throw new IllegalArgumentException("Teacher account required");
        }
        return account.getTeacher();
    }

    private Application getTeacherOwnedApplication(Long teacherId, Long applicationId) {
        return applicationRepository.findById(applicationId)
            .filter(application -> Objects.equals(application.getTeacher().getTeacherId(), teacherId))
            .filter(this::isTeacherVisibleApplication)
            .orElseThrow(() -> new IllegalArgumentException("Application not found"));
    }

    private SystemPolicySettings getSettings() {
        return systemPolicySettingsRepository.findAll().stream().findFirst().orElseGet(() -> systemPolicySettingsRepository.save(SystemPolicySettings.builder().recommendationPolicy(RecommendationPolicy.DEFAULT).build()));
    }

}
