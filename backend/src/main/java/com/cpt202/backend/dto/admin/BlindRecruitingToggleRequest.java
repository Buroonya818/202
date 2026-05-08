package com.cpt202.backend.dto.admin;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BlindRecruitingToggleRequest {
    @NotNull
    private Boolean enabled;
}
