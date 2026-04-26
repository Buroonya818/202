package com.cpt202.backend.dto.flow;

import java.util.List;
import lombok.Builder;

@Builder
public record StudentOverviewResponse(
    StudentDashboardResponse.StudentSummary student,
    StudentDashboardResponse.StudentFlowSummary summary,
    StudentDashboardResponse.PolicySnapshot policy,
    List<StudentDashboardResponse.ProjectCard> featuredProjects,
    List<StudentDashboardResponse.ApplicationCard> applications,
    List<StudentDashboardResponse.DashboardMessage> messages
) {}
