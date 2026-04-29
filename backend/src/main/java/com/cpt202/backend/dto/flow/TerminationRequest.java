package com.cpt202.backend.dto.flow;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TerminationRequest {

    @NotBlank(message = "Termination reason is required")
    @Size(max = 1000, message = "Termination reason must be within 1000 characters")
    private String reason;
}
