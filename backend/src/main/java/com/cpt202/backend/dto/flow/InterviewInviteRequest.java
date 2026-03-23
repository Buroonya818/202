package com.cpt202.backend.dto.flow;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.Data;

@Data
public class InterviewInviteRequest {

    @NotEmpty
    private List<String> slots;
}
