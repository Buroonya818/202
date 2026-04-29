package com.cpt202.backend.dto.flow;

import java.util.Map;
import lombok.Builder;

@Builder
public record WorkspaceEvaluationResponse(
    boolean studentEvaluated,
    Integer studentRating,
    String studentReview,
    Map<String, Object> studentSurvey,
    boolean teacherEvaluated,
    String teacherAdvice,
    Map<String, Object> teacherSurvey
) {}
