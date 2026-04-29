package com.cpt202.backend.dto.flow;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record StudentProjectEvaluationRequest(
    @NotNull @Min(1) @Max(5) Integer rating,
    @NotBlank @Size(max = 2000) String review,
    Map<String, Object> survey
) {}
