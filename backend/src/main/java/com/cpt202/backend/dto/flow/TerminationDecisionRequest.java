package com.cpt202.backend.dto.flow;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TerminationDecisionRequest {

    @NotNull(message = "Decision is required")
    private Boolean approved;

    @Size(max = 1000, message = "Feedback must be within 1000 characters")
    private String feedback;
}
