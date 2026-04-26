package com.cpt202.backend.dto.flow;

import java.util.List;
import lombok.Builder;

@Builder
public record StudentApplicationsResponse(
    StudentDashboardResponse.StudentFlowSummary summary,
    StudentDashboardResponse.PolicySnapshot policy,
    List<StudentDashboardResponse.ApplicationCard> applications
) {}
