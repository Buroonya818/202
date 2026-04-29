package com.cpt202.backend.dto.flow;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record TeacherProjectEvaluationRequest(
    @NotBlank @Size(max = 2000) String teacherAdvice,
    Map<String, Object> survey
) {}
