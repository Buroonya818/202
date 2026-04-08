package com.cpt202.backend.dto.admin;

import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.QaPostStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

@Builder
public record AdminDashboardResponse(
    Summary summary,
    PolicySnapshot policy,
    List<AccountCard> accounts,
    List<VacancyProjectCard> vacancyProjects,
    List<FlaggedPostCard> flaggedPosts
) {
    @Builder
    public record Summary(
        int activeAccounts,
        int studentAccounts,
        int teacherAccounts,
        int unmatchedStudents,
        int vacancyProjects,
        int flaggedPosts
    ) {}

    @Builder
    public record PolicySnapshot(
        boolean blindRecruiting,
        boolean secondRoundEnabled,
        RecommendationPolicy recommendationPolicy,
        LocalDateTime secondRoundInitializedAt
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
}
