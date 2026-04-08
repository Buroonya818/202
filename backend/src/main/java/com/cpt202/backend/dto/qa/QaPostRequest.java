package com.cpt202.backend.dto.qa;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class QaPostRequest {
    @NotBlank
    private String title;
    @NotBlank
    private String content;
}
