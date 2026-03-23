package com.cpt202.backend.dto.flow;

import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.StudentGrade;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

@Builder
public record TeacherDashboardResponse(
    TeacherSummary teacher,
    TeacherFlowSummary summary,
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
        String phone
    ) {}

    @Builder
    public record TeacherFlowSummary(
        int totalApplications,
        int totalOffers,
        int totalAccepted,
        int totalWaitlisted
    ) {}

    @Builder
    public record ProjectCard(
        String projectCode,
        String title,
        Integer capacity,
        Integer currentMembers,
        int offerLimit,
        int activeOfferCount,
        int waitlistCount
    ) {}

    @Builder
    public record ApplicationCard(
        Long applicationId,
        String projectCode,
        String projectTitle,
        ApplicationStatus status,
        ProjectMemberRole assignedRole,
        Integer waitingRank,
        LocalDateTime offerExpireAt,
        LocalDateTime applyTime,
        StudentCard student,
        String selectedResumeUrl,
        String coverLetter,
        List<String> interviewSlots,
        String selectedInterviewSlot,
        Boolean interviewAccepted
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
}
