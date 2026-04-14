package com.cpt202.backend.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.AssignRoleRequest;
import com.cpt202.backend.dto.flow.DelegateReviewerRequest;
import com.cpt202.backend.dto.flow.InterviewInviteRequest;
import com.cpt202.backend.dto.flow.InterviewResponseRequest;
import com.cpt202.backend.dto.flow.OfferBatchRequest;
import com.cpt202.backend.dto.flow.OfferDecisionRequest;
import com.cpt202.backend.dto.flow.ShowcaseDashboardResponse;
import com.cpt202.backend.dto.flow.StudentDashboardResponse;
import com.cpt202.backend.dto.flow.SubmitApplicationRequest;
import com.cpt202.backend.dto.flow.TeacherDashboardResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.FavoriteProject;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.FavoriteProjectRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SelectionFlowService {

    private static final int MAX_ACTIVE_APPLICATIONS = 5;

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ApplicationRepository applicationRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final FavoriteProjectRepository favoriteProjectRepository;
    private final SystemPolicySettingsRepository systemPolicySettingsRepository;
    private final ActionRateLimitService actionRateLimitService;
    private final OperationLogService operationLogService;

    public SelectionFlowService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ApplicationRepository applicationRepository,
        ProjectMemberRepository projectMemberRepository,
        FavoriteProjectRepository favoriteProjectRepository,
        SystemPolicySettingsRepository systemPolicySettingsRepository,
        ActionRateLimitService actionRateLimitService,
        OperationLogService operationLogService
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.applicationRepository = applicationRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.favoriteProjectRepository = favoriteProjectRepository;
        this.systemPolicySettingsRepository = systemPolicySettingsRepository;
        this.actionRateLimitService = actionRateLimitService;
        this.operationLogService = operationLogService;
    }

    @Transactional(readOnly = true)
    public Result<StudentDashboardResponse> getStudentDashboard(
        Long accountId,
        String keyword,
        String department,
        String tag,
        String teacherName,
        Integer quota
    ) {
        Student student = getStudentByAccount(accountId);
        SystemPolicySettings settings = getSettings();

        List<Application> applications = applicationRepository.findByStudentStudentId(student.getStudentId())
            .stream()
            .sorted(Comparator.comparing(Application::getApplyTime).reversed())
            .toList();
        var applicationByProjectCode = applications.stream()
            .collect(Collectors.toMap(app -> app.getProject().getProjectCode(), app -> app, (left, right) -> right));

        List<ProjectMember> memberships = projectMemberRepository.findByStudentStudentId(student.getStudentId())
            .stream()
            .sorted(Comparator.comparing(ProjectMember::getJoinTime).reversed())
            .toList();
        Set<String> joinedProjectCodes = memberships.stream()
            .map(member -> member.getProject().getProjectCode())
            .collect(Collectors.toSet());

        int totalApplicationCount = applications.size();
        boolean hasAcceptedOffer = !memberships.isEmpty();
        boolean slided = !hasAcceptedOffer && !applications.isEmpty() && applications.stream().allMatch(this::isTerminalForStudent);
        boolean secondRoundMode = Boolean.TRUE.equals(settings.getSecondRoundEnabled()) && slided;
        boolean secondRoundChanceUsed = applications.stream().anyMatch(application -> Boolean.TRUE.equals(application.getSecondRoundApplication()));
        Set<String> favoriteProjectCodes = favoriteProjectRepository.findByAccountAccountId(accountId).stream()
            .map(favorite -> favorite.getProject().getProjectCode())
            .collect(Collectors.toSet());
        List<Project> allProjects = projectRepository.findAll()
            .stream()
            .filter(project -> project.getStatus() == ProjectStatus.AVAILABLE)
            .filter(project -> !secondRoundMode || isEligibleSecondRoundProject(project))
            .sorted(studentProjectComparator(student, settings.getRecommendationPolicy()))
            .toList();
        List<Project> filteredProjects = allProjects.stream()
            .filter(project -> matchesKeyword(project, keyword))
            .filter(project -> isBlank(department) || containsIgnoreCase(project.getTeacher().getDepartment(), department))
            .filter(project -> isBlank(tag) || containsIgnoreCase(joinText(project.getTags()), tag))
            .filter(project -> isBlank(teacherName) || containsIgnoreCase(project.getTeacher().getName(), teacherName))
            .filter(project -> quota == null || Objects.equals(project.getCapacity(), quota))
            .toList();

        StudentDashboardResponse response = StudentDashboardResponse.builder()
            .student(
                StudentDashboardResponse.StudentSummary.builder()
                    .studentId(student.getStudentId())
                    .name(student.getName())
                    .department(student.getDepartment())
                    .major(student.getMajor())
                    .grade(student.getGrade())
                    .skills(student.getSkills())
                    .resumeLinks(student.getResumeLinks())
                    .build()
            )
            .summary(
                StudentDashboardResponse.StudentFlowSummary.builder()
                    .activeApplicationCount(totalApplicationCount)
                    .remainingSlots(
                        hasAcceptedOffer
                            ? 0
                            : secondRoundMode
                                ? Math.max(0, 1 - (secondRoundChanceUsed ? 1 : 0))
                                : Math.max(0, MAX_ACTIVE_APPLICATIONS - totalApplicationCount)
                    )
                    .hasAcceptedOffer(hasAcceptedOffer)
                    .slided(slided)
                    .build()
            )
            .policy(
                StudentDashboardResponse.PolicySnapshot.builder()
                    .secondRoundEnabled(Boolean.TRUE.equals(settings.getSecondRoundEnabled()))
                    .blindRecruiting(Boolean.TRUE.equals(settings.getBlindRecruiting()))
                    .recommendationPolicy(settings.getRecommendationPolicy())
                    .secondRoundInitializedAt(settings.getSecondRoundInitializedAt())
                    .build()
            )
            .departments(allProjects.stream().map(project -> project.getTeacher().getDepartment()).filter(Objects::nonNull).distinct().sorted().toList())
            .tags(allProjects.stream().map(Project::getTags).filter(Objects::nonNull).flatMap(Collection::stream).distinct().sorted().toList())
            .teacherNames(allProjects.stream().map(project -> project.getTeacher().getName()).filter(Objects::nonNull).distinct().sorted().toList())
            .projects(
                filteredProjects.stream()
                    .map(project -> toStudentProjectCard(
                        project,
                        applicationByProjectCode.get(project.getProjectCode()),
                        joinedProjectCodes.contains(project.getProjectCode()),
                        favoriteProjectCodes.contains(project.getProjectCode())
                    ))
                    .toList()
            )
            .applications(applications.stream().map(this::toStudentApplicationCard).toList())
            .memberships(memberships.stream().map(this::toMemberCard).toList())
            .delegatedReviews(buildDelegatedReviewProjects(accountId))
            .build();

        return Result.success("Student dashboard fetched", response);
    }

    @Transactional
    public Result<Void> submitApplication(Long accountId, SubmitApplicationRequest request) {
        Student student = getStudentByAccount(accountId);
        ensureStudentHasNoConfirmedOffer(student.getStudentId());
        SystemPolicySettings settings = getSettings();

        Project project = projectRepository.findById(request.getProjectCode())
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));

        List<Application> existingApplications = applicationRepository.findByStudentStudentId(student.getStudentId());
        boolean slided = existingApplications.stream().allMatch(this::isTerminalForStudent) && !existingApplications.isEmpty();
        boolean secondRoundMode = Boolean.TRUE.equals(settings.getSecondRoundEnabled()) && slided;

        if (applicationRepository.existsByStudentStudentIdAndProjectProjectCode(student.getStudentId(), project.getProjectCode())) {
            return Result.failure(400, "You have already applied to this project");
        }

        long totalCount = existingApplications.size();
        if (secondRoundMode) {
            if (!isEligibleSecondRoundProject(project)) {
                return Result.failure(400, "This project is not open for second-round selection");
            }
            if (existingApplications.stream().anyMatch(application -> Boolean.TRUE.equals(application.getSecondRoundApplication()))) {
                return Result.failure(400, "Slided students can only submit one second-round preference");
            }
        } else if (totalCount >= MAX_ACTIVE_APPLICATIONS) {
            return Result.failure(400, "A student can only apply to 5 projects in total");
        }

        if (student.getResumeLinks() == null || !student.getResumeLinks().contains(request.getSelectedResumeUrl())) {
            return Result.failure(400, "You must choose one of your existing resume links");
        }

        if (countWords(request.getMotivation()) >= 150) {
            return Result.failure(400, "Motivation must be fewer than 150 words");
        }

        Application application = Application.builder()
            .project(project)
            .teacher(project.getTeacher())
            .student(student)
            .applyTime(LocalDateTime.now())
            .status(ApplicationStatus.PENDING)
            .coverLetter(request.getMotivation().trim())
            .selectedResumeUrl(request.getSelectedResumeUrl().trim())
            .isGroupLeaderRequest(Boolean.TRUE.equals(request.getGroupLeaderRequest()))
            .assignedRole(Boolean.TRUE.equals(request.getGroupLeaderRequest()) ? ProjectMemberRole.GROUP_LEADER : ProjectMemberRole.MEMBER)
            .secondRoundApplication(secondRoundMode)
            .build();
        applicationRepository.save(application);

        return Result.success("Application submitted", null);
    }

    @Transactional
    public Result<Void> withdrawApplication(Long accountId, Long applicationId, HttpServletRequest request) {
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
        applicationRepository.save(application);
        operationLogService.log(accountId, "APPLICATION_WITHDRAWN", String.valueOf(applicationId), "Withdrew project application", true, request);
        return Result.success("Application withdrawn", null);
    }

    @Transactional
    public Result<Void> withdrawAllPendingApplications(Long accountId, HttpServletRequest request) {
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
            .forEach(application -> application.setStatus(ApplicationStatus.WITHDRAWN));
        applicationRepository.saveAll(applications);
        operationLogService.log(accountId, "APPLICATIONS_WITHDRAWN_ALL", student.getStudentId().toString(), "Withdrew all pending applications", true, request);
        return Result.success("All pending applications withdrawn", null);
    }

    @Transactional
    public Result<Void> respondInterview(Long accountId, Long applicationId, InterviewResponseRequest request) {
        Student student = getStudentByAccount(accountId);
        Application application = getStudentOwnedApplication(student.getStudentId(), applicationId);
        if (application.getStatus() != ApplicationStatus.PENDING || application.getInterviewSlots() == null || application.getInterviewSlots().isEmpty()) {
            return Result.failure(400, "This application is not waiting for interview feedback");
        }

        if (Boolean.TRUE.equals(request.getAccepted())) {
            if (isBlank(request.getSelectedSlot()) || application.getInterviewSlots() == null || !application.getInterviewSlots().contains(request.getSelectedSlot())) {
                return Result.failure(400, "You must choose one of the provided interview slots");
            }
            application.setSelectedInterviewSlot(request.getSelectedSlot());
            application.setInterviewAccepted(true);
        } else {
            application.setSelectedInterviewSlot(null);
            application.setInterviewAccepted(false);
        }

        applicationRepository.save(application);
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
            createOrUpdateMember(application);
            rejectOtherApplications(student.getStudentId(), application.getApplicationId());
        } else {
            application.setStatus(ApplicationStatus.REJECTED);
            applicationRepository.save(application);
        }

        syncProjectMemberCount(application.getProject().getProjectCode());
        return Result.success("Offer decision recorded", null);
    }

    @Transactional(readOnly = true)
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
            .sorted(Comparator.comparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
        Set<String> ownedProjectCodes = projects.stream().map(Project::getProjectCode).collect(Collectors.toSet());

        List<Application> applications = applicationRepository.findByTeacherTeacherId(teacher.getTeacherId())
            .stream()
            .filter(application -> ownedProjectCodes.contains(application.getProject().getProjectCode()))
            .filter(application -> isBlank(projectCode) || application.getProject().getProjectCode().equalsIgnoreCase(projectCode))
            .filter(application -> Boolean.TRUE.equals(settings.getBlindRecruiting()) || isBlank(department) || containsIgnoreCase(application.getStudent().getDepartment(), department))
            .filter(application -> Boolean.TRUE.equals(settings.getBlindRecruiting()) || isBlank(major) || containsIgnoreCase(application.getStudent().getMajor(), major))
            .filter(application -> Boolean.TRUE.equals(settings.getBlindRecruiting()) || isBlank(grade) || application.getStudent().getGrade().name().equalsIgnoreCase(grade))
            .sorted(Comparator.comparing(Application::getApplyTime).reversed())
            .toList();

        TeacherDashboardResponse response = TeacherDashboardResponse.builder()
            .teacher(
                TeacherDashboardResponse.TeacherSummary.builder()
                    .teacherId(teacher.getTeacherId())
                    .name(teacher.getName())
                    .department(teacher.getDepartment())
                    .email(teacher.getEmail())
                    .phone(teacher.getPhone())
                    .build()
            )
            .summary(
                TeacherDashboardResponse.TeacherFlowSummary.builder()
                    .totalApplications(applications.size())
                    .totalOffers((int) applications.stream().filter(this::isActiveOffer).count())
                    .totalAccepted((int) applications.stream().filter(application -> application.getStatus() == ApplicationStatus.ACCEPTED).count())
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

    @Transactional(readOnly = true)
    public Result<ShowcaseDashboardResponse> getShowcaseDashboard(String keyword, Integer year) {
        List<Project> allProjects = projectRepository.findAll().stream()
            .filter(p -> p.getStatus() == ProjectStatus.COMPLETED)
            .filter(p -> p.getPosterUrl() != null && !p.getPosterUrl().isBlank())
            .toList();

        List<Integer> availableYears = allProjects.stream()
            .map(Project::getAcademicYear)
            .filter(Objects::nonNull)
            .distinct()
            .sorted(Comparator.reverseOrder())
            .toList();

        List<ShowcaseDashboardResponse.ProjectCard> projectCards = allProjects.stream()
            .filter(p -> matchesKeyword(p, keyword))
            .filter(p -> year == null || Objects.equals(p.getAcademicYear(), year))
            .sorted(Comparator.comparing(Project::getLikesCount, Comparator.nullsLast(Comparator.reverseOrder())))
            .map(p -> {
                List<String> teamNames = projectMemberRepository.findByProjectProjectCode(p.getProjectCode()).stream()
                    .map(member -> member.getStudent().getName())
                    .filter(Objects::nonNull)
                    .toList();
                
                return ShowcaseDashboardResponse.ProjectCard.builder()
                    .projectCode(p.getProjectCode())
                    .title(p.getTitle())
                    .summary(p.getDescription())
                    .department(p.getTeacher().getDepartment())
                    .supervisor("Prof. " + p.getTeacher().getName())
                    .tags(p.getTags() != null ? p.getTags() : List.of())
                    .team(teamNames)
                    .year(p.getAcademicYear() != null ? p.getAcademicYear() : 2025)
                    .likes(p.getLikesCount() != null ? p.getLikesCount() : 0)
                    .isExcellent(Boolean.TRUE.equals(p.getIsExcellent()))
                    .cover(p.getPosterUrl())
                    .build();
            })
            .toList();

        return Result.success("Showcase dashboard fetched", ShowcaseDashboardResponse.builder()
            .availableYears(availableYears)
            .projects(projectCards)
            .build());
    }

    @Transactional
    public Result<Void> inviteInterview(Long accountId, Long applicationId, InterviewInviteRequest request) {
        Teacher teacher = getTeacherByAccount(accountId);
        Application application = getTeacherOwnedApplication(teacher.getTeacherId(), applicationId);
        if (Boolean.TRUE.equals(application.getSecondRoundApplication())) {
            return Result.failure(400, "Second-round applications skip the interview stage");
        }
        List<String> slots = sanitizeSlots(request.getSlots());
        if (slots.size() < 2) {
            return Result.failure(400, "At least two candidate interview slots are required");
        }

        application.setInterviewSlots(slots);
        application.setSelectedInterviewSlot(null);
        application.setStatus(ApplicationStatus.PENDING);
        application.setInterviewAccepted(null);
        applicationRepository.save(application);
        return Result.success("Interview invitation sent", null);
    }

    @Transactional
    public Result<Void> issueOffers(Long accountId, OfferBatchRequest request) {
        Account account = getAccount(accountId);
        Project project = projectRepository.findById(request.getProjectCode())
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        boolean teacherOwner = account.getTeacher() != null && Objects.equals(project.getTeacher().getTeacherId(), account.getTeacher().getTeacherId());
        boolean delegatedReviewer = Objects.equals(project.getDelegatedReviewerAccountId(), accountId);
        if (!teacherOwner && !delegatedReviewer) {
            return Result.failure(403, "You can only manage your own delegated second-round projects");
        }

        List<Application> projectApplications = applicationRepository.findByProjectProjectCode(project.getProjectCode());
        var applicationMap = projectApplications.stream()
            .collect(Collectors.toMap(Application::getApplicationId, application -> application));

        Set<Long> offerIds = new HashSet<>(optionalList(request.getOfferApplicationIds()));
        Set<Long> rejectIds = new HashSet<>(optionalList(request.getRejectApplicationIds()));
        if (!optionalList(request.getWaitlistApplicationIds()).isEmpty()) {
            return Result.failure(400, "Waiting list is not supported in the current workflow");
        }
        if (!isDisjoint(offerIds, Set.of(), rejectIds)) {
            return Result.failure(400, "The same application cannot appear in multiple decision lists");
        }

        int activeOfferCount = (int) projectApplications.stream().filter(this::isActiveOffer).count();
        int requestedNewOffers = (int) offerIds.stream()
            .map(applicationMap::get)
            .filter(Objects::nonNull)
            .filter(application -> !isActiveOffer(application))
            .count();
        int offerLimit = calculateOfferLimit(project.getCapacity());
        if (activeOfferCount + requestedNewOffers > offerLimit) {
            return Result.failure(400, "Offer count exceeds the 1.2x over-booking limit");
        }

        for (Long applicationId : offerIds) {
            Application application = applicationMap.get(applicationId);
            if (application == null) {
                return Result.failure(400, "Offer application does not belong to this project");
            }
            if (!Boolean.TRUE.equals(application.getSecondRoundApplication()) && !Boolean.TRUE.equals(application.getInterviewAccepted())) {
                return Result.failure(400, "Only applicants who accepted an interview slot can receive an offer");
            }
            if (Boolean.TRUE.equals(application.getSecondRoundApplication())) {
                application.setStatus(ApplicationStatus.ACCEPTED);
                application.setWaitingRank(null);
                application.setOfferExpireAt(null);
                applicationRepository.save(application);
                createOrUpdateMember(application);
                rejectOtherApplications(application.getStudent().getStudentId(), application.getApplicationId());
                syncProjectMemberCount(application.getProject().getProjectCode());
            } else {
                application.setStatus(ApplicationStatus.PROVISIONAL_ACCEPTED);
                application.setWaitingRank(null);
                application.setOfferExpireAt(LocalDateTime.now().plusHours(48));
            }
        }

        for (Long applicationId : rejectIds) {
            Application application = applicationMap.get(applicationId);
            if (application == null) {
                return Result.failure(400, "Rejected application does not belong to this project");
            }
            if (application.getInterviewAccepted() == null) {
                return Result.failure(400, "Please wait for the student to respond to the interview before making a decision");
            }
            application.setStatus(ApplicationStatus.REJECTED);
            application.setWaitingRank(null);
            application.setOfferExpireAt(null);
        }

        applicationRepository.saveAll(projectApplications);
        return Result.success("Offer decisions saved", null);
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
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = projectRepository.findById(projectCode).orElseThrow(() -> new IllegalArgumentException("Project not found"));
        if (!Objects.equals(project.getTeacher().getTeacherId(), teacher.getTeacherId())) {
            return Result.failure(403, "You can only request second round for your own project");
        }
        if (vacancyCount(project) <= 0) {
            return Result.failure(400, "Only projects with vacancies can request second round");
        }
        project.setSecondRoundRequested(true);
        project.setSecondRoundRequestedAt(LocalDateTime.now());
        projectRepository.save(project);
        return Result.success("Second-round request submitted to admin", null);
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
            .status(application.getStatus())
            .selectedResumeUrl(application.getSelectedResumeUrl())
            .coverLetter(application.getCoverLetter())
            .groupLeaderRequest(application.getIsGroupLeaderRequest())
            .assignedRole(application.getAssignedRole())
            .interviewSlots(application.getInterviewSlots())
            .selectedInterviewSlot(application.getSelectedInterviewSlot())
            .interviewAccepted(application.getInterviewAccepted())
            .waitingRank(application.getWaitingRank())
            .secondRoundApplication(Boolean.TRUE.equals(application.getSecondRoundApplication()))
            .specialApproval(Boolean.TRUE.equals(application.getSpecialApproval()))
            .specialRequestId(application.getSpecialRequestId())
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
            .joinTime(member.getJoinTime())
            .build();
    }

    private TeacherDashboardResponse.ProjectCard toTeacherProjectCard(Project project) {
        List<Application> applications = applicationRepository.findByProjectProjectCode(project.getProjectCode());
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
            .status(application.getStatus())
            .assignedRole(application.getAssignedRole())
            .waitingRank(application.getWaitingRank())
            .offerExpireAt(application.getOfferExpireAt())
            .applyTime(application.getApplyTime())
            .selectedResumeUrl(application.getSelectedResumeUrl())
            .coverLetter(application.getCoverLetter())
            .interviewSlots(application.getInterviewSlots())
            .selectedInterviewSlot(application.getSelectedInterviewSlot())
            .interviewAccepted(application.getInterviewAccepted())
            .secondRoundApplication(Boolean.TRUE.equals(application.getSecondRoundApplication()))
            .specialApproval(Boolean.TRUE.equals(application.getSpecialApproval()))
            .specialRequestId(application.getSpecialRequestId())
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
                        .sorted(Comparator.comparing(Application::getApplyTime).reversed())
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

    private boolean isEligibleSecondRoundProject(Project project) {
        return Boolean.TRUE.equals(project.getSecondRoundRequested()) && vacancyCount(project) > 0;
    }

    private Comparator<Project> studentProjectComparator(Student student, RecommendationPolicy policy) {
        Comparator<Project> defaultComparator = Comparator
            .comparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Project::getProjectCode, Comparator.nullsLast(String::compareTo));
        if (policy == RecommendationPolicy.INTERDISCIPLINARY_HORIZON_BROADENING) {
            return Comparator
                .comparingInt(this::vacancyCount)
                .reversed()
                .thenComparing(defaultComparator);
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

    private void rejectOtherApplications(Long studentId, Long acceptedApplicationId) {
        List<Application> applications = applicationRepository.findByStudentStudentId(studentId);
        for (Application application : applications) {
            if (Objects.equals(application.getApplicationId(), acceptedApplicationId)) {
                continue;
            }
            if (!Set.of(ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN).contains(application.getStatus())) {
                application.setStatus(ApplicationStatus.REJECTED);
                application.setOfferExpireAt(null);
                application.setWaitingRank(null);
                application.setInterviewSlots(null);
                application.setSelectedInterviewSlot(null);
                application.setInterviewAccepted(null);
            }
        }
        applicationRepository.saveAll(applications);
    }

    private void createOrUpdateMember(Application application) {
        Optional<ProjectMember> existingMember = projectMemberRepository.findByStudentStudentId(application.getStudent().getStudentId()).stream()
            .filter(member -> member.getProject().getProjectCode().equals(application.getProject().getProjectCode()))
            .findFirst();

        ProjectMember member = existingMember.orElseGet(() -> ProjectMember.builder()
            .project(application.getProject())
            .student(application.getStudent())
            .joinTime(LocalDateTime.now())
            .build());
        member.setRole(application.getAssignedRole() == null ? ProjectMemberRole.MEMBER : application.getAssignedRole());
        projectMemberRepository.save(member);
    }

    private void syncProjectMemberCount(String projectCode) {
        Project project = projectRepository.findById(projectCode).orElseThrow();
        int memberCount = projectMemberRepository.findByProjectProjectCode(projectCode).size();
        project.setCurrentMembers(memberCount);
        projectRepository.save(project);
    }

    private boolean isActiveOffer(Application application) {
        return application.getStatus() == ApplicationStatus.PROVISIONAL_ACCEPTED || application.getStatus() == ApplicationStatus.ACCEPTED;
    }

    private boolean isTerminalForStudent(Application application) {
        return Set.of(ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN).contains(application.getStatus());
    }

    private int calculateOfferLimit(Integer capacity) {
        return (int) Math.floor((capacity == null ? 0 : capacity) * 1.2d);
    }

    private int countWords(String value) {
        if (value == null || value.isBlank()) {
            return 0;
        }
        return value.trim().split("\\s+").length;
    }

    private boolean canStudentSeeTeacherContact(Teacher teacher, boolean joined) {
        if (joined) {
            return true;
        }
        if (teacher.getPrivacySettings() == null) {
            return false;
        }
        // The seeded data stores visibility in a map; `show_email=true` is treated as the immediate-visibility flag.
        return Boolean.TRUE.equals(teacher.getPrivacySettings().get("show_email"));
    }

    private boolean matchesKeyword(Project project, String keyword) {
        if (isBlank(keyword)) {
            return true;
        }
        return containsIgnoreCase(project.getTitle(), keyword)
            || containsIgnoreCase(project.getDescription(), keyword)
            || containsIgnoreCase(joinText(project.getTags()), keyword)
            || containsIgnoreCase(joinText(project.getRequiredSkills()), keyword)
            || containsIgnoreCase(project.getTeacher().getName(), keyword);
    }

    private String joinText(List<String> values) {
        return values == null ? "" : String.join(" ", values);
    }

    private boolean containsIgnoreCase(String source, String target) {
        return source != null && target != null && source.toLowerCase(Locale.ROOT).contains(target.toLowerCase(Locale.ROOT));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private List<Long> optionalList(List<Long> values) {
        return values == null ? List.of() : values;
    }

    private List<String> optionalStringList(List<String> values) {
        return values == null ? List.of() : values;
    }

    private boolean isDisjoint(Set<Long> first, Set<Long> second, Set<Long> third) {
        Set<Long> merged = new HashSet<>();
        merged.addAll(first);
        merged.addAll(second);
        merged.addAll(third);
        return merged.size() == first.size() + second.size() + third.size();
    }

    private List<String> sanitizeSlots(List<String> slots) {
        if (slots == null) {
            return List.of();
        }
        return slots.stream().filter(Objects::nonNull).map(String::trim).filter(value -> !value.isBlank()).distinct().toList();
    }

    private void ensureStudentHasNoConfirmedOffer(Long studentId) {
        if (!projectMemberRepository.findByStudentStudentId(studentId).isEmpty()) {
            throw new IllegalArgumentException("This student has already confirmed a project");
        }
    }

    private Student getStudentByAccount(Long accountId) {
        Account account = getStudentAccount(accountId);
        return account.getStudent();
    }

    private Account getStudentAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.STUDENT || account.getStudent() == null) {
            throw new IllegalArgumentException("Current account is not a student");
        }
        return account;
    }

    private Teacher getTeacherByAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.TEACHER || account.getTeacher() == null) {
            throw new IllegalArgumentException("Current account is not a teacher");
        }
        return account.getTeacher();
    }

    private Account getAccount(Long accountId) {
        return accountRepository.findById(accountId)
            .orElseThrow(() -> new IllegalArgumentException("Account not found"));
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

    private Application getStudentOwnedApplication(Long studentId, Long applicationId) {
        return applicationRepository.findById(applicationId)
            .filter(application -> Objects.equals(application.getStudent().getStudentId(), studentId))
            .orElseThrow(() -> new IllegalArgumentException("Application not found"));
    }

    private Application getTeacherOwnedApplication(Long teacherId, Long applicationId) {
        return applicationRepository.findById(applicationId)
            .filter(application -> Objects.equals(application.getTeacher().getTeacherId(), teacherId))
            .orElseThrow(() -> new IllegalArgumentException("Application not found"));
    }

    private SystemPolicySettings getSettings() {
        return systemPolicySettingsRepository.findById(1L).orElseGet(() -> systemPolicySettingsRepository.save(
            SystemPolicySettings.builder().settingsId(1L).recommendationPolicy(RecommendationPolicy.DEFAULT).build()
        ));
    }
}
