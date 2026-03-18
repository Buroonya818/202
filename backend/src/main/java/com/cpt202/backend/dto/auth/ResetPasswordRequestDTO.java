package com.cpt202.backend.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;
import lombok.Data;

@Data
public class ResetPasswordRequestDTO {

    @NotBlank(message = "Login ID is required")
    private String loginId;

    @NotNull(message = "Security question answers are required")
    @Size(min = 2, max = 2, message = "Exactly 2 answers are required")
    private Map<String, String> securityQuestions;

    @NotBlank(message = "New password is required")
    private String newPassword;
}
