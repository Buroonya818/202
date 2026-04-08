package com.cpt202.backend.dto.admin;

import com.cpt202.backend.enums.RecommendationPolicy;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RecommendationPolicyRequest {
    @NotNull
    private RecommendationPolicy policy;
}
