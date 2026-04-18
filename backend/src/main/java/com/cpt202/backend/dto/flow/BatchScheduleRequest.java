package com.cpt202.backend.dto.flow;

import java.util.List;

public record BatchScheduleRequest(
    List<Long> applicationIds,
    String mode,
    String locationOrLink,
    List<String> slots
) {}
