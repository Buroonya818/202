package com.cpt202.backend.modules.module1auth.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.auth.ResetPasswordRequestDTO;
import com.cpt202.backend.dto.auth.SecurityQuestionsRequestDTO;
import com.cpt202.backend.modules.module1auth.service.AuthenticationService;
import com.cpt202.backend.modules.module1auth.service.PasswordRecoveryService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class PasswordRecoveryController {

    private final PasswordRecoveryService passwordRecoveryService;
    private final AuthenticationService authenticationService;

    public PasswordRecoveryController(
        PasswordRecoveryService passwordRecoveryService,
        AuthenticationService authenticationService
    ) {
        this.passwordRecoveryService = passwordRecoveryService;
        this.authenticationService = authenticationService;
    }

    @PostMapping("/security-questions")
    public Result<Void> setSecurityQuestions(
        @RequestHeader(value = "Authorization", required = false) String authorization,
        @Valid @RequestBody SecurityQuestionsRequestDTO request
    ) {
        Result<Long> accountIdResult = authenticationService.resolveAccountId(authorization);
        if (!Integer.valueOf(200).equals(accountIdResult.getCode())) {
            return Result.failure(accountIdResult.getCode(), accountIdResult.getMessage());
        }
        return passwordRecoveryService.setSecurityQuestions(accountIdResult.getData(), request.getSecurityQuestions());
    }

    @GetMapping("/security-questions/{loginId}")
    public Result<List<String>> getSecurityQuestions(@PathVariable String loginId) {
        return passwordRecoveryService.getResetSecurityQuestions(loginId);
    }

    @PostMapping("/reset-password")
    public Result<Void> resetPassword(@Valid @RequestBody ResetPasswordRequestDTO request) {
        Map<String, String> answers = request.getSecurityQuestions();
        return passwordRecoveryService.resetPassword(request.getLoginId(), answers, request.getNewPassword());
    }
}
