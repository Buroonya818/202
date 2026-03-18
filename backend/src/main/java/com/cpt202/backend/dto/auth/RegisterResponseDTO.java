package com.cpt202.backend.dto.auth;

import com.cpt202.backend.enums.AccountIdentity;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class RegisterResponseDTO {

    private Long accountId;
    private String username;
    private AccountIdentity identity;
    private Boolean isActive;
}
