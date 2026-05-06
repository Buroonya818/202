package com.cpt202.backend.module8.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.PosterPublicationRequest;
import com.cpt202.backend.dto.flow.WorkspaceSummaryRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectClosure;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.ProjectShowcaseProfile;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.PosterPublicationState;
import com.cpt202.backend.enums.ProjectClosureStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.repository.ProjectClosureRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.ProjectShowcaseProfileRepository;
import com.cpt202.backend.shared.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class WorkspaceOutcomeService {

    // 这里管“项目成果”这条线：poster、summary，以及老师最终选择公开或私有。
    private final ProjectRepository projectRepository;
    private final ProjectClosureRepository projectClosureRepository;
    private final ProjectShowcaseProfileRepository projectShowcaseProfileRepository;
    private final OperationLogService operationLogService;
    private final WorkspaceAccessService workspaceAccessService;
    private final WorkspaceClosureService workspaceClosureService;
    private final WorkspaceFileStorageService workspaceFileStorageService;

    public WorkspaceOutcomeService(
        ProjectRepository projectRepository,
        ProjectClosureRepository projectClosureRepository,
        ProjectShowcaseProfileRepository projectShowcaseProfileRepository,
        OperationLogService operationLogService,
        WorkspaceAccessService workspaceAccessService,
        WorkspaceClosureService workspaceClosureService,
        WorkspaceFileStorageService workspaceFileStorageService
    ) {
        this.projectRepository = projectRepository;
        this.projectClosureRepository = projectClosureRepository;
        this.projectShowcaseProfileRepository = projectShowcaseProfileRepository;
        this.operationLogService = operationLogService;
        this.workspaceAccessService = workspaceAccessService;
        this.workspaceClosureService = workspaceClosureService;
        this.workspaceFileStorageService = workspaceFileStorageService;
    }

    // 学生上传 poster，但最终写入的是整个项目共享的 closure。
    @Transactional
    public Result<Void> uploadStudentWorkspacePoster(
        Long accountId,
        String projectCode,
        MultipartFile file,
        HttpServletRequest request
    ) {
        Account account = workspaceAccessService.getStudentAccount(accountId);
        ProjectMember member = workspaceAccessService.getActiveStudentProjectMember(account.getStudent().getStudentId(), projectCode);
        ProjectClosure closure = workspaceClosureService.findOrCreateProjectClosure(member.getProject());
        workspaceClosureService.ensureClosureOpenForOutcomeChanges(closure);
        return saveWorkspacePoster(account, member.getProject(), closure, file, request, "STUDENT_WORKSPACE_POSTER_UPLOADED");
    }

    // 学生保存 summary。完成前学生和老师都可以覆盖同一份 summary。
    @Transactional
    public Result<Void> saveStudentWorkspaceSummary(
        Long accountId,
        String projectCode,
        WorkspaceSummaryRequest body,
        HttpServletRequest request
    ) {
        Account account = workspaceAccessService.getStudentAccount(accountId);
        ProjectMember member = workspaceAccessService.getActiveStudentProjectMember(account.getStudent().getStudentId(), projectCode);
        ProjectClosure closure = workspaceClosureService.findOrCreateProjectClosure(member.getProject());
        workspaceClosureService.ensureClosureOpenForOutcomeChanges(closure);
        return saveWorkspaceSummary(account, member.getProject(), closure, body, request, "STUDENT_WORKSPACE_SUMMARY_SAVED");
    }

    // 老师上传 poster，同样写到 ProjectClosure 上。
    @Transactional
    public Result<Void> uploadTeacherWorkspacePoster(
        Long accountId,
        String projectCode,
        MultipartFile file,
        HttpServletRequest request
    ) {
        Account account = workspaceAccessService.getAccount(accountId);
        Teacher teacher = workspaceAccessService.getTeacherByAccount(accountId);
        Project project = workspaceAccessService.getTeacherOwnedProject(teacher.getTeacherId(), projectCode);
        ProjectClosure closure = workspaceClosureService.findOrCreateProjectClosure(project);
        workspaceClosureService.ensureClosureOpenForOutcomeChanges(closure);
        return saveWorkspacePoster(account, project, closure, file, request, "TEACHER_WORKSPACE_POSTER_UPLOADED");
    }

    // 老师保存 summary，和学生 summary 是同一个字段。
    @Transactional
    public Result<Void> saveTeacherWorkspaceSummary(
        Long accountId,
        String projectCode,
        WorkspaceSummaryRequest body,
        HttpServletRequest request
    ) {
        Account account = workspaceAccessService.getAccount(accountId);
        Teacher teacher = workspaceAccessService.getTeacherByAccount(accountId);
        Project project = workspaceAccessService.getTeacherOwnedProject(teacher.getTeacherId(), projectCode);
        ProjectClosure closure = workspaceClosureService.findOrCreateProjectClosure(project);
        workspaceClosureService.ensureClosureOpenForOutcomeChanges(closure);
        return saveWorkspaceSummary(account, project, closure, body, request, "TEACHER_WORKSPACE_SUMMARY_SAVED");
    }

    // Workspace 最关键的状态转折：老师选择 Publish 或 Keep Private 后，项目进入 Completed。
    @Transactional
    public Result<Void> decideWorkspacePosterPublication(
        Long accountId,
        String projectCode,
        PosterPublicationRequest body,
        HttpServletRequest request
    ) {
        Account account = workspaceAccessService.getAccount(accountId);
        Teacher teacher = workspaceAccessService.getTeacherByAccount(accountId);
        Project project = workspaceAccessService.getTeacherOwnedProject(teacher.getTeacherId(), projectCode);
        ProjectClosure closure = workspaceClosureService.findOrCreateProjectClosure(project);
        workspaceClosureService.ensureClosureOpenForOutcomeChanges(closure);
        if (body == null || body.publish() == null) {
            return Result.failure(400, "Poster publication decision is required");
        }

        String blocker = workspaceClosureService.resolveEvaluationStageBlocker(project, closure);
        if (blocker != null) {
            return Result.failure(400, blocker);
        }

        // Publish 会把 poster 同步给 Showcase/Profile；Keep Private 会清掉同源展示 poster。
        if (Boolean.TRUE.equals(body.publish())) {
            closure.setPosterPublicationState(PosterPublicationState.PUBLISHED);
            ProjectShowcaseProfile profile = workspaceClosureService.findOrCreateShowcaseProfile(project);
            profile.setPosterUrl(closure.getPosterUrl());
            projectShowcaseProfileRepository.save(profile);
        } else {
            closure.setPosterPublicationState(PosterPublicationState.PRIVATE);
            projectShowcaseProfileRepository.findById(project.getProjectCode())
                .filter(profile -> Objects.equals(profile.getPosterUrl(), closure.getPosterUrl()))
                .ifPresent(profile -> {
                    profile.setPosterUrl(null);
                    projectShowcaseProfileRepository.save(profile);
                });
        }
        // 完成点只由老师的公开/私有决定触发，评价不再参与完成判断。
        closure.setClosureStatus(ProjectClosureStatus.COMPLETED);
        if (closure.getEvaluationOpenedAt() == null) {
            closure.setEvaluationOpenedAt(LocalDateTime.now());
        }
        if (closure.getFinalizedAt() == null) {
            closure.setFinalizedAt(LocalDateTime.now());
        }
        closure.setFinalizedBy(account);
        project.setStatus(ProjectStatus.COMPLETED);
        projectRepository.save(project);
        projectClosureRepository.save(closure);
        operationLogService.log(accountId, "WORKSPACE_POSTER_PUBLICATION_DECIDED", projectCode, "Teacher decided poster publication", true, request);
        return Result.success("Poster publication decision saved", null);
    }

    // 上传文件的落盘细节在 WorkspaceFileStorageService，这里只负责把结果写回 closure。
    private Result<Void> saveWorkspacePoster(
        Account account,
        Project project,
        ProjectClosure closure,
        MultipartFile file,
        HttpServletRequest request,
        String actionType
    ) {
        Result<WorkspacePosterFile> storedPoster = workspaceFileStorageService.storePoster(account, project, file);
        if (!Integer.valueOf(200).equals(storedPoster.getCode())) {
            return Result.failure(storedPoster.getCode(), storedPoster.getMessage());
        }
        closure.setPosterUrl(storedPoster.getData().posterUrl());
        closure.setPosterOriginalFilename(storedPoster.getData().originalFilename());
        closure.setPosterUpdatedBy(account);
        closure.setPosterUpdatedAt(LocalDateTime.now());
        closure.setPosterPublicationState(PosterPublicationState.UNDECIDED);
        projectClosureRepository.save(closure);
        operationLogService.log(account.getAccountId(), actionType, project.getProjectCode(), "Workspace poster uploaded", true, request);
        return Result.success("Workspace poster uploaded", null);
    }

    // summary 最多 300 字符；允许传空，相当于清空 summary。
    private Result<Void> saveWorkspaceSummary(
        Account account,
        Project project,
        ProjectClosure closure,
        WorkspaceSummaryRequest body,
        HttpServletRequest request,
        String actionType
    ) {
        String summary = body == null ? null : WorkspaceText.normalizeNullableText(body.summary());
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
}
