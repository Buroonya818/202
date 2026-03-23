package com.cpt202.backend.dto.flow;

import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.StudentGrade;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

@Builder
public record StudentDashboardResponse(
    StudentSummary student,
    StudentFlowSummary summary,
    List<String> departments,
    List<String> tags,
    List<String> teacherNames,
    List<ProjectCard> projects,
    List<ApplicationCard> applications,
    List<MemberCard> memberships
) {
    @Builder
    public record StudentSummary(
        Long studentId,
        String name,
        String department,
        String major,
        StudentGrade grade,
        List<String> skills,
        List<String> resumeLinks
    ) {}

    @Builder
    public record StudentFlowSummary(
        int activeApplicationCount,
        int remainingSlots,
        boolean hasAcceptedOffer,
        boolean slided
    ) {}

    @Builder
    public record ProjectCard(
        String projectCode,
        String title,
        String description,
        Integer capacity,
        Integer currentMembers,
        Integer raPositions,
        List<String> requiredSkills,
        List<String> tags,
        TeacherCard teacher,
        ApplicationCard application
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
        ApplicationStatus status,
        String selectedResumeUrl,
        String coverLetter,
        Boolean groupLeaderRequest,
        ProjectMemberRole assignedRole,
        List<String> interviewSlots,
        String selectedInterviewSlot,
        Boolean interviewAccepted,
        Integer waitingRank,
        LocalDateTime offerExpireAt,
        LocalDateTime applyTime
    ) {}

    @Builder
    public record MemberCard(
        Long memberId,
        String projectCode,
        String projectTitle,
        ProjectMemberRole role,
        LocalDateTime joinTime
    ) {}
}
