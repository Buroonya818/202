package com.cpt202.backend.dto.flow;

import java.util.List;
import lombok.Builder;

@Builder
public record StudentProjectsResponse(
    StudentDashboardResponse.StudentSummary student,
    StudentDashboardResponse.StudentFlowSummary summary,
    StudentDashboardResponse.PolicySnapshot policy,
    List<String> departments,
    List<String> tags,
    List<String> teacherNames,
    List<StudentDashboardResponse.ProjectCard> projects
) {}
