package com.cpt202.backend.module8.service;

import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectClosure;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.ProjectShowcaseProfile;
import com.cpt202.backend.enums.PosterPublicationState;
import com.cpt202.backend.enums.ProjectClosureStatus;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.repository.ProjectClosureRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectShowcaseProfileRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class WorkspaceClosureService {

    // ProjectClosure 是 Workspace outcome 的核心表：poster、summary、发布决定和完成状态都在这里。
    private final ProjectClosureRepository projectClosureRepository;
    private final ProjectShowcaseProfileRepository projectShowcaseProfileRepository;
    private final ProjectMemberRepository projectMemberRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public WorkspaceClosureService(
        ProjectClosureRepository projectClosureRepository,
        ProjectShowcaseProfileRepository projectShowcaseProfileRepository,
        ProjectMemberRepository projectMemberRepository
    ) {
        this.projectClosureRepository = projectClosureRepository;
        this.projectShowcaseProfileRepository = projectShowcaseProfileRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    // 只读查找 closure。没创建过时返回 empty，调用方决定是否创建。
    public Optional<ProjectClosure> findProjectClosure(String projectCode) {
        if (WorkspaceText.isBlank(projectCode)) {
            return Optional.empty();
        }
        return projectClosureRepository.findById(projectCode);
    }

    // 第一次上传 poster 或 summary 时创建 closure。主键就是 projectCode。
    public ProjectClosure findOrCreateProjectClosure(Project project) {
        return projectClosureRepository.findById(project.getProjectCode()).orElseGet(() -> {
            ProjectClosure closure = ProjectClosure.builder()
                .project(project)
                .projectCode(project.getProjectCode())
                .closureStatus(ProjectClosureStatus.OPEN)
                .posterPublicationState(PosterPublicationState.UNDECIDED)
                .build();
            entityManager.persist(closure);
            return closure;
        });
    }

    // Publish 时需要同步 Past Showcase 的展示资料；没有 profile 就补一个。
    public ProjectShowcaseProfile findOrCreateShowcaseProfile(Project project) {
        return projectShowcaseProfileRepository.findById(project.getProjectCode()).orElseGet(() ->
            ProjectShowcaseProfile.builder()
                .project(project)
                .build()
        );
    }

    // 旧数据可能没有 closure/status，这里统一按 OPEN 理解，前端就不用处理 null。
    public ProjectClosureStatus closureStatus(ProjectClosure closure) {
        if (closure == null || closure.getClosureStatus() == null) {
            return ProjectClosureStatus.OPEN;
        }
        return closure.getClosureStatus();
    }

    // outcome 一旦完成就锁住，不能再改 poster 和 summary。
    public void ensureClosureOpenForOutcomeChanges(ProjectClosure closure) {
        ProjectClosureStatus status = closureStatus(closure);
        if (status == ProjectClosureStatus.EVALUATION_OPEN || status == ProjectClosureStatus.COMPLETED) {
            throw new IllegalArgumentException("Workspace closure is locked");
        }
    }

    // 发布状态默认是 UNDECIDED，避免老数据被误认为已公开。
    public PosterPublicationState posterPublicationState(ProjectClosure closure) {
        if (closure == null || closure.getPosterPublicationState() == null) {
            return PosterPublicationState.UNDECIDED;
        }
        return closure.getPosterPublicationState();
    }

    public boolean isPosterPublished(ProjectClosure closure) {
        return posterPublicationState(closure) == PosterPublicationState.PUBLISHED;
    }

    public Boolean resolvePosterPublishDecision(ProjectClosure closure) {
        return switch (posterPublicationState(closure)) {
            case PUBLISHED -> Boolean.TRUE;
            case PRIVATE -> Boolean.FALSE;
            case UNDECIDED -> null;
        };
    }

    // 当前规则：EVALUATION_OPEN 是历史兼容，COMPLETED 是现在真正的完成态。
    public boolean canSubmitEvaluation(ProjectClosure closure) {
        ProjectClosureStatus status = closureStatus(closure);
        return status == ProjectClosureStatus.EVALUATION_OPEN
            || status == ProjectClosureStatus.COMPLETED;
    }

    // 老师最终决定前要保证：没有待处理退出申请，并且已经有 poster。
    public String resolveEvaluationStageBlocker(Project project, ProjectClosure closure) {
        List<ProjectMember> members = projectMemberRepository.findByProjectProjectCode(project.getProjectCode());
        boolean hasPendingTermination = members.stream()
            .anyMatch(member -> member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION);
        if (hasPendingTermination) {
            return "Pending exit requests must be resolved before evaluation can open";
        }
        if (closure == null || WorkspaceText.isBlank(closure.getPosterUrl())) {
            return "A final poster must be uploaded before evaluation can open";
        }
        return null;
    }

    // 被老师拒绝退出的成员不强制做评价，也不计入评价完成度。
    public boolean isEvaluationExempt(ProjectMember member) {
        return member != null
            && member.getStatus() == ProjectMemberStatus.ACTIVE
            && !WorkspaceText.isBlank(member.getTeacherFeedback());
    }
}
