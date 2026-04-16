package com.cpt202.backend.dto.auth;

import com.cpt202.backend.enums.AccountIdentity;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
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

    private String name;
    private String department;
    private String major;
    private String profileSummary;
    private String avatarUrl;
    private String resumeUrl;
    private List<String> resumeLinks;
}
