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

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Phone is required")
    private String phone;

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
