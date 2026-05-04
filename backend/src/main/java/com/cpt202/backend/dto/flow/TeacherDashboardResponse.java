package com.cpt202.backend.dto.flow;

import com.cpt202.backend.enums.ApplicationPhase;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.enums.StudentGrade;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

@Builder
public record TeacherDashboardResponse(
    TeacherSummary teacher,
    TeacherFlowSummary summary,
    PolicySnapshot policy,
    List<String> departments,
    List<String> majors,
    List<String> grades,
    List<ProjectCard> projects,
    List<ApplicationCard> applications
) {
    @Builder
    public record TeacherSummary(
        Long teacherId,
        String name,
        String department,
        String email,
        String phone,
        String avatarUrl,
        String profileSummary
    ) {}

    @Builder
    public record TeacherFlowSummary(
        int totalApplications,
        int totalOffers,
        int totalAccepted,
        int totalWaitlisted
    ) {}

    @Builder
    public record PolicySnapshot(
        boolean blindRecruiting,
        boolean secondRoundEnabled,
        RecommendationPolicy recommendationPolicy,
        LocalDateTime secondRoundInitializedAt
    ) {}

    @Builder
    public record ProjectCard(
        String projectCode,
        String title,
        Integer capacity,
        Integer currentMembers,
        boolean secondRoundRequested,
        LocalDateTime secondRoundRequestedAt,
        Long delegatedReviewerAccountId,
        String delegatedReviewerName,
        List<ReviewerOption> reviewerOptions,
        int offerLimit,
        int activeOfferCount,
        int waitlistCount
    ) {}

    @Builder
    public record ApplicationCard(
        Long applicationId,
        String projectCode,
        String projectTitle,
        ApplicationPhase phase,
        ApplicationStatus status,
        boolean visibleInProcessingList,
        ProjectMemberRole assignedRole,
        Integer waitingRank,
        LocalDateTime offerExpireAt,
        LocalDateTime applyTime,
        StudentCard student,
        String selectedResumeUrl,
        String selectedResumeLabel,
        String coverLetter,
        List<String> interviewSlots,
        String selectedInterviewSlot,
        Boolean interviewAccepted,
        String interviewMode,
        String interviewLocationOrLink,
        boolean secondRoundApplication,
        String withdrawnDisplayType,
        String note,
        List<ApplicationQuestionAnswerCard> additionalQuestionAnswers
    ) {}

    @Builder
    public record ApplicationQuestionAnswerCard(
        Long questionId,
        String question,
        String answer
    ) {}

    @Builder
    public record StudentCard(
        Long studentId,
        String name,
        String department,
        String major,
        StudentGrade grade,
        List<String> skills,
        String profileSummary
    ) {}

    @Builder
    public record ReviewerOption(
        Long accountId,
        String displayName,
        String role
    ) {}
}
