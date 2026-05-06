package com.cpt202.backend.module8.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentWorkspaceResponse;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.repository.ProjectMemberRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentWorkspaceService {

    // 学生侧只负责“读 Workspace 首页”。写 poster、评价、退出申请都拆到独立 service。
    private final ProjectMemberRepository projectMemberRepository;
    private final WorkspaceAccessService workspaceAccessService;
    private final WorkspaceMapper workspaceMapper;

    public StudentWorkspaceService(
        ProjectMemberRepository projectMemberRepository,
        WorkspaceAccessService workspaceAccessService,
        WorkspaceMapper workspaceMapper
    ) {
        this.projectMemberRepository = projectMemberRepository;
        this.workspaceAccessService = workspaceAccessService;
        this.workspaceMapper = workspaceMapper;
    }

    // 对应前端 StudentWorkspaceView 初次加载。核心是按学生找到所有 ProjectMember，再组装卡片。
    @Transactional(readOnly = true)
    public Result<StudentWorkspaceResponse> getStudentWorkspace(Long accountId) {
        Student student = workspaceAccessService.getStudentByAccount(accountId);
        SystemPolicySettings settings = workspaceAccessService.getSettings();
        List<ProjectMember> memberships = projectMemberRepository.findByStudentStudentId(student.getStudentId())
            .stream()
            .sorted(Comparator.comparing(ProjectMember::getJoinTime, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();

        int pendingTerminationCount = (int) memberships.stream()
            .filter(member -> member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION)
            .count();

        // 这里保持前端原来的数据结构：summary + policy + activeProjects。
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
            .activeProjects(memberships.stream().map(member -> workspaceMapper.toStudentWorkspaceCard(member, settings)).toList())
            .archivedProjects(List.of())
            .build();

        return Result.success("Student workspace fetched", response);
    }
}
