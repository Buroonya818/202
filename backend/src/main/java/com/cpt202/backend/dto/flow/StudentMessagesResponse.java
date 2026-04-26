package com.cpt202.backend.dto.flow;

import java.util.List;
import lombok.Builder;

@Builder
public record StudentMessagesResponse(
    List<StudentDashboardResponse.DashboardMessage> messages
) {}
