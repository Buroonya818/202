package com.cpt202.backend.module8.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.TeacherWorkspaceProjectResponse;
import com.cpt202.backend.dto.flow.TeacherWorkspaceResponse;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeacherWorkspaceService {

    // 老师侧负责 Workspace 的读接口：总览页和单项目详情页。
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final WorkspaceAccessService workspaceAccessService;
    private final WorkspaceMapper workspaceMapper;

    public TeacherWorkspaceService(
        ProjectRepository projectRepository,
        ProjectMemberRepository projectMemberRepository,
        WorkspaceAccessService workspaceAccessService,
        WorkspaceMapper workspaceMapper
    ) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.workspaceAccessService = workspaceAccessService;
        this.workspaceMapper = workspaceMapper;
    }

    // 老师 Workspace 首页：先取老师自己的项目，再汇总项目卡片和成员卡片。
    @Transactional(readOnly = true)
    public Result<TeacherWorkspaceResponse> getTeacherWorkspace(Long accountId) {
        Teacher teacher = workspaceAccessService.getTeacherByAccount(accountId);
        SystemPolicySettings settings = workspaceAccessService.getSettings();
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
            .map(workspaceMapper::toTeacherWorkspaceProjectCard)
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

        // 这个响应同时喂给顶部统计卡、项目列表和成员列表。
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
            .activeMembers(members.stream().map(member -> workspaceMapper.toTeacherWorkspaceCard(member, settings)).toList())
            .archivedMembers(List.of())
            .build();

        return Result.success("Teacher workspace fetched", response);
    }

    // 老师点进某个项目后的详情页。权限检查在 getTeacherOwnedProject 中做。
    @Transactional(readOnly = true)
    public Result<TeacherWorkspaceProjectResponse> getTeacherWorkspaceProject(Long accountId, String projectCode) {
        Teacher teacher = workspaceAccessService.getTeacherByAccount(accountId);
        Project project = workspaceAccessService.getTeacherOwnedProject(teacher.getTeacherId(), projectCode);
        return Result.success("Teacher workspace project fetched", workspaceMapper.toTeacherWorkspaceProjectResponse(project));
    }
}
