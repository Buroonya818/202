package com.cpt202.backend.module8.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.ClosureSurveyRequest;
import com.cpt202.backend.dto.flow.PosterPublicationRequest;
import com.cpt202.backend.dto.flow.StudentProjectEvaluationRequest;
import com.cpt202.backend.dto.flow.StudentWorkspaceResponse;
import com.cpt202.backend.dto.flow.TeacherProjectEvaluationRequest;
import com.cpt202.backend.dto.flow.TeacherWorkspaceProjectResponse;
import com.cpt202.backend.dto.flow.TeacherWorkspaceResponse;
import com.cpt202.backend.dto.flow.TerminationDecisionRequest;
import com.cpt202.backend.dto.flow.TerminationRequest;
import com.cpt202.backend.dto.flow.WorkspaceArtifactResponse;
import com.cpt202.backend.dto.flow.WorkspaceClosureResponse;
import com.cpt202.backend.dto.flow.WorkspaceEvaluationResponse;
import com.cpt202.backend.dto.flow.WorkspaceSummaryRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Evaluation;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectArtifact;
import com.cpt202.backend.entity.ProjectClosure;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectArtifactStatus;
import com.cpt202.backend.enums.ProjectArtifactType;
import com.cpt202.backend.enums.ProjectClosureStatus;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.EvaluationRepository;
import com.cpt202.backend.repository.ProjectArtifactRepository;
import com.cpt202.backend.repository.ProjectClosureRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.cpt202.backend.shared.service.ApplicationMembershipSupportService;
import com.cpt202.backend.shared.service.OperationLogService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Comparator;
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
public class WorkspaceService {

    private static final String WITHDRAWN_AFTER_APPROVED_EXIT = "WITHDRAWN_AFTER_APPROVED_EXIT";

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ApplicationRepository applicationRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final EvaluationRepository evaluationRepository;
    private final ProjectArtifactRepository projectArtifactRepository;
    private final ProjectClosureRepository projectClosureRepository;
    private final SystemPolicySettingsRepository systemPolicySettingsRepository;
    private final OperationLogService operationLogService;
    private final ApplicationMembershipSupportService applicationMembershipSupportService;

    @PersistenceContext
    private EntityManager entityManager;

    public WorkspaceService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ApplicationRepository applicationRepository,
        ProjectMemberRepository projectMemberRepository,
        EvaluationRepository evaluationRepository,
        ProjectArtifactRepository projectArtifactRepository,
        ProjectClosureRepository projectClosureRepository,
        SystemPolicySettingsRepository systemPolicySettingsRepository,
        OperationLogService operationLogService,
        ApplicationMembershipSupportService applicationMembershipSupportService
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.applicationRepository = applicationRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.evaluationRepository = evaluationRepository;
        this.projectArtifactRepository = projectArtifactRepository;
        this.projectClosureRepository = projectClosureRepository;
        this.systemPolicySettingsRepository = systemPolicySettingsRepository;
        this.operationLogService = operationLogService;
        this.applicationMembershipSupportService = applicationMembershipSupportService;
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

    @Transactional
    public Result<Void> requestProjectTermination(
        Long accountId,
        Long memberId,
        TerminationRequest body,
        HttpServletRequest request
    ) {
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
    public Result<Void> selectFinalWorkspaceArtifact(
        Long accountId,
        String projectCode,
        Long artifactId,
        HttpServletRequest request
    ) {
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
    public Result<Void> saveWorkspaceClosureSurvey(
        Long accountId,
        String projectCode,
        ClosureSurveyRequest body,
        HttpServletRequest request
    ) {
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
    public Result<Void> decideProjectTermination(
        Long accountId,
        Long memberId,
        TerminationDecisionRequest body,
        HttpServletRequest request
    ) {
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
            applicationMembershipSupportService.syncProjectMemberCount(projectCode);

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
            .applicationId(resolveWorkspaceApplicationId(member))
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
            .studentRating(evaluation == null ? null : evaluation.getStudentRating())
            .studentReview(evaluation == null ? null : evaluation.getStudentReview())
            .studentSurvey(evaluation == null ? null : evaluation.getStudentSurvey())
            .teacherEvaluated(evaluation != null && Boolean.TRUE.equals(evaluation.getIsTeacherEvaluated()))
            .teacherAdvice(evaluation == null ? null : evaluation.getTeacherAdvice())
            .teacherSurvey(evaluation == null ? null : evaluation.getTeacherSurvey())
            .build();
    }

    private Long resolveWorkspaceApplicationId(ProjectMember member) {
        if (member == null || member.getProject() == null || member.getStudent() == null) {
            return null;
        }
        Long studentId = member.getStudent().getStudentId();
        return applicationRepository.findByProjectProjectCode(member.getProject().getProjectCode()).stream()
            .filter(application -> application.getStudent() != null && Objects.equals(application.getStudent().getStudentId(), studentId))
            .filter(application -> application.getStatus() == ApplicationStatus.ACCEPTED || application.getStatus() == ApplicationStatus.PROVISIONAL_ACCEPTED)
            .sorted(Comparator.comparing(Application::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .map(Application::getApplicationId)
            .findFirst()
            .orElse(null);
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

    private Optional<Application> findAcceptedApplicationForMember(ProjectMember member) {
        return applicationRepository.findByStudentStudentId(member.getStudent().getStudentId()).stream()
            .filter(application -> application.getStatus() == ApplicationStatus.ACCEPTED)
            .filter(application -> application.getProject().getProjectCode().equals(member.getProject().getProjectCode()))
            .findFirst();
    }

    private String normalizeNullableText(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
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
        metadata.put("interviewSlots", interviewSlots == null ? application.getInterviewSlots() : interviewSlots);
        operationLogService.log(actorAccountId, actionType, String.valueOf(application.getApplicationId()), description, true, null, metadata);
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

    private SystemPolicySettings getSettings() {
        return systemPolicySettingsRepository.findAll().stream()
            .findFirst()
            .orElseGet(() -> systemPolicySettingsRepository.save(
                SystemPolicySettings.builder().recommendationPolicy(RecommendationPolicy.DEFAULT).build()
            ));
    }
}
