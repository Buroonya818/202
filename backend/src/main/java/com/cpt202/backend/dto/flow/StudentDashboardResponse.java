package com.cpt202.backend.dto.flow;

import com.cpt202.backend.enums.ApplicationPhase;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.enums.StudentGrade;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.Builder;

@Builder
public record StudentDashboardResponse(
    StudentSummary student,
    StudentFlowSummary summary,
    PolicySnapshot policy,
    List<String> departments,
    List<String> tags,
    List<String> teacherNames,
    List<ProjectCard> projects,
    List<ApplicationCard> applications,
    List<MemberCard> memberships,
    List<DashboardMessage> messages,
    List<DelegatedReviewProject> delegatedReviews
) {
    @Builder
    public record StudentSummary(
        Long studentId,
        String name,
        String department,
        String major,
        StudentGrade grade,
        String studentNo,
        String contactAddress,
        List<String> skills,
        List<String> resumeLinks,
        List<Map<String, Object>> resumeMetadata,
        String avatarUrl,
        String profileSummary,
        String email,
        String phone
    ) {}

    @Builder
    public record StudentFlowSummary(
        int activeApplicationCount,
        int applicationSlotLimit,
        int remainingSlots,
        boolean hasAcceptedOffer,
        boolean slided,
        boolean secondRoundMode,
        String phaseLabel
    ) {}

    @Builder
    public record PolicySnapshot(
        boolean secondRoundEnabled,
        boolean blindRecruiting,
        RecommendationPolicy recommendationPolicy,
        LocalDateTime secondRoundInitializedAt
    ) {}

    @Builder
    public record ProjectCard(
        String projectCode,
        String title,
        String description,
        Integer capacity,
        Integer currentMembers,
        Integer raPositions,
        LocalDateTime createdAt,
        List<String> requiredSkills,
        List<String> tags,
        boolean favorited,
        boolean secondRoundProject,
        List<ApplicationQuestionCard> applicationQuestions,
        TeacherCard teacher,
        ApplicationCard application
    ) {}

    @Builder
    public record ApplicationQuestionCard(
        Long questionId,
        String questionText,
        Boolean required,
        Integer sortOrder
    ) {}

    @Builder
    public record TeacherCard(
        Long teacherId,
        String name,
        String department,
        String profileSummary,
        String avatarUrl,
        String email,
        String phone,
        boolean contactVisible
    ) {}

    @Builder
    public record ApplicationCard(
        Long applicationId,
        String projectCode,
        String projectTitle,
        Long teacherId,
        String teacherName,
        ApplicationPhase phase,
        ApplicationStatus status,
        String selectedResumeUrl,
        String selectedResumeLabel,
        String coverLetter,
        Boolean groupLeaderRequest,
        ProjectMemberRole assignedRole,
        List<String> interviewSlots,
        String selectedInterviewSlot,
        Boolean interviewAccepted,
        String interviewMode,
        String interviewLocationOrLink,
        Integer waitingRank,
        boolean secondRoundApplication,
        String withdrawnDisplayType,
        String exitRequestStatus,
        LocalDateTime offerExpireAt,
        LocalDateTime applyTime
    ) {}

    @Builder
    public record MemberCard(
        Long memberId,
        String projectCode,
        String projectTitle,
        ProjectMemberRole role,
        ProjectMemberStatus status,
        String terminationReason,
        String teacherFeedback,
        LocalDateTime joinTime
    ) {}

    @Builder
    public record DashboardMessage(
        String id,
        String category,
        String title,
        String content,
        String projectCode,
        Long applicationId,
        LocalDateTime createdAt
    ) {}

    @Builder
    public record DelegatedReviewProject(
        String projectCode,
        String projectTitle,
        List<DelegatedApplicationCard> applications
    ) {}

    @Builder
    public record DelegatedApplicationCard(
        Long applicationId,
        Long studentId,
        String studentName,
        String department,
        String major,
        StudentGrade grade,
        String selectedResumeUrl,
        String selectedResumeLabel,
        String coverLetter,
        LocalDateTime applyTime,
        ApplicationStatus status
    ) {}
}
