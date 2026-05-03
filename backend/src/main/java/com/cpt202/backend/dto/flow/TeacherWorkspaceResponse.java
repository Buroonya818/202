package com.cpt202.backend.dto.flow;

import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.enums.StudentGrade;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

@Builder
public record TeacherWorkspaceResponse(
    WorkspaceSummary summary,
    PolicySnapshot policy,
    List<ProjectWorkspaceCard> projects,
    List<MemberWorkspaceCard> activeMembers,
    List<MemberWorkspaceCard> archivedMembers
) {
    @Builder
    public record WorkspaceSummary(
        int activeMemberCount,
        int pendingTerminationCount,
        int projectCount,
        int evaluationOpenCount,
        int completedProjectCount
    ) {}

    @Builder
    public record PolicySnapshot(
        boolean secondRoundEnabled,
        RecommendationPolicy recommendationPolicy,
        LocalDateTime secondRoundInitializedAt
    ) {}

    @Builder
    public record MemberWorkspaceCard(
        Long id,
        Long memberId,
        Long applicationId,
        Long studentId,
        String studentNo,
        String studentName,
        String department,
        String major,
        StudentGrade grade,
        String projectCode,
        String projectTitle,
        ProjectMemberRole role,
        ProjectMemberStatus status,
        LocalDateTime joinTime,
        String terminationReason,
        String teacherFeedback,
        boolean canDecideTermination,
        WorkspaceEvaluationResponse evaluation
    ) {}

    @Builder
    public record ProjectWorkspaceCard(
        String projectCode,
        String title,
        Integer currentMembers,
        Integer capacity,
        ProjectStatus projectStatus,
        String closureStatus,
        int pendingTerminationCount,
        boolean evaluationOpen,
        boolean completed,
        boolean canManage
    ) {}
}
