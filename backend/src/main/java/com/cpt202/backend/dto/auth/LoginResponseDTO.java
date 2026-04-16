package com.cpt202.backend.dto.auth;

import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.PreferredLanguage;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginResponseDTO {

    private String token;
    private Long accountId;
    private String username;
    private String email;
    private String phone;
    private AccountIdentity identity;
    private Boolean isActive;
    private String displayName;
    private PreferredLanguage preferredLanguage;
    private Integer failedAttempts;
    private Boolean hintTriggered;
    private String passwordHintKeyword;
}
