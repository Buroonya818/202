package com.cpt202.backend.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.AnswerProjectQuestionRequest;
import com.cpt202.backend.dto.flow.AssignRoleRequest;
import com.cpt202.backend.dto.flow.DelegateReviewerRequest;
import com.cpt202.backend.dto.flow.ClosureSurveyRequest;
import com.cpt202.backend.dto.flow.FlowNotificationResponse;
import com.cpt202.backend.dto.flow.InterviewInviteRequest;
import com.cpt202.backend.dto.flow.InterviewResponseRequest;
import com.cpt202.backend.dto.flow.OfferBatchRequest;
import com.cpt202.backend.dto.flow.OfferDecisionRequest;
import com.cpt202.backend.dto.flow.BatchScheduleRequest;
import com.cpt202.backend.dto.flow.PosterPublicationRequest;
import com.cpt202.backend.dto.flow.PublishProjectRequest;
import com.cpt202.backend.dto.flow.ProjectDetailResponse;
import com.cpt202.backend.dto.flow.ProjectQuestionResponse;
import com.cpt202.backend.dto.flow.ShowcaseDashboardResponse;
import com.cpt202.backend.dto.flow.StudentApplicationsResponse;
import com.cpt202.backend.dto.flow.StudentApplicationSummaryResponse;
import com.cpt202.backend.dto.flow.StudentDashboardResponse;
import com.cpt202.backend.dto.flow.StudentDelegatedReviewsResponse;
import com.cpt202.backend.dto.flow.StudentMessagesResponse;
import com.cpt202.backend.dto.flow.StudentOverviewResponse;
import com.cpt202.backend.dto.flow.StudentProjectEvaluationRequest;
import com.cpt202.backend.dto.flow.StudentProjectsResponse;
import com.cpt202.backend.dto.flow.StudentWorkspaceResponse;
import com.cpt202.backend.dto.flow.SubmitApplicationRequest;
import com.cpt202.backend.dto.flow.SubmitProjectQuestionRequest;
import com.cpt202.backend.dto.flow.TeacherWorkspaceResponse;
import com.cpt202.backend.dto.flow.TeacherProjectEvaluationRequest;
import com.cpt202.backend.dto.flow.TeacherWorkspaceProjectResponse;
import com.cpt202.backend.dto.flow.TerminationDecisionRequest;
import com.cpt202.backend.dto.flow.TerminationRequest;
import com.cpt202.backend.dto.flow.TeacherDashboardResponse;
import com.cpt202.backend.dto.flow.WorkspaceArtifactResponse;
import com.cpt202.backend.dto.flow.WorkspaceClosureResponse;
import com.cpt202.backend.dto.flow.WorkspaceEvaluationResponse;
import com.cpt202.backend.dto.flow.WorkspaceSummaryRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Evaluation;
import com.cpt202.backend.entity.FavoriteProject;
import com.cpt202.backend.entity.OperationLog;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectArtifact;
import com.cpt202.backend.entity.ProjectClosure;
import com.cpt202.backend.entity.ProjectLike;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.ProjectQuestion;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationPhase;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectArtifactStatus;
import com.cpt202.backend.enums.ProjectArtifactType;
import com.cpt202.backend.enums.ProjectClosureStatus;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.EvaluationRepository;
import com.cpt202.backend.repository.FavoriteProjectRepository;
import com.cpt202.backend.repository.OperationLogRepository;
import com.cpt202.backend.repository.ProjectArtifactRepository;
import com.cpt202.backend.repository.ProjectClosureRepository;
import com.cpt202.backend.repository.ProjectLikeRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectQuestionRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.cpt202.backend.util.ResumeMetadataUtils;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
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
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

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
    private final ProjectLikeRepository projectLikeRepository;
    private final ProjectQuestionRepository projectQuestionRepository;
    private final SystemPolicySettingsRepository systemPolicySettingsRepository;
    private final OperationLogRepository operationLogRepository;
    private final EvaluationRepository evaluationRepository;
    private final ProjectArtifactRepository projectArtifactRepository;
    private final ProjectClosureRepository projectClosureRepository;
    private final ActionRateLimitService actionRateLimitService;
    private final OperationLogService operationLogService;

    @PersistenceContext
    private EntityManager entityManager;

    public SelectionFlowService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ApplicationRepository applicationRepository,
        ProjectMemberRepository projectMemberRepository,
        FavoriteProjectRepository favoriteProjectRepository,
        ProjectLikeRepository projectLikeRepository,
        ProjectQuestionRepository projectQuestionRepository,
        SystemPolicySettingsRepository systemPolicySettingsRepository,
        OperationLogRepository operationLogRepository,
        EvaluationRepository evaluationRepository,
        ProjectArtifactRepository projectArtifactRepository,
        ProjectClosureRepository projectClosureRepository,
        ActionRateLimitService actionRateLimitService,
        OperationLogService operationLogService
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.applicationRepository = applicationRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.favoriteProjectRepository = favoriteProjectRepository;
        this.projectLikeRepository = projectLikeRepository;
        this.projectQuestionRepository = projectQuestionRepository;
        this.systemPolicySettingsRepository = systemPolicySettingsRepository;
        this.operationLogRepository = operationLogRepository;
        this.evaluationRepository = evaluationRepository;
        this.projectArtifactRepository = projectArtifactRepository;
        this.projectClosureRepository = projectClosureRepository;
        this.actionRateLimitService = actionRateLimitService;
        this.operationLogService = operationLogService;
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

    @Transactional(readOnly = true)
    public Result<StudentWorkspaceResponse> getStudentWorkspace(Long accountId) {
        Student student = getStudentByAccount(accountId);
        SystemPolicySettings settings = getSettings();
        List<ProjectMember> memberships = projectMemberRepository.findByStudentStudentId(student.getStudentId())
            .stream()
            .sorted(Comparator.comparing(ProjectMember::getJoinTime, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();

        int pendingTerminationCount = (int) memberships.stream()
            .filter(member -> member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION)
            .count();

        StudentWorkspaceResponse response = StudentWorkspaceResponse.builder()
            .summary(
                StudentWorkspaceResponse.WorkspaceSummary.builder()
                    .activeProjectCount(memberships.size())
                    .pendingTerminationCount(pendingTerminationCount)
                    .build()
            )
            .policy(
                StudentWorkspaceResponse.PolicySnapshot.builder()
                    .secondRoundEnabled(Boolean.TRUE.equals(settings.getSecondRoundEnabled()))
                    .recommendationPolicy(settings.getRecommendationPolicy())
                    .secondRoundInitializedAt(settings.getSecondRoundInitializedAt())
                    .build()
            )
            .activeProjects(memberships.stream().map(member -> toStudentWorkspaceCard(member, settings)).toList())
            .archivedProjects(List.of())
            .build();

        return Result.success("Student workspace fetched", response);
    }

    @Transactional(readOnly = true)
    public Result<TeacherWorkspaceResponse> getTeacherWorkspace(Long accountId) {
        Teacher teacher = getTeacherByAccount(accountId);
        SystemPolicySettings settings = getSettings();
        List<Project> projects = projectRepository.findByTeacherTeacherId(teacher.getTeacherId()).stream()
            .sorted(Comparator.comparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
        List<ProjectMember> members = projects.stream()
            .flatMap(project -> projectMemberRepository.findByProjectProjectCode(project.getProjectCode()).stream())
            .sorted(Comparator
                .comparing((ProjectMember member) -> member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION ? 0 : 1)
                .thenComparing(ProjectMember::getJoinTime, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
        List<TeacherWorkspaceResponse.ProjectWorkspaceCard> projectCards = projects.stream()
            .map(this::toTeacherWorkspaceProjectCard)
            .toList();

        int pendingTerminationCount = (int) members.stream()
            .filter(member -> member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION)
            .count();
        int evaluationOpenCount = (int) projectCards.stream()
            .filter(TeacherWorkspaceResponse.ProjectWorkspaceCard::evaluationOpen)
            .count();
        int completedProjectCount = (int) projectCards.stream()
            .filter(TeacherWorkspaceResponse.ProjectWorkspaceCard::completed)
            .count();

        TeacherWorkspaceResponse response = TeacherWorkspaceResponse.builder()
            .summary(
                TeacherWorkspaceResponse.WorkspaceSummary.builder()
                    .activeMemberCount(members.size())
                    .pendingTerminationCount(pendingTerminationCount)
                    .projectCount(projectCards.size())
                    .evaluationOpenCount(evaluationOpenCount)
                    .completedProjectCount(completedProjectCount)
                    .build()
            )
            .policy(
                TeacherWorkspaceResponse.PolicySnapshot.builder()
                    .secondRoundEnabled(Boolean.TRUE.equals(settings.getSecondRoundEnabled()))
                    .recommendationPolicy(settings.getRecommendationPolicy())
                    .secondRoundInitializedAt(settings.getSecondRoundInitializedAt())
                    .build()
            )
            .projects(projectCards)
            .activeMembers(members.stream().map(member -> toTeacherWorkspaceCard(member, settings)).toList())
            .archivedMembers(List.of())
            .build();

        return Result.success("Teacher workspace fetched", response);
    }

    @Transactional
    public Result<WorkspaceArtifactResponse> uploadStudentWorkspaceArtifact(
        Long accountId,
        String projectCode,
        ProjectArtifactType artifactType,
        MultipartFile file,
        HttpServletRequest request
    ) {
        Account account = getStudentAccount(accountId);
        ProjectMember member = getActiveStudentProjectMember(account.getStudent().getStudentId(), projectCode);
        ProjectClosure closure = findOrCreateProjectClosure(member.getProject());
        ensureClosureOpenForArtifactChanges(closure);
        return saveWorkspaceArtifact(account, member.getProject(), artifactType, file, request, "STUDENT_WORKSPACE_ARTIFACT_UPLOADED");
    }

    @Transactional
    public Result<Void> uploadStudentWorkspacePoster(
        Long accountId,
        String projectCode,
        MultipartFile file,
        HttpServletRequest request
    ) {
        Account account = getStudentAccount(accountId);
        ProjectMember member = getActiveStudentProjectMember(account.getStudent().getStudentId(), projectCode);
        ProjectClosure closure = findOrCreateProjectClosure(member.getProject());
        ensureClosureOpenForArtifactChanges(closure);
        return saveWorkspacePoster(account, member.getProject(), closure, file, request, "STUDENT_WORKSPACE_POSTER_UPLOADED");
    }

    @Transactional
    public Result<Void> saveStudentWorkspaceSummary(
        Long accountId,
        String projectCode,
        WorkspaceSummaryRequest body,
        HttpServletRequest request
    ) {
        Account account = getStudentAccount(accountId);
        ProjectMember member = getActiveStudentProjectMember(account.getStudent().getStudentId(), projectCode);
        ProjectClosure closure = findOrCreateProjectClosure(member.getProject());
        ensureClosureOpenForArtifactChanges(closure);
        return saveWorkspaceSummary(account, member.getProject(), closure, body, request, "STUDENT_WORKSPACE_SUMMARY_SAVED");
    }

    @Transactional
    public Result<Void> submitStudentProjectEvaluation(
        Long accountId,
        String projectCode,
        StudentProjectEvaluationRequest body,
        HttpServletRequest request
    ) {
        Account account = getStudentAccount(accountId);
        ProjectMember member = getActiveStudentProjectMember(account.getStudent().getStudentId(), projectCode);
        ProjectClosure closure = projectClosureRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalArgumentException("Project closure has not been started"));
        if (closure.getClosureStatus() != ProjectClosureStatus.EVALUATION_OPEN) {
            return Result.failure(400, "Project evaluation is not open");
        }
        if (isEvaluationExempt(member)) {
            return Result.failure(400, "This member is exempt from project evaluation");
        }
        if (body == null || body.rating() == null || body.rating() < 1 || body.rating() > 5) {
            return Result.failure(400, "Teacher rating must be between 1 and 5");
        }
        String review = normalizeNullableText(body.review());
        if (review == null) {
            return Result.failure(400, "Written review is required");
        }

        Evaluation evaluation = findOrCreateEvaluation(member);
        evaluation.setStudentRating(body.rating());
        evaluation.setStudentReview(review);
        evaluation.setStudentSurvey(body.survey());
        evaluation.setIsStudentEvaluated(true);
        evaluationRepository.save(evaluation);
        operationLogService.log(accountId, "STUDENT_PROJECT_EVALUATION_SUBMITTED", projectCode, "Student submitted project evaluation", true, request);
        completeWorkspaceIfReady(closure, account);
        return Result.success("Student project evaluation submitted", null);
    }

    @Transactional(readOnly = true)
    public Result<TeacherWorkspaceProjectResponse> getTeacherWorkspaceProject(Long accountId, String projectCode) {
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = getTeacherOwnedProject(teacher.getTeacherId(), projectCode);
        return Result.success("Teacher workspace project fetched", toTeacherWorkspaceProjectResponse(project));
    }

    @Transactional
    public Result<WorkspaceArtifactResponse> uploadTeacherWorkspaceArtifact(
        Long accountId,
        String projectCode,
        ProjectArtifactType artifactType,
        MultipartFile file,
        HttpServletRequest request
    ) {
        Account account = getAccount(accountId);
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = getTeacherOwnedProject(teacher.getTeacherId(), projectCode);
        ProjectClosure closure = findOrCreateProjectClosure(project);
        ensureClosureOpenForArtifactChanges(closure);
        return saveWorkspaceArtifact(account, project, artifactType, file, request, "TEACHER_WORKSPACE_ARTIFACT_UPLOADED");
    }

    @Transactional
    public Result<Void> uploadTeacherWorkspacePoster(
        Long accountId,
        String projectCode,
        MultipartFile file,
        HttpServletRequest request
    ) {
        Account account = getAccount(accountId);
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = getTeacherOwnedProject(teacher.getTeacherId(), projectCode);
        ProjectClosure closure = findOrCreateProjectClosure(project);
        ensureClosureOpenForArtifactChanges(closure);
        return saveWorkspacePoster(account, project, closure, file, request, "TEACHER_WORKSPACE_POSTER_UPLOADED");
    }

    @Transactional
    public Result<Void> saveTeacherWorkspaceSummary(
        Long accountId,
        String projectCode,
        WorkspaceSummaryRequest body,
        HttpServletRequest request
    ) {
        Account account = getAccount(accountId);
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = getTeacherOwnedProject(teacher.getTeacherId(), projectCode);
        ProjectClosure closure = findOrCreateProjectClosure(project);
        ensureClosureOpenForArtifactChanges(closure);
        return saveWorkspaceSummary(account, project, closure, body, request, "TEACHER_WORKSPACE_SUMMARY_SAVED");
    }

    @Transactional
    public Result<Void> selectFinalWorkspaceArtifact(Long accountId, String projectCode, Long artifactId, HttpServletRequest request) {
        Account account = getAccount(accountId);
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = getTeacherOwnedProject(teacher.getTeacherId(), projectCode);
        ProjectClosure closure = findOrCreateProjectClosure(project);
        ensureClosureOpenForArtifactChanges(closure);
        ProjectArtifact selectedArtifact = projectArtifactRepository.findById(artifactId)
            .orElseThrow(() -> new IllegalArgumentException("Artifact not found"));
        if (!Objects.equals(selectedArtifact.getProject().getProjectCode(), projectCode)) {
            return Result.failure(400, "Artifact does not belong to this project");
        }

        List<ProjectArtifact> sameTypeArtifacts = projectArtifactRepository
            .findByProjectProjectCodeAndArtifactTypeOrderByCreatedAtDesc(projectCode, selectedArtifact.getArtifactType());
        for (ProjectArtifact artifact : sameTypeArtifacts) {
            if (Objects.equals(artifact.getArtifactId(), selectedArtifact.getArtifactId())) {
                artifact.setStatus(ProjectArtifactStatus.SELECTED);
            } else if (artifact.getStatus() == ProjectArtifactStatus.SELECTED || artifact.getStatus() == ProjectArtifactStatus.PUBLISHED) {
                artifact.setStatus(ProjectArtifactStatus.CANDIDATE);
            }
        }
        projectArtifactRepository.saveAll(sameTypeArtifacts);

        if (selectedArtifact.getArtifactType() == ProjectArtifactType.WORK) {
            closure.setFinalWorkArtifact(selectedArtifact);
        } else if (selectedArtifact.getArtifactType() == ProjectArtifactType.POSTER) {
            closure.setFinalPosterArtifact(selectedArtifact);
            closure.setPosterUrl(selectedArtifact.getFileUrl());
            closure.setPosterOriginalFilename(selectedArtifact.getOriginalFilename());
            closure.setPosterUpdatedBy(account);
            closure.setPosterUpdatedAt(LocalDateTime.now());
            closure.setPosterPublished(false);
            closure.setPosterPublishDecision(null);
        }
        projectClosureRepository.save(closure);
        operationLogService.log(accountId, "WORKSPACE_FINAL_ARTIFACT_SELECTED", projectCode, "Teacher selected final workspace artifact", true, request);
        return Result.success("Final artifact selected", null);
    }

    @Transactional
    public Result<Void> decideWorkspacePosterPublication(
        Long accountId,
        String projectCode,
        PosterPublicationRequest body,
        HttpServletRequest request
    ) {
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = getTeacherOwnedProject(teacher.getTeacherId(), projectCode);
        ProjectClosure closure = findOrCreateProjectClosure(project);
        ensureClosureOpenForArtifactChanges(closure);
        if (body == null || body.publish() == null) {
            return Result.failure(400, "Poster publication decision is required");
        }

        if (isBlank(closure.getPosterUrl())) {
            return Result.failure(400, "A final poster must be uploaded before completing the project outcome decision");
        }

        if (Boolean.TRUE.equals(body.publish())) {
            closure.setPosterPublishDecision(true);
            closure.setPosterPublished(true);
            project.setPosterUrl(closure.getPosterUrl());
        } else {
            ProjectArtifact finalPoster = closure.getFinalPosterArtifact();
            if (finalPoster != null && finalPoster.getStatus() == ProjectArtifactStatus.PUBLISHED) {
                finalPoster.setStatus(ProjectArtifactStatus.SELECTED);
                projectArtifactRepository.save(finalPoster);
            }
            closure.setPosterPublishDecision(false);
            closure.setPosterPublished(false);
            project.setPosterUrl(null);
        }
        closure.setClosureStatus(ProjectClosureStatus.EVALUATION_OPEN);
        if (closure.getEvaluationOpenedAt() == null) {
            closure.setEvaluationOpenedAt(LocalDateTime.now());
        }
        projectRepository.save(project);
        projectClosureRepository.save(closure);
        operationLogService.log(accountId, "WORKSPACE_POSTER_PUBLICATION_DECIDED", projectCode, "Teacher decided poster publication", true, request);
        return Result.success("Poster publication decision saved", null);
    }

    @Transactional
    public Result<Void> saveWorkspaceClosureSurvey(Long accountId, String projectCode, ClosureSurveyRequest body, HttpServletRequest request) {
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = getTeacherOwnedProject(teacher.getTeacherId(), projectCode);
        ProjectClosure closure = findOrCreateProjectClosure(project);
        if (closure.getClosureStatus() == ProjectClosureStatus.COMPLETED) {
            return Result.failure(400, "Completed projects cannot be edited");
        }
        closure.setTeacherSurvey(body == null ? null : body.survey());
        projectClosureRepository.save(closure);
        operationLogService.log(accountId, "WORKSPACE_CLOSURE_SURVEY_SAVED", projectCode, "Teacher saved workspace closure survey", true, request);
        return Result.success("Closure survey saved", null);
    }

    @Transactional
    public Result<Void> openWorkspaceEvaluationStage(Long accountId, String projectCode, HttpServletRequest request) {
        Account account = getAccount(accountId);
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = getTeacherOwnedProject(teacher.getTeacherId(), projectCode);
        ProjectClosure closure = findOrCreateProjectClosure(project);
        if (closure.getClosureStatus() == ProjectClosureStatus.COMPLETED) {
            return Result.failure(400, "Project is already completed");
        }
        if (closure.getClosureStatus() == ProjectClosureStatus.EVALUATION_OPEN) {
            return Result.success("Workspace evaluation stage is already open", null);
        }

        String blocker = resolveEvaluationStageBlocker(project, closure);
        if (blocker != null) {
            return Result.failure(400, blocker);
        }
        closure.setClosureStatus(ProjectClosureStatus.EVALUATION_OPEN);
        if (closure.getEvaluationOpenedAt() == null) {
            closure.setEvaluationOpenedAt(LocalDateTime.now());
        }
        projectClosureRepository.save(closure);
        operationLogService.log(accountId, "WORKSPACE_EVALUATION_STAGE_OPENED", projectCode, "Teacher opened workspace evaluation stage", true, request);
        completeWorkspaceIfReady(closure, account);
        return Result.success("Workspace evaluation stage opened", null);
    }

    @Transactional
    public Result<Void> submitTeacherProjectEvaluation(
        Long accountId,
        String projectCode,
        Long memberId,
        TeacherProjectEvaluationRequest body,
        HttpServletRequest request
    ) {
        Account account = getAccount(accountId);
        Teacher teacher = getTeacherByAccount(accountId);
        getTeacherOwnedProject(teacher.getTeacherId(), projectCode);
        ProjectMember member = projectMemberRepository.findById(memberId)
            .orElseThrow(() -> new IllegalArgumentException("Project member not found"));
        if (!Objects.equals(member.getProject().getProjectCode(), projectCode)) {
            return Result.failure(400, "Member does not belong to this project");
        }
        if (member.getStatus() != ProjectMemberStatus.ACTIVE) {
            return Result.failure(400, "Only active members can be evaluated");
        }
        ProjectClosure closure = projectClosureRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalArgumentException("Project closure has not been started"));
        if (closure.getClosureStatus() != ProjectClosureStatus.EVALUATION_OPEN) {
            return Result.failure(400, "Project evaluation is not open");
        }
        if (isEvaluationExempt(member)) {
            return Result.failure(400, "This member is exempt from project evaluation");
        }

        String advice = body == null ? null : normalizeNullableText(body.teacherAdvice());
        if (advice == null) {
            return Result.failure(400, "Teacher advice is required");
        }
        Evaluation evaluation = findOrCreateEvaluation(member);
        evaluation.setTeacherAdvice(advice);
        evaluation.setTeacherSurvey(body.survey());
        evaluation.setIsTeacherEvaluated(true);
        evaluationRepository.save(evaluation);
        operationLogService.log(accountId, "TEACHER_PROJECT_EVALUATION_SUBMITTED", String.valueOf(memberId), "Teacher submitted project member evaluation", true, request);
        completeWorkspaceIfReady(closure, account);
        return Result.success("Teacher project evaluation submitted", null);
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
        boolean secondRoundMode = isSecondRoundActive(settings, !hasAcceptedOffer);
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
            .filter(project -> !Boolean.TRUE.equals(snapshot.settings().getSecondRoundEnabled()) || isEligibleSecondRoundProject(project))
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
    public Result<ProjectDetailResponse> getProjectDetail(String projectCode) {
        Project project = projectRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalArgumentException("Project not found: " + projectCode));

        boolean contactVisible = canStudentSeeTeacherContact(project.getTeacher(), false);
        ProjectClosure closure = findProjectClosure(projectCode).orElse(null);
        boolean outcomePublished = closure != null
            && Boolean.TRUE.equals(closure.getPosterPublished())
            && !isBlank(closure.getPosterUrl());
        String outcomePosterUrl = outcomePublished ? closure.getPosterUrl() : project.getPosterUrl();
        String outcomeSummary = outcomePublished ? closure.getProjectSummary() : null;

        ProjectDetailResponse response = ProjectDetailResponse.builder()
            .projectCode(project.getProjectCode())
            .title(project.getTitle())
            .description(project.getDescription())
            .capacity(project.getCapacity())
            .currentMembers(project.getCurrentMembers())
            .raPositions(project.getRaPositions())
            .requiredSkills(project.getRequiredSkills())
            .tags(project.getTags())
            .posterUrl(outcomePosterUrl)
            .outcomePosterUrl(outcomePosterUrl)
            .outcomeSummary(outcomeSummary)
            .outcomePublished(outcomePublished || !isBlank(project.getPosterUrl()))
            .teacher(
                ProjectDetailResponse.TeacherDetail.builder()
                    .teacherId(project.getTeacher().getTeacherId())
                    .name(project.getTeacher().getName())
                    .department(project.getTeacher().getDepartment())
                    .email(contactVisible ? project.getTeacher().getEmail() : "Hidden until formal acceptance")
                    .profileSummary(project.getTeacher().getProfileSummary())
                    .avatarUrl(project.getTeacher().getAvatarUrl())
                    .build()
            )
            .build();

        return Result.success("Project detail fetched", response);
    }

    @Transactional(readOnly = true)
    public Result<List<ProjectQuestionResponse>> getProjectQuestions(String projectCode) {
        List<ProjectQuestionResponse> responses = projectQuestionRepository.findByProjectCodeOrderByCreatedAtDesc(projectCode).stream()
            .map(q -> ProjectQuestionResponse.builder()
                .id(q.getQuestionId())
                .question(q.getQuestion())
                .answer(q.getAnswer())
                .studentName(q.getStudentName())
                .teacherName(q.getTeacherName())
                .createdAt(q.getCreatedAt())
                .answeredAt(q.getAnsweredAt())
                .build())
            .toList();
        return Result.success("Project questions fetched", responses);
    }

    @Transactional
    public Result<Void> submitProjectQuestion(Long accountId, String projectCode, SubmitProjectQuestionRequest request) {
        Student student = getStudentByAccount(accountId);
        if (!projectRepository.existsById(projectCode)) {
            return Result.failure(404, "Project not found");
        }

        ProjectQuestion question = ProjectQuestion.builder()
            .projectCode(projectCode)
            .studentAccountId(accountId)
            .studentName(student.getName())
            .question(request.question())
            .build();

        projectQuestionRepository.save(question);
        return Result.success("Question submitted successfully", null);
    }

    @Transactional
    public Result<Void> answerProjectQuestion(Long accountId, String projectCode, Long questionId, AnswerProjectQuestionRequest request) {
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = projectRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));

        if (!Objects.equals(project.getTeacher().getTeacherId(), teacher.getTeacherId())) {
            return Result.failure(403, "You can only answer questions for your own projects");
        }

        ProjectQuestion question = projectQuestionRepository.findById(questionId)
            .filter(item -> Objects.equals(item.getProjectCode(), projectCode))
            .orElseThrow(() -> new IllegalArgumentException("Question not found"));

        String answer = normalizeNullableText(request.answer());
        if (answer == null) {
            return Result.failure(400, "Answer cannot be blank");
        }

        question.setAnswer(answer);
        question.setTeacherName(teacher.getName());
        question.setAnsweredAt(LocalDateTime.now());
        projectQuestionRepository.save(question);
        return Result.success("Answer submitted successfully", null);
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
        boolean secondRoundMode = isSecondRoundActive(settings, !hasActiveMembership);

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
            if (!isEligibleSecondRoundProject(project)) {
                return Result.failure(400, "This project is not open for second-round selection");
            }
            if (existingApplications.stream().anyMatch(application ->
                Boolean.TRUE.equals(application.getSecondRoundApplication())
            )) {
                return Result.failure(400, "Students can only submit one second-round preference");
            }
        } else if (occupiedApplicationCount >= MAX_ACTIVE_APPLICATIONS) {
            return Result.failure(400, "A student can only occupy 5 normal-round application slots at once");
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
        logFlowEvent(accountId, "APPLICATION_SUBMITTED", application, project, student.getName() + " submitted an application", null, null);

        return Result.success("Application submitted", null);
    }

    @Transactional
    public Result<Void> applyAllFavorites(Long accountId) {
        getStudentAccount(accountId);
        return Result.failure(410, "Favorite batch apply has been removed. Apply to projects one by one from the hall or favorites list.");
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
        application.setWithdrawnAt(LocalDateTime.now());
        application.setNote(STUDENT_WITHDRAWN);
        applicationRepository.save(application);
        operationLogService.log(accountId, "APPLICATION_WITHDRAWN", String.valueOf(applicationId), "Withdrew project application", true, request);
        logFlowEvent(accountId, "APPLICATION_WITHDRAWN", application, application.getProject(), student.getName() + " withdrew the application", null, null);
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
            .forEach(application -> {
                application.setStatus(ApplicationStatus.WITHDRAWN);
                application.setWithdrawnAt(LocalDateTime.now());
                application.setNote(STUDENT_WITHDRAWN);
                logFlowEvent(accountId, "APPLICATION_WITHDRAWN", application, application.getProject(), student.getName() + " withdrew the application", null, null);
            });
        applicationRepository.saveAll(applications);
        operationLogService.log(accountId, "APPLICATIONS_WITHDRAWN_ALL", student.getStudentId().toString(), "Withdrew all pending applications", true, request);
        return Result.success("All pending applications withdrawn", null);
    }

    @Transactional
    public Result<Void> requestProjectTermination(Long accountId, Long memberId, TerminationRequest body, HttpServletRequest request) {
        Student student = getStudentByAccount(accountId);
        if (Boolean.TRUE.equals(getSettings().getSecondRoundEnabled())) {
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
        Application acceptedApplication = findAcceptedApplicationForMember(member)
            .orElseThrow(() -> new IllegalArgumentException("Accepted application not found for this membership"));

        String reason = normalizeNullableText(body.getReason());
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

    @Transactional
    public Result<Void> decideProjectTermination(Long accountId, Long memberId, TerminationDecisionRequest body, HttpServletRequest request) {
        Teacher teacher = getTeacherByAccount(accountId);
        if (Boolean.TRUE.equals(getSettings().getSecondRoundEnabled())) {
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
        String feedback = normalizeNullableText(body.getFeedback());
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

        if (approved) {
            acceptedApplication.setStatus(ApplicationStatus.WITHDRAWN);
            acceptedApplication.setWithdrawnAt(LocalDateTime.now());
            acceptedApplication.setOfferExpireAt(null);
            acceptedApplication.setWaitingRank(null);
            acceptedApplication.setNote(WITHDRAWN_AFTER_APPROVED_EXIT);
            applicationRepository.save(acceptedApplication);

            String projectCode = member.getProject().getProjectCode();
            projectMemberRepository.delete(member);
            syncProjectMemberCount(projectCode);

            operationLogService.log(accountId, "PROJECT_TERMINATION_APPROVED", String.valueOf(memberId), "Teacher approved project termination", true, request, metadata);
            logFlowEvent(accountId, "PROJECT_TERMINATION_APPROVED", acceptedApplication, acceptedApplication.getProject(), teacher.getName() + " approved project termination", null, null);
            return Result.success("Termination approved", null);
        }

        member.setStatus(ProjectMemberStatus.ACTIVE);
        member.setTeacherFeedback(feedback);
        projectMemberRepository.save(member);

        operationLogService.log(accountId, "PROJECT_TERMINATION_REJECTED", String.valueOf(member.getMemberId()), "Teacher rejected project termination", true, request, metadata);
        logFlowEvent(accountId, "PROJECT_TERMINATION_REJECTED", acceptedApplication, member.getProject(), teacher.getName() + " rejected project termination", null, null);
        return Result.success("Termination rejected", null);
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
            logFlowEvent(accountId, "INTERVIEW_ACCEPTED", application, application.getProject(), student.getName() + " accepted the interview invitation", request.getSelectedSlot(), null);
        } else {
            application.setSelectedInterviewSlot(null);
            application.setInterviewAccepted(false);
            logFlowEvent(accountId, "INTERVIEW_DECLINED", application, application.getProject(), student.getName() + " declined the interview invitation", null, null);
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
            logFlowEvent(accountId, "OFFER_ACCEPTED", application, application.getProject(), student.getName() + " accepted the offer", application.getSelectedInterviewSlot(), null);
        } else {
            application.setStatus(ApplicationStatus.REJECTED);
            applicationRepository.save(application);
            logFlowEvent(accountId, "OFFER_REJECTED", application, application.getProject(), student.getName() + " rejected the offer", application.getSelectedInterviewSlot(), null);
        }

        syncProjectMemberCount(application.getProject().getProjectCode());
        return Result.success("Offer decision recorded", null);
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

    @Transactional(readOnly = true)
    public Result<ShowcaseDashboardResponse> getShowcaseDashboard(Long accountId, String keyword, Integer year) {
        Account account = getAccount(accountId);
        Set<String> likedProjectCodes = projectLikeRepository.findProjectCodesByAccountId(accountId).stream()
            .collect(Collectors.toSet());
        Map<String, ProjectClosure> closureByProjectCode = projectClosureRepository.findAll().stream()
            .collect(Collectors.toMap(ProjectClosure::getProjectCode, closure -> closure));
        List<Project> allProjects = projectRepository.findAll().stream()
            .filter(p -> isShowcaseVisibleProject(p, closureByProjectCode.get(p.getProjectCode())))
            .toList();

        List<Integer> availableYears = allProjects.stream()
            .map(Project::getAcademicYear)
            .filter(Objects::nonNull)
            .distinct()
            .sorted(Comparator.reverseOrder())
            .toList();

        Map<Integer, Set<String>> excellentProjectCodesByYear = allProjects.stream()
            .filter(project -> project.getAcademicYear() != null)
            .collect(Collectors.groupingBy(
                Project::getAcademicYear,
                Collectors.collectingAndThen(Collectors.toList(), this::calculateTopProjectCodes)
            ));

        List<ShowcaseDashboardResponse.ProjectCard> projectCards = allProjects.stream()
            .filter(p -> matchesKeyword(p, keyword))
            .filter(p -> year == null || Objects.equals(p.getAcademicYear(), year))
            .sorted(Comparator.comparing(Project::getLikesCount, Comparator.nullsLast(Comparator.reverseOrder())))
            .map(p -> {
                ProjectClosure closure = closureByProjectCode.get(p.getProjectCode());
                List<String> teamNames = projectMemberRepository.findByProjectProjectCode(p.getProjectCode()).stream()
                    .map(member -> member.getStudent().getName())
                    .filter(Objects::nonNull)
                    .toList();

                boolean liked = likedProjectCodes.contains(p.getProjectCode());
                boolean isExcellent = p.getAcademicYear() != null
                    && excellentProjectCodesByYear.getOrDefault(p.getAcademicYear(), Set.of()).contains(p.getProjectCode());

                return ShowcaseDashboardResponse.ProjectCard.builder()
                    .projectCode(p.getProjectCode())
                    .title(p.getTitle())
                    .summary(showcaseSummary(p, closure))
                    .department(p.getTeacher().getDepartment())
                    .supervisor("Prof. " + p.getTeacher().getName())
                    .tags(p.getTags() != null ? p.getTags() : List.of())
                    .team(teamNames)
                    .year(p.getAcademicYear() != null ? p.getAcademicYear() : 2025)
                    .likes(p.getLikesCount() != null ? p.getLikesCount() : 0)
                    .liked(liked)
                    .isExcellent(isExcellent)
                    .cover(showcasePosterUrl(p, closure))
                    .build();
            })
            .toList();

        if (account.getIdentity() != AccountIdentity.STUDENT && account.getIdentity() != AccountIdentity.TEACHER) {
            return Result.failure(403, "Only student or teacher accounts can view the showcase");
        }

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
        String slotValidationMessage = validateInterviewSlotRequest(request.getSlots());
        if (slotValidationMessage != null) {
            return Result.failure(400, slotValidationMessage);
        }
        List<String> slots = sanitizeSlots(request.getSlots());
        String processingStateMessage = validateTeacherProcessingState(application, "be scheduled again");
        if (processingStateMessage != null) {
            return Result.failure(400, processingStateMessage);
        }

        application.setInterviewSlots(slots);
        application.setSelectedInterviewSlot(null);
        application.setStatus(ApplicationStatus.PENDING);
        application.setInterviewAccepted(null);
        applicationRepository.save(application);
        logFlowEvent(accountId, "INTERVIEW_INVITED", application, application.getProject(), teacher.getName() + " sent an interview invitation", null, slots);
        return Result.success("Interview invitation sent", null);
    }

    @Transactional
    public Result<Void> batchScheduleInterviews(Long accountId, BatchScheduleRequest request, HttpServletRequest servletRequest) {
        Teacher teacher = getTeacherByAccount(accountId);
        List<Long> applicationIds = optionalList(request.applicationIds());
        if (applicationIds.isEmpty()) {
            return Result.failure(400, "At least one application must be selected");
        }
        String slotValidationMessage = validateInterviewSlotRequest(request.slots());
        if (slotValidationMessage != null) {
            return Result.failure(400, slotValidationMessage);
        }
        List<String> slots = sanitizeSlots(request.slots());
        String interviewMode = normalizeInterviewMode(request.mode());
        String interviewLocationOrLink = normalizeNullableText(request.locationOrLink());
        if ("online".equals(interviewMode) && isBlank(interviewLocationOrLink)) {
            return Result.failure(400, "Online interviews require a meeting link");
        }
        if ("offline".equals(interviewMode) && isBlank(interviewLocationOrLink)) {
            return Result.failure(400, "Offline interviews require a location");
        }

        for (Long applicationId : applicationIds) {
            Application application = getTeacherOwnedApplication(teacher.getTeacherId(), applicationId);
            if (Boolean.TRUE.equals(application.getSecondRoundApplication())) continue;
            String processingStateMessage = validateTeacherProcessingState(application, "be scheduled again");
            if (processingStateMessage != null) {
                return Result.failure(400, processingStateMessage);
            }

            application.setInterviewSlots(slots);
            application.setSelectedInterviewSlot(null);
            application.setStatus(ApplicationStatus.PENDING);
            application.setInterviewAccepted(null);
            application.setInterviewMode(interviewMode);
            application.setInterviewLocationOrLink(interviewLocationOrLink);
            applicationRepository.save(application);
            logFlowEvent(accountId, "INTERVIEW_INVITED", application, application.getProject(), teacher.getName() + " sent an interview invitation (Batch)", null, slots);
        }

        operationLogService.log(accountId, "INTERVIEW_BATCH_SCHEDULE", "Batch", "Issued interview invitations", true, servletRequest);
        return Result.success("Batch interview invitations sent", null);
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
    public Result<Void> issueOffers(Long accountId, OfferBatchRequest request, HttpServletRequest servletRequest) {
        Account account = getAccount(accountId);
        Project project = projectRepository.findById(request.getProjectCode())
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        boolean teacherOwner = account.getTeacher() != null && Objects.equals(project.getTeacher().getTeacherId(), account.getTeacher().getTeacherId());
        boolean delegatedReviewer = Objects.equals(project.getDelegatedReviewerAccountId(), accountId);
        if (!teacherOwner && !delegatedReviewer) {
            return Result.failure(403, "You can only manage your own delegated second-round projects");
        }

        List<Application> projectApplications = applicationRepository.findByProjectProjectCode(project.getProjectCode()).stream()
            .filter(this::isTeacherVisibleApplication)
            .toList();
        expireOverdueOffers(projectApplications);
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
            String processingStateMessage = validateTeacherProcessingState(application, "receive another offer");
            if (processingStateMessage != null) {
                return Result.failure(400, processingStateMessage);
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
                logFlowEvent(accountId, "OFFER_ISSUED", application, project, resolveActorName(account) + " directly accepted a second-round application", application.getSelectedInterviewSlot(), null);
            } else {
                application.setStatus(ApplicationStatus.PROVISIONAL_ACCEPTED);
                application.setWaitingRank(null);
                application.setOfferExpireAt(LocalDateTime.now().plusHours(48));
                logFlowEvent(accountId, "OFFER_ISSUED", application, project, resolveActorName(account) + " issued a provisional offer", application.getSelectedInterviewSlot(), null);
            }
        }

        for (Long applicationId : rejectIds) {
            Application application = applicationMap.get(applicationId);
            if (application == null) {
                return Result.failure(400, "Rejected application does not belong to this project");
            }
            String processingStateMessage = validateTeacherProcessingState(application, "be rejected now");
            if (processingStateMessage != null) {
                return Result.failure(400, processingStateMessage);
            }
            if (application.getInterviewSlots() != null && !application.getInterviewSlots().isEmpty() && application.getInterviewAccepted() == null) {
                return Result.failure(400, "Please wait for the student to respond to the interview before making a decision");
            }
            application.setStatus(ApplicationStatus.REJECTED);
            application.setWaitingRank(null);
            application.setOfferExpireAt(null);
            logFlowEvent(accountId, "APPLICATION_REJECTED", application, project, resolveActorName(account) + " rejected the application", application.getSelectedInterviewSlot(), null);
        }

        applicationRepository.saveAll(projectApplications);
        operationLogService.log(accountId, "FLOW_DECISION_BATCH", project.getProjectCode(), "Saved teacher offer decisions", true, servletRequest);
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
    public Result<Void> likeShowcaseProject(Long accountId, String projectCode) {
        Account account = getShowcaseLikeAccount(accountId);
        Project project = getCompletedShowcaseProject(projectCode);
        if (!projectLikeRepository.existsByAccountAccountIdAndProjectProjectCode(account.getAccountId(), projectCode)) {
            projectLikeRepository.save(ProjectLike.builder().account(account).project(project).build());
            project.setLikesCount(Math.toIntExact(projectLikeRepository.countByProjectProjectCode(projectCode)));
            projectRepository.save(project);
        }
        return Result.success("Project liked", null);
    }

    @Transactional
    public Result<Void> unlikeShowcaseProject(Long accountId, String projectCode) {
        Account account = getShowcaseLikeAccount(accountId);
        Project project = getCompletedShowcaseProject(projectCode);
        projectLikeRepository.deleteByAccountAccountIdAndProjectProjectCode(account.getAccountId(), projectCode);
        project.setLikesCount(Math.toIntExact(projectLikeRepository.countByProjectProjectCode(projectCode)));
        projectRepository.save(project);
        return Result.success("Project unliked", null);
    }

    private Account getShowcaseLikeAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.STUDENT && account.getIdentity() != AccountIdentity.TEACHER) {
            throw new IllegalArgumentException("Only student or teacher accounts can like showcase projects");
        }
        return account;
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
            .phase(resolveApplicationPhase(application))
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

    private StudentWorkspaceResponse.ProjectWorkspaceCard toStudentWorkspaceCard(ProjectMember member, SystemPolicySettings settings) {
        Project project = member.getProject();
        Teacher teacher = project.getTeacher();
        ProjectClosure closure = findProjectClosure(project.getProjectCode()).orElse(null);
        ProjectClosureStatus closureStatus = closureStatus(closure);
        return StudentWorkspaceResponse.ProjectWorkspaceCard.builder()
            .id(member.getMemberId())
            .memberId(member.getMemberId())
            .projectCode(project.getProjectCode())
            .title(project.getTitle())
            .description(project.getDescription())
            .teacher(teacher == null ? null : teacher.getName())
            .teacherName(teacher == null ? null : teacher.getName())
            .teacherDepartment(teacher == null ? null : teacher.getDepartment())
            .teacherEmail(teacher == null ? null : teacher.getEmail())
            .teacherAvatarUrl(teacher == null ? null : teacher.getAvatarUrl())
            .teacherProfileSummary(teacher == null ? null : teacher.getProfileSummary())
            .role(member.getRole())
            .memberStatus(member.getStatus())
            .projectStatus(project.getStatus())
            .joinTime(member.getJoinTime())
            .terminationReason(member.getTerminationReason())
            .teacherFeedback(member.getTeacherFeedback())
            .canRequestTermination(member.getStatus() == ProjectMemberStatus.ACTIVE && closureStatus == ProjectClosureStatus.OPEN && !Boolean.TRUE.equals(settings.getSecondRoundEnabled()))
            .closure(toWorkspaceClosureResponse(project, closure, true))
            .evaluation(toStudentWorkspaceEvaluationResponse(member))
            .build();
    }

    private TeacherWorkspaceResponse.MemberWorkspaceCard toTeacherWorkspaceCard(ProjectMember member, SystemPolicySettings settings) {
        Student student = member.getStudent();
        Project project = member.getProject();
        return TeacherWorkspaceResponse.MemberWorkspaceCard.builder()
            .id(member.getMemberId())
            .memberId(member.getMemberId())
            .studentId(student.getStudentId())
            .studentNo(student.getStudentNo())
            .studentName(student.getName())
            .department(student.getDepartment())
            .major(student.getMajor())
            .grade(student.getGrade())
            .projectCode(project.getProjectCode())
            .projectTitle(project.getTitle())
            .role(member.getRole())
            .status(member.getStatus())
            .joinTime(member.getJoinTime())
            .terminationReason(member.getTerminationReason())
            .teacherFeedback(member.getTeacherFeedback())
            .canDecideTermination(member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION && !Boolean.TRUE.equals(settings.getSecondRoundEnabled()))
            .evaluation(toTeacherWorkspaceEvaluationResponse(member))
            .build();
    }

    private TeacherWorkspaceResponse.ProjectWorkspaceCard toTeacherWorkspaceProjectCard(Project project) {
        ProjectClosure closure = findProjectClosure(project.getProjectCode()).orElse(null);
        ProjectClosureStatus status = closureStatus(closure);
        int pendingTerminationCount = (int) projectMemberRepository.findByProjectProjectCode(project.getProjectCode()).stream()
            .filter(member -> member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION)
            .count();
        return TeacherWorkspaceResponse.ProjectWorkspaceCard.builder()
            .projectCode(project.getProjectCode())
            .title(project.getTitle())
            .currentMembers(project.getCurrentMembers())
            .capacity(project.getCapacity())
            .projectStatus(project.getStatus())
            .closureStatus(status.name())
            .pendingTerminationCount(pendingTerminationCount)
            .evaluationOpen(status == ProjectClosureStatus.EVALUATION_OPEN)
            .completed(status == ProjectClosureStatus.COMPLETED || project.getStatus() == ProjectStatus.COMPLETED)
            .canManage(status != ProjectClosureStatus.COMPLETED)
            .build();
    }

    private TeacherWorkspaceProjectResponse toTeacherWorkspaceProjectResponse(Project project) {
        SystemPolicySettings settings = getSettings();
        List<TeacherWorkspaceResponse.MemberWorkspaceCard> teamMembers = projectMemberRepository.findByProjectProjectCode(project.getProjectCode()).stream()
            .sorted(Comparator
                .comparing((ProjectMember member) -> member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION ? 0 : 1)
                .thenComparing(ProjectMember::getJoinTime, Comparator.nullsLast(Comparator.reverseOrder())))
            .map(member -> toTeacherWorkspaceCard(member, settings))
            .toList();
        return TeacherWorkspaceProjectResponse.builder()
            .project(
                TeacherWorkspaceProjectResponse.ProjectHeader.builder()
                    .projectCode(project.getProjectCode())
                    .title(project.getTitle())
                    .description(project.getDescription())
                    .capacity(project.getCapacity())
                    .currentMembers(project.getCurrentMembers())
                    .status(project.getStatus())
                    .teacherName(project.getTeacher() == null ? null : project.getTeacher().getName())
                    .build()
            )
            .closure(toWorkspaceClosureResponse(project, findProjectClosure(project.getProjectCode()).orElse(null), false))
            .teamMembers(teamMembers)
            .build();
    }

    private WorkspaceArtifactResponse toWorkspaceArtifactResponse(ProjectArtifact artifact) {
        if (artifact == null) {
            return null;
        }
        ProjectClosure closure = findProjectClosure(artifact.getProject().getProjectCode()).orElse(null);
        return toWorkspaceArtifactResponse(artifact, closure);
    }

    private WorkspaceArtifactResponse toWorkspaceArtifactResponse(ProjectArtifact artifact, ProjectClosure closure) {
        if (artifact == null) {
            return null;
        }
        Account uploadedBy = artifact.getUploadedBy();
        return WorkspaceArtifactResponse.builder()
            .artifactId(artifact.getArtifactId())
            .projectCode(artifact.getProject() == null ? null : artifact.getProject().getProjectCode())
            .artifactType(artifact.getArtifactType())
            .fileUrl(artifact.getFileUrl())
            .originalFilename(artifact.getOriginalFilename())
            .uploadedByAccountId(uploadedBy == null ? null : uploadedBy.getAccountId())
            .uploadedByName(uploadedBy == null ? null : resolveActorName(uploadedBy))
            .uploadedByRole(artifact.getUploadedByRole())
            .status(artifact.getStatus())
            .createdAt(artifact.getCreatedAt())
            .finalArtifact(isFinalWorkspaceArtifact(artifact, closure))
            .build();
    }

    private WorkspaceClosureResponse toWorkspaceClosureResponse(ProjectClosure closure) {
        if (closure == null) {
            return null;
        }
        return toWorkspaceClosureResponse(closure.getProject(), closure, true);
    }

    private WorkspaceClosureResponse toWorkspaceClosureResponse(Project project, ProjectClosure closure) {
        return toWorkspaceClosureResponse(project, closure, true);
    }

    private WorkspaceClosureResponse toWorkspaceClosureResponse(Project project, ProjectClosure closure, boolean includeStudentEvaluationStats) {
        if (project == null && closure != null) {
            project = closure.getProject();
        }
        if (project == null) {
            return null;
        }
        ProjectClosureStatus status = closureStatus(closure);
        List<ProjectArtifact> artifacts = projectArtifactRepository.findByProjectProjectCodeOrderByCreatedAtDesc(project.getProjectCode());
        List<ProjectMember> members = projectMemberRepository.findByProjectProjectCode(project.getProjectCode());
        Set<Long> activeMemberIds = members.stream()
            .filter(member -> member.getStatus() == ProjectMemberStatus.ACTIVE)
            .filter(member -> !isEvaluationExempt(member))
            .map(ProjectMember::getMemberId)
            .collect(Collectors.toSet());
        List<Evaluation> evaluations = evaluationRepository.findByProjectMemberProjectProjectCode(project.getProjectCode());
        int studentEvaluationCompletedCount = (int) evaluations.stream()
            .filter(evaluation -> evaluation.getProjectMember() != null && activeMemberIds.contains(evaluation.getProjectMember().getMemberId()))
            .filter(evaluation -> Boolean.TRUE.equals(evaluation.getIsStudentEvaluated()))
            .count();
        int teacherEvaluationCompletedCount = (int) evaluations.stream()
            .filter(evaluation -> evaluation.getProjectMember() != null && activeMemberIds.contains(evaluation.getProjectMember().getMemberId()))
            .filter(evaluation -> Boolean.TRUE.equals(evaluation.getIsTeacherEvaluated()))
            .count();
        int pendingTerminationCount = (int) members.stream()
            .filter(member -> member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION)
            .count();
        boolean canOpenEvaluation = status == ProjectClosureStatus.OPEN && resolveEvaluationStageBlocker(project, closure) == null;

        return WorkspaceClosureResponse.builder()
            .projectCode(project.getProjectCode())
            .closureStatus(status)
            .finalWork(closure == null ? null : toWorkspaceArtifactResponse(closure.getFinalWorkArtifact(), closure))
            .finalPoster(closure == null ? null : toWorkspaceArtifactResponse(closure.getFinalPosterArtifact(), closure))
            .posterUrl(closure == null ? null : closure.getPosterUrl())
            .posterOriginalFilename(closure == null ? null : closure.getPosterOriginalFilename())
            .posterUpdatedByName(closure == null || closure.getPosterUpdatedBy() == null ? null : resolveActorName(closure.getPosterUpdatedBy()))
            .posterUpdatedAt(closure == null ? null : closure.getPosterUpdatedAt())
            .posterPublishDecision(closure == null ? null : closure.getPosterPublishDecision())
            .posterPublished(closure != null && Boolean.TRUE.equals(closure.getPosterPublished()))
            .projectSummary(closure == null ? null : closure.getProjectSummary())
            .summaryUpdatedByName(closure == null || closure.getSummaryUpdatedBy() == null ? null : resolveActorName(closure.getSummaryUpdatedBy()))
            .summaryUpdatedAt(closure == null ? null : closure.getSummaryUpdatedAt())
            .teacherSurvey(closure == null ? null : closure.getTeacherSurvey())
            .evaluationOpenedAt(closure == null ? null : closure.getEvaluationOpenedAt())
            .finalizedAt(closure == null ? null : closure.getFinalizedAt())
            .finalizedByName(closure == null || closure.getFinalizedBy() == null ? null : resolveActorName(closure.getFinalizedBy()))
            .workArtifacts(artifacts.stream()
                .filter(artifact -> artifact.getArtifactType() == ProjectArtifactType.WORK)
                .map(artifact -> toWorkspaceArtifactResponse(artifact, closure))
                .toList())
            .posterArtifacts(artifacts.stream()
                .filter(artifact -> artifact.getArtifactType() == ProjectArtifactType.POSTER)
                .map(artifact -> toWorkspaceArtifactResponse(artifact, closure))
                .toList())
            .activeMemberCount(activeMemberIds.size())
            .pendingTerminationCount(pendingTerminationCount)
            .studentEvaluationCompletedCount(includeStudentEvaluationStats ? studentEvaluationCompletedCount : 0)
            .teacherEvaluationCompletedCount(teacherEvaluationCompletedCount)
            .canUpload(status == ProjectClosureStatus.OPEN)
            .canOpenEvaluation(canOpenEvaluation)
            .canSubmitStudentEvaluation(status == ProjectClosureStatus.EVALUATION_OPEN)
            .canSubmitTeacherEvaluation(status == ProjectClosureStatus.EVALUATION_OPEN)
            .completed(status == ProjectClosureStatus.COMPLETED || project.getStatus() == ProjectStatus.COMPLETED)
            .build();
    }

    private WorkspaceEvaluationResponse toStudentWorkspaceEvaluationResponse(ProjectMember member) {
        Evaluation evaluation = evaluationRepository.findByProjectMemberMemberId(member.getMemberId()).orElse(null);
        return WorkspaceEvaluationResponse.builder()
            .studentEvaluated(evaluation != null && Boolean.TRUE.equals(evaluation.getIsStudentEvaluated()))
            .studentRating(null)
            .studentReview(null)
            .studentSurvey(null)
            .teacherEvaluated(evaluation != null && Boolean.TRUE.equals(evaluation.getIsTeacherEvaluated()))
            .teacherAdvice(evaluation == null ? null : evaluation.getTeacherAdvice())
            .teacherSurvey(evaluation == null ? null : evaluation.getTeacherSurvey())
            .build();
    }

    private WorkspaceEvaluationResponse toTeacherWorkspaceEvaluationResponse(ProjectMember member) {
        Evaluation evaluation = evaluationRepository.findByProjectMemberMemberId(member.getMemberId()).orElse(null);
        return WorkspaceEvaluationResponse.builder()
            .studentEvaluated(false)
            .studentRating(null)
            .studentReview(null)
            .studentSurvey(null)
            .teacherEvaluated(evaluation != null && Boolean.TRUE.equals(evaluation.getIsTeacherEvaluated()))
            .teacherAdvice(evaluation == null ? null : evaluation.getTeacherAdvice())
            .teacherSurvey(evaluation == null ? null : evaluation.getTeacherSurvey())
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
            .phase(resolveApplicationPhase(application))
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

    private ApplicationPhase resolveApplicationPhase(Application application) {
        if (application == null || application.getStatus() == null) {
            return ApplicationPhase.SUBMITTED;
        }

        return switch (application.getStatus()) {
            case WITHDRAWN -> ApplicationPhase.WITHDRAWN;
            case REJECTED -> ApplicationPhase.REJECTED;
            case ACCEPTED -> ApplicationPhase.ACCEPTED;
            case PROVISIONAL_ACCEPTED -> ApplicationPhase.OFFER_SENT;
            case PENDING -> resolvePendingApplicationPhase(application);
        };
    }

    private ApplicationPhase resolvePendingApplicationPhase(Application application) {
        if (Boolean.TRUE.equals(application.getSecondRoundApplication())) {
            return ApplicationPhase.SUBMITTED;
        }
        List<String> interviewSlots = application.getInterviewSlots();
        if (interviewSlots == null || interviewSlots.isEmpty()) {
            return ApplicationPhase.SUBMITTED;
        }
        if (Boolean.TRUE.equals(application.getInterviewAccepted())) {
            return ApplicationPhase.INTERVIEW_CONFIRMED;
        }
        if (Boolean.FALSE.equals(application.getInterviewAccepted())) {
            return ApplicationPhase.INTERVIEW_DECLINED;
        }
        return ApplicationPhase.INTERVIEW_INVITED;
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

    private boolean isEligibleSecondRoundProject(Project project) {
        return Boolean.TRUE.equals(project.getSecondRoundRequested()) && vacancyCount(project) > 0;
    }

    private boolean isSecondRoundActive(SystemPolicySettings settings, boolean eligibleStudent) {
        if (!Boolean.TRUE.equals(settings.getSecondRoundEnabled()) || !eligibleStudent) {
            return false;
        }
        LocalDateTime initializedAt = settings.getSecondRoundInitializedAt();
        return initializedAt != null && !initializedAt.isAfter(LocalDateTime.now());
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
        member.setStatus(ProjectMemberStatus.ACTIVE);
        member.setTerminationReason(null);
        member.setTeacherFeedback(null);
        projectMemberRepository.save(member);
    }

    private void syncProjectMemberCount(String projectCode) {
        Project project = projectRepository.findById(projectCode).orElseThrow();
        int memberCount = projectMemberRepository.findByProjectProjectCode(projectCode).size();
        project.setCurrentMembers(memberCount);
        projectRepository.save(project);
    }

    private Result<WorkspaceArtifactResponse> saveWorkspaceArtifact(
        Account account,
        Project project,
        ProjectArtifactType artifactType,
        MultipartFile file,
        HttpServletRequest request,
        String actionType
    ) {
        if (artifactType == null) {
            return Result.failure(400, "Artifact type is required");
        }
        if (file == null || file.isEmpty()) {
            return Result.failure(400, "Please select a file");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            return Result.failure(400, "File size exceeds 5MB limit");
        }

        String originalName = sanitizeOriginalFilename(file.getOriginalFilename());
        String safeProjectCode = sanitizePathSegment(project.getProjectCode());
        String safeName = artifactType.name().toLowerCase(Locale.ROOT)
            + "_"
            + account.getAccountId()
            + "_"
            + UUID.randomUUID()
            + resolveUploadExtension(originalName);

        try {
            Path uploadDir = Paths.get("uploads", "workspace", safeProjectCode);
            Files.createDirectories(uploadDir);
            Path targetPath = uploadDir.resolve(safeName);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            ProjectArtifact artifact = projectArtifactRepository.save(
                ProjectArtifact.builder()
                    .project(project)
                    .artifactType(artifactType)
                    .fileUrl("/uploads/workspace/" + safeProjectCode + "/" + safeName)
                    .originalFilename(originalName)
                    .uploadedBy(account)
                    .uploadedByRole(account.getIdentity())
                    .status(ProjectArtifactStatus.CANDIDATE)
                    .build()
            );
            operationLogService.log(account.getAccountId(), actionType, project.getProjectCode(), "Workspace artifact uploaded", true, request);
            return Result.success("Workspace artifact uploaded", toWorkspaceArtifactResponse(artifact));
        } catch (IOException exception) {
            return Result.failure(500, "Workspace artifact upload failed");
        }
    }

    private Result<Void> saveWorkspacePoster(
        Account account,
        Project project,
        ProjectClosure closure,
        MultipartFile file,
        HttpServletRequest request,
        String actionType
    ) {
        if (file == null || file.isEmpty()) {
            return Result.failure(400, "Please select a file");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            return Result.failure(400, "File size exceeds 5MB limit");
        }

        String originalName = sanitizeOriginalFilename(file.getOriginalFilename());
        String safeProjectCode = sanitizePathSegment(project.getProjectCode());
        String safeName = "poster_"
            + account.getAccountId()
            + "_"
            + UUID.randomUUID()
            + resolveUploadExtension(originalName);

        try {
            Path uploadDir = Paths.get("uploads", "workspace", safeProjectCode);
            Files.createDirectories(uploadDir);
            Path targetPath = uploadDir.resolve(safeName);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            closure.setPosterUrl("/uploads/workspace/" + safeProjectCode + "/" + safeName);
            closure.setPosterOriginalFilename(originalName);
            closure.setFinalPosterArtifact(null);
            closure.setPosterUpdatedBy(account);
            closure.setPosterUpdatedAt(LocalDateTime.now());
            closure.setPosterPublished(false);
            closure.setPosterPublishDecision(null);
            projectClosureRepository.save(closure);
            operationLogService.log(account.getAccountId(), actionType, project.getProjectCode(), "Workspace poster uploaded", true, request);
            return Result.success("Workspace poster uploaded", null);
        } catch (IOException exception) {
            return Result.failure(500, "Workspace poster upload failed");
        }
    }

    private Result<Void> saveWorkspaceSummary(
        Account account,
        Project project,
        ProjectClosure closure,
        WorkspaceSummaryRequest body,
        HttpServletRequest request,
        String actionType
    ) {
        String summary = body == null ? null : normalizeNullableText(body.summary());
        if (summary != null && summary.length() > 300) {
            return Result.failure(400, "Project summary must be at most 300 characters");
        }
        closure.setProjectSummary(summary);
        closure.setSummaryUpdatedBy(account);
        closure.setSummaryUpdatedAt(LocalDateTime.now());
        projectClosureRepository.save(closure);
        operationLogService.log(account.getAccountId(), actionType, project.getProjectCode(), "Workspace project summary saved", true, request);
        return Result.success("Workspace project summary saved", null);
    }

    private Project getTeacherOwnedProject(Long teacherId, String projectCode) {
        Project project = projectRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        if (project.getTeacher() == null || !Objects.equals(project.getTeacher().getTeacherId(), teacherId)) {
            throw new IllegalArgumentException("You can only manage your own project");
        }
        return project;
    }

    private ProjectMember getActiveStudentProjectMember(Long studentId, String projectCode) {
        ProjectMember member = projectMemberRepository.findByStudentStudentId(studentId).stream()
            .filter(candidate -> Objects.equals(candidate.getProject().getProjectCode(), projectCode))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Project membership not found"));
        if (member.getStatus() != ProjectMemberStatus.ACTIVE) {
            throw new IllegalArgumentException("Only active project members can perform this action");
        }
        return member;
    }

    private Optional<ProjectClosure> findProjectClosure(String projectCode) {
        if (isBlank(projectCode)) {
            return Optional.empty();
        }
        return projectClosureRepository.findById(projectCode);
    }

    private ProjectClosure findOrCreateProjectClosure(Project project) {
        return projectClosureRepository.findById(project.getProjectCode()).orElseGet(() -> {
            ProjectClosure closure = ProjectClosure.builder()
                .project(project)
                .projectCode(project.getProjectCode())
                .closureStatus(ProjectClosureStatus.OPEN)
                .posterPublished(false)
                .build();
            entityManager.persist(closure);
            return closure;
        });
    }

    private ProjectClosureStatus closureStatus(ProjectClosure closure) {
        if (closure == null || closure.getClosureStatus() == null) {
            return ProjectClosureStatus.OPEN;
        }
        return closure.getClosureStatus();
    }

    private void ensureClosureOpenForArtifactChanges(ProjectClosure closure) {
        ProjectClosureStatus status = closureStatus(closure);
        if (status == ProjectClosureStatus.EVALUATION_OPEN || status == ProjectClosureStatus.COMPLETED) {
            throw new IllegalArgumentException("Workspace closure is locked");
        }
    }

    private Evaluation findOrCreateEvaluation(ProjectMember member) {
        return evaluationRepository.findByProjectMemberMemberId(member.getMemberId()).orElseGet(() ->
            evaluationRepository.save(
                Evaluation.builder()
                    .projectMember(member)
                    .isStudentEvaluated(false)
                    .isTeacherEvaluated(false)
                    .build()
            )
        );
    }

    private void completeWorkspaceIfReady(ProjectClosure closure, Account actor) {
        if (closureStatus(closure) != ProjectClosureStatus.EVALUATION_OPEN) {
            return;
        }
        Project project = closure.getProject();
        List<ProjectMember> activeMembers = activeProjectMembers(project).stream()
            .filter(member -> !isEvaluationExempt(member))
            .toList();
        if (activeMembers.isEmpty()) {
            return;
        }
        Map<Long, Evaluation> evaluationsByMemberId = evaluationRepository.findByProjectMemberProjectProjectCode(project.getProjectCode()).stream()
            .filter(evaluation -> evaluation.getProjectMember() != null)
            .collect(Collectors.toMap(
                evaluation -> evaluation.getProjectMember().getMemberId(),
                evaluation -> evaluation,
                (first, second) -> first
            ));
        boolean ready = activeMembers.stream().allMatch(member -> {
            Evaluation evaluation = evaluationsByMemberId.get(member.getMemberId());
            return evaluation != null
                && Boolean.TRUE.equals(evaluation.getIsStudentEvaluated())
                && Boolean.TRUE.equals(evaluation.getIsTeacherEvaluated());
        });
        if (!ready) {
            return;
        }

        closure.setClosureStatus(ProjectClosureStatus.COMPLETED);
        if (closure.getFinalizedAt() == null) {
            closure.setFinalizedAt(LocalDateTime.now());
        }
        closure.setFinalizedBy(actor);
        project.setStatus(ProjectStatus.COMPLETED);
        if (closure.getFinalWorkArtifact() != null) {
            project.setFinalOutcomePdf(closure.getFinalWorkArtifact().getFileUrl());
        }
        projectRepository.save(project);
        projectClosureRepository.save(closure);
    }

    private String resolveEvaluationStageBlocker(Project project, ProjectClosure closure) {
        List<ProjectMember> members = projectMemberRepository.findByProjectProjectCode(project.getProjectCode());
        boolean hasPendingTermination = members.stream()
            .anyMatch(member -> member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION);
        if (hasPendingTermination) {
            return "Pending exit requests must be resolved before evaluation can open";
        }
        if (closure == null || isBlank(closure.getPosterUrl())) {
            return "A final poster must be uploaded before evaluation can open";
        }
        return null;
    }

    private List<ProjectMember> activeProjectMembers(Project project) {
        return projectMemberRepository.findByProjectProjectCode(project.getProjectCode()).stream()
            .filter(member -> member.getStatus() == ProjectMemberStatus.ACTIVE)
            .sorted(Comparator.comparing(ProjectMember::getJoinTime, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
    }

    private boolean isEvaluationExempt(ProjectMember member) {
        return member != null
            && member.getStatus() == ProjectMemberStatus.ACTIVE
            && !isBlank(member.getTeacherFeedback());
    }

    private boolean isFinalWorkspaceArtifact(ProjectArtifact artifact, ProjectClosure closure) {
        if (artifact == null || closure == null) {
            return false;
        }
        return isSameArtifact(artifact, closure.getFinalWorkArtifact()) || isSameArtifact(artifact, closure.getFinalPosterArtifact());
    }

    private boolean isSameArtifact(ProjectArtifact first, ProjectArtifact second) {
        return first != null && second != null && Objects.equals(first.getArtifactId(), second.getArtifactId());
    }

    private String sanitizeOriginalFilename(String originalFilename) {
        if (isBlank(originalFilename)) {
            return "workspace-artifact";
        }
        String normalized = originalFilename.replace("\\", "/");
        String filename = normalized.substring(normalized.lastIndexOf("/") + 1).trim();
        return filename.isBlank() ? "workspace-artifact" : filename;
    }

    private String sanitizePathSegment(String value) {
        if (isBlank(value)) {
            return "workspace";
        }
        String sanitized = value.replaceAll("[^A-Za-z0-9._-]", "_");
        return sanitized.isBlank() ? "workspace" : sanitized;
    }

    private String resolveUploadExtension(String originalName) {
        if (isBlank(originalName)) {
            return ".bin";
        }
        int dotIndex = originalName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == originalName.length() - 1) {
            return ".bin";
        }
        String extension = originalName.substring(dotIndex).toLowerCase(Locale.ROOT);
        if (extension.length() > 12 || !extension.matches("\\.[a-z0-9]+")) {
            return ".bin";
        }
        return extension;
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

    private Optional<Application> findAcceptedApplicationForMember(ProjectMember member) {
        return applicationRepository.findByStudentStudentId(member.getStudent().getStudentId()).stream()
            .filter(application -> application.getStatus() == ApplicationStatus.ACCEPTED)
            .filter(application -> application.getProject().getProjectCode().equals(member.getProject().getProjectCode()))
            .findFirst();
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

    private String normalizeInterviewMode(String mode) {
        if (isBlank(mode)) {
            return "online";
        }
        String normalized = mode.trim().toLowerCase(Locale.ROOT);
        if (!Set.of("online", "offline").contains(normalized)) {
            throw new IllegalArgumentException("Interview mode must be online or offline");
        }
        return normalized;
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

    private void logFlowEvent(Long actorAccountId, String actionType, Application application, Project project, String description, String selectedSlot, List<String> interviewSlots) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("applicationId", application.getApplicationId());
        metadata.put("projectCode", project.getProjectCode());
        metadata.put("projectTitle", project.getTitle());
        metadata.put("teacherId", application.getTeacher().getTeacherId());
        metadata.put("teacherName", application.getTeacher().getName());
        metadata.put("studentId", application.getStudent().getStudentId());
        metadata.put("studentName", application.getStudent().getName());
        metadata.put("selectedSlot", selectedSlot);
        metadata.put("interviewSlots", interviewSlots == null ? application.getInterviewSlots() : interviewSlots);
        operationLogService.log(actorAccountId, actionType, String.valueOf(application.getApplicationId()), description, true, null, metadata);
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

    private List<String> normalizeSlots(List<String> slots) {
        return optionalList(slots).stream()
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(value -> !value.isBlank())
            .map(value -> value.replace('T', ' '))
            .toList();
    }

    private List<String> sanitizeSlots(List<String> slots) {
        return normalizeSlots(slots).stream()
            .distinct()
            .sorted()
            .toList();
    }

    private String validateInterviewSlotRequest(List<String> slots) {
        List<String> normalizedSlots = normalizeSlots(slots);
        if (normalizedSlots.size() != new HashSet<>(normalizedSlots).size()) {
            return "Duplicate interview slots are not allowed";
        }
        if (normalizedSlots.size() > 5) {
            return "No more than 5 candidate interview slots are allowed";
        }
        if (normalizedSlots.size() < 2) {
            return "At least two candidate interview slots are required";
        }
        return null;
    }

    private String validateTeacherProcessingState(Application application, String actionDescription) {
        if (application == null || application.getStatus() == null) {
            return "Application not found";
        }
        return switch (application.getStatus()) {
            case PENDING -> null;
            case PROVISIONAL_ACCEPTED -> "This application is waiting for the student's offer response and cannot " + actionDescription;
            case ACCEPTED -> "Accepted applications cannot " + actionDescription;
            case REJECTED, WITHDRAWN -> "Closed applications cannot " + actionDescription;
        };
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

    private boolean isDisjoint(Set<Long> first, Set<Long> second, Set<Long> third) {
        Set<Long> merged = new HashSet<>();
        merged.addAll(first);
        merged.addAll(second);
        merged.addAll(third);
        return merged.size() == first.size() + second.size() + third.size();
    }

    private int countWords(String value) {
        if (isBlank(value)) {
            return 0;
        }
        return value.trim().split("\\s+").length;
    }

    private Set<String> calculateTopProjectCodes(List<Project> projects) {
        List<Project> sortedProjects = projects.stream()
            .sorted(Comparator.comparing(Project::getLikesCount, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
        int topCount = Math.max(1, (int) Math.ceil(sortedProjects.size() * 0.05d));
        return sortedProjects.stream()
            .limit(topCount)
            .map(Project::getProjectCode)
            .collect(Collectors.toSet());
    }

    private Account getShowcaseAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.STUDENT && account.getIdentity() != AccountIdentity.TEACHER) {
            throw new IllegalArgumentException("Student or teacher account required");
        }
        return account;
    }

    private Project getCompletedShowcaseProject(String projectCode) {
        Project project = projectRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        ProjectClosure closure = findProjectClosure(projectCode).orElse(null);
        if (!isShowcaseVisibleProject(project, closure)) {
            throw new IllegalArgumentException("Showcase project not found");
        }
        return project;
    }

    private boolean isShowcaseVisibleProject(Project project, ProjectClosure closure) {
        if (project == null || isBlank(showcasePosterUrl(project, closure))) {
            return false;
        }
        return project.getStatus() == ProjectStatus.COMPLETED
            || (closure != null && Boolean.TRUE.equals(closure.getPosterPublished()) && !isBlank(closure.getPosterUrl()));
    }

    private String showcasePosterUrl(Project project, ProjectClosure closure) {
        if (closure != null && Boolean.TRUE.equals(closure.getPosterPublished()) && !isBlank(closure.getPosterUrl())) {
            return closure.getPosterUrl();
        }
        return project == null ? null : project.getPosterUrl();
    }

    private String showcaseSummary(Project project, ProjectClosure closure) {
        if (closure != null && Boolean.TRUE.equals(closure.getPosterPublished()) && !isBlank(closure.getProjectSummary())) {
            return closure.getProjectSummary();
        }
        return project == null ? null : project.getDescription();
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

    private Application getStudentOwnedApplication(Long studentId, Long applicationId) {
        return applicationRepository.findByApplicationIdAndStudentStudentId(applicationId, studentId)
            .orElseThrow(() -> new IllegalArgumentException("Application not found"));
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

    private void ensureStudentHasNoConfirmedOffer(Long studentId) {
        if (applicationRepository.existsByStudentStudentIdAndStatus(studentId, ApplicationStatus.ACCEPTED)) {
            throw new IllegalArgumentException("You have already accepted an offer");
        }
    }
}
