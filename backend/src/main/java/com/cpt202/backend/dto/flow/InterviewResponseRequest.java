package com.cpt202.backend.dto.flow;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class InterviewResponseRequest {

    @NotNull
    private Boolean accepted;

    private String selectedSlot;
}
