package com.cpt202.backend.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.auth.ProfileUpdateRequestDTO;
import com.cpt202.backend.dto.auth.UserInfoResponseDTO;
import com.cpt202.backend.modules.module1auth.service.AuthenticationService;
import com.cpt202.backend.service.AccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/auth")
public class AccountProfileController {

    private final AccountService accountService;
    private final AuthenticationService authenticationService;

    public AccountProfileController(AccountService accountService, AuthenticationService authenticationService) {
        this.accountService = accountService;
        this.authenticationService = authenticationService;
    }

    @PostMapping("/profile")
    public Result<UserInfoResponseDTO> updateProfile(
        @RequestHeader(value = "Authorization", required = false) String authorization,
        @Valid @RequestBody ProfileUpdateRequestDTO request,
        HttpServletRequest servletRequest
    ) {
        Result<Long> accountIdResult = authenticationService.resolveAccountId(authorization);
        if (!Integer.valueOf(200).equals(accountIdResult.getCode())) {
            return Result.failure(accountIdResult.getCode(), accountIdResult.getMessage());
        }
        return accountService.updateProfile(accountIdResult.getData(), request, servletRequest);
    }

    @PostMapping(path = "/profile/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<UserInfoResponseDTO> uploadAvatar(
        @RequestHeader(value = "Authorization", required = false) String authorization,
        @RequestParam("file") MultipartFile file,
        HttpServletRequest servletRequest
    ) {
        Result<Long> accountIdResult = authenticationService.resolveAccountId(authorization);
        if (!Integer.valueOf(200).equals(accountIdResult.getCode())) {
            return Result.failure(accountIdResult.getCode(), accountIdResult.getMessage());
        }
        return accountService.uploadAvatar(accountIdResult.getData(), file, servletRequest);
    }

    @PostMapping(path = "/profile/resume", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<UserInfoResponseDTO> uploadResume(
        @RequestHeader(value = "Authorization", required = false) String authorization,
        @RequestParam("file") MultipartFile file,
        HttpServletRequest servletRequest
    ) {
        Result<Long> accountIdResult = authenticationService.resolveAccountId(authorization);
        if (!Integer.valueOf(200).equals(accountIdResult.getCode())) {
            return Result.failure(accountIdResult.getCode(), accountIdResult.getMessage());
        }
        return accountService.uploadStudentResume(accountIdResult.getData(), file, servletRequest);
    }

    @DeleteMapping("/profile/resumes/{resumeId}")
    public Result<UserInfoResponseDTO> deleteResume(
        @RequestHeader(value = "Authorization", required = false) String authorization,
        @PathVariable String resumeId,
        HttpServletRequest servletRequest
    ) {
        Result<Long> accountIdResult = authenticationService.resolveAccountId(authorization);
        if (!Integer.valueOf(200).equals(accountIdResult.getCode())) {
            return Result.failure(accountIdResult.getCode(), accountIdResult.getMessage());
        }
        return accountService.deleteResume(accountIdResult.getData(), resumeId, servletRequest);
    }

    @PostMapping("/profile/resumes/{resumeId}/default")
    public Result<UserInfoResponseDTO> setDefaultResume(
        @RequestHeader(value = "Authorization", required = false) String authorization,
        @PathVariable String resumeId,
        HttpServletRequest servletRequest
    ) {
        Result<Long> accountIdResult = authenticationService.resolveAccountId(authorization);
        if (!Integer.valueOf(200).equals(accountIdResult.getCode())) {
            return Result.failure(accountIdResult.getCode(), accountIdResult.getMessage());
        }
        return accountService.setDefaultResume(accountIdResult.getData(), resumeId, servletRequest);
    }
}
