package com.cpt202.backend.dto.auth;

import com.cpt202.backend.enums.AccountIdentity;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;
import lombok.Data;

@Data
public class RegisterRequestDTO {

    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Password is required")
    private String password;

    @NotBlank(message = "Confirm password is required")
    private String confirmPassword;

    @Email(message = "Invalid email format")
    private String email;

    private String phone;

    @NotBlank(message = "Password hint keyword is required")
    private String passwordHintKeyword;

    @NotNull(message = "Identity is required")
    private AccountIdentity identity;

    @NotNull(message = "Security questions are required")
    @Size(min = 2, max = 2, message = "Exactly 2 security questions are required")
    private Map<String, String> securityQuestions;
}
