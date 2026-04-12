package com.cpt202.backend.dto.special;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SpecialProjectRequestCreateRequest {

    @NotBlank
    private String projectCode;

    @NotBlank
    private String selectedResumeUrl;

    @NotBlank
    @Size(max = 4000)
    private String reasonText;

    @Size(max = 200000)
    private String evidenceImageDataUrl;
}
