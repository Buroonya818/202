package com.cpt202.backend.dto.auth;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;
import lombok.Data;

@Data
public class SecurityQuestionsRequestDTO {

    @NotNull(message = "Security questions are required")
    @Size(min = 2, max = 2, message = "Exactly 2 security questions are required")
    private Map<String, String> securityQuestions;
}
