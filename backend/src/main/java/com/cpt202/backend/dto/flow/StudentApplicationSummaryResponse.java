package com.cpt202.backend.dto.flow;

import lombok.Builder;

@Builder
public record StudentApplicationSummaryResponse(
    StudentDashboardResponse.StudentFlowSummary summary,
    StudentDashboardResponse.PolicySnapshot policy
) {}
