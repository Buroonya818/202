package com.cpt202.backend.dto.flow;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SubmitApplicationRequest {

    @NotBlank
    private String projectCode;

    @NotBlank
    private String selectedResumeUrl;

    @NotBlank
    private String motivation;

    @NotNull
    private Boolean groupLeaderRequest;
}
