package com.cpt202.backend.dto.admin;

import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.NoticeSeverity;
import com.cpt202.backend.enums.QaPostStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.enums.SpecialRequestStatus;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

@Builder
public record AdminDashboardResponse(
    Summary summary,
    PolicySnapshot policy,
    List<AccountCard> accounts,
    List<VacancyProjectCard> vacancyProjects,
    List<FlaggedPostCard> flaggedPosts,
    List<SpecialRequestCard> specialRequests,
    List<OperationLogCard> recentLogs,
    List<FullProjectExportCard> fullProjects,
    List<PendingExitRequestCard> pendingExitRequests,
    EmergencyNoticeCard activeNotice
) {
    @Builder
    public record Summary(
        int activeAccounts,
        int studentAccounts,
        int teacherAccounts,
        int matchedStudents,
        int unmatchedStudents,
        int completedTeachers,
        int incompleteTeachers,
        int vacancyProjects,
        int flaggedPosts,
        int submittedStudents,
        int acceptedStudents,
        int underfilledProjects,
        int pendingSpecialRequests,
        int pendingExitRequests,
        int activeEmergencyNotices,
        int applicationCount
    ) {}

    @Builder
    public record PolicySnapshot(
        boolean blindRecruiting,
        boolean secondRoundEnabled,
        RecommendationPolicy recommendationPolicy,
        LocalDateTime secondRoundInitializedAt,
        int studentPopulationTarget
    ) {}

    @Builder
    public record AccountCard(
        Long accountId,
        String username,
        String displayName,
        String department,
        AccountIdentity identity,
        boolean active,
        int projectCount,
        int applicationCount
    ) {}

    @Builder
    public record VacancyProjectCard(
        String projectCode,
        String title,
        String teacherName,
        int capacity,
        int currentMembers,
        int vacancies,
        boolean secondRoundRequested,
        LocalDateTime secondRoundRequestedAt,
        String delegatedReviewerName
    ) {}

    @Builder
    public record FlaggedPostCard(
        Long postId,
        String title,
        String content,
        String authorDisplayName,
        QaPostStatus status,
        int reportCount,
        boolean masked,
        LocalDateTime updatedAt
    ) {}

    @Builder
    public record SpecialRequestCard(
        Long specialRequestId,
        String studentName,
        String projectTitle,
        String teacherName,
        SpecialRequestStatus status,
        LocalDateTime createdAt
    ) {}

    @Builder
    public record OperationLogCard(
        Long logId,
        String displayName,
        AccountIdentity identity,
        String actionType,
        String description,
        LocalDateTime createdAt
    ) {}

    @Builder
    public record FullProjectExportCard(
        String projectCode,
        String title,
        String teacherName,
        int acceptedStudents
    ) {}

    @Builder
    public record PendingExitRequestCard(
        Long memberId,
        String studentName,
        String projectCode,
        String projectTitle,
        String teacherName,
        String reason,
        LocalDateTime requestedAt
    ) {}

    @Builder
    public record EmergencyNoticeCard(
        Long noticeId,
        String title,
        NoticeSeverity severity,
        LocalDateTime publishedAt
    ) {}
}
