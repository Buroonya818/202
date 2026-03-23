package com.cpt202.backend.dto.module4;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateProjectRequestRequest {

    @NotBlank
    private String projectId;

    @NotBlank
    @Size(max = 255)
    @Pattern(regexp = "^resume://[^/]+/.+$", message = "must use the format resume://{owner}/{label}")
    private String selectedResumeRef;

    @NotBlank
    @Size(min = 3, max = 100)
    private String selectedResumeLabel;

    @NotBlank
    @Size(min = 20, max = 2000)
    private String motivation;

    @Size(max = 1000)
    private String note;
}
