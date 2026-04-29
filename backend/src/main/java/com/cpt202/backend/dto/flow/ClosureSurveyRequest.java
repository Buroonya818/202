package com.cpt202.backend.dto.flow;

import java.util.Map;

public record ClosureSurveyRequest(
    Map<String, Object> survey
) {}
