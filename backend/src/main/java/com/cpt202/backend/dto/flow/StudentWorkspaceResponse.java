package com.cpt202.backend.dto.flow;

import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

@Builder
public record StudentWorkspaceResponse(
    WorkspaceSummary summary,
    PolicySnapshot policy,
    List<ProjectWorkspaceCard> activeProjects,
    List<ProjectWorkspaceCard> archivedProjects
) {
    @Builder
    public record WorkspaceSummary(
        int activeProjectCount,
        int pendingTerminationCount
    ) {}

    @Builder
    public record PolicySnapshot(
        boolean secondRoundEnabled,
        RecommendationPolicy recommendationPolicy,
        LocalDateTime secondRoundInitializedAt
    ) {}

    @Builder
    public record ProjectWorkspaceCard(
        Long id,
        Long memberId,
        String projectCode,
        String title,
        String description,
        String teacher,
        String teacherName,
        String teacherDepartment,
        String teacherEmail,
        String teacherAvatarUrl,
        String teacherProfileSummary,
        ProjectMemberRole role,
        ProjectMemberStatus memberStatus,
        ProjectStatus projectStatus,
        LocalDateTime joinTime,
        String terminationReason,
        String teacherFeedback,
        boolean canRequestTermination,
        WorkspaceClosureResponse closure,
        WorkspaceEvaluationResponse evaluation
    ) {}
}
