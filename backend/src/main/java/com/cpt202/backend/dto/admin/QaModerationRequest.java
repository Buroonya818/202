package com.cpt202.backend.dto.admin;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class QaModerationRequest {
    @NotBlank
    private String action;
    private String content;
    private String adminNote;
}
