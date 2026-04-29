package com.cpt202.backend.dto.flow;

import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.enums.StudentGrade;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

@Builder
public record TeacherWorkspaceResponse(
    WorkspaceSummary summary,
    PolicySnapshot policy,
    List<MemberWorkspaceCard> activeMembers,
    List<MemberWorkspaceCard> archivedMembers
) {
    @Builder
    public record WorkspaceSummary(
        int activeMemberCount,
        int pendingTerminationCount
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
        boolean canDecideTermination
    ) {}
}
