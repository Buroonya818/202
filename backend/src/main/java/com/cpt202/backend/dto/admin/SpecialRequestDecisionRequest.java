package com.cpt202.backend.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SpecialRequestDecisionRequest {

    @NotBlank
    private String action;

    @Size(max = 2000)
    private String adminDecisionNote;
}
