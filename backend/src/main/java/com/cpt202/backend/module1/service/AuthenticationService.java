package com.cpt202.backend.module1.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.auth.LoginRequestDTO;
import com.cpt202.backend.dto.auth.LoginResponseDTO;
import com.cpt202.backend.dto.auth.UserInfoResponseDTO;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.module2.service.ProfileService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.shared.service.OperationLogService;
import com.cpt202.backend.util.JwtUtils;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService {

    private final AccountRepository accountRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final OperationLogService operationLogService;
    private final ProfileService profileService;

    public AuthenticationService(
        AccountRepository accountRepository,
        BCryptPasswordEncoder passwordEncoder,
        JwtUtils jwtUtils,
        OperationLogService operationLogService,
        ProfileService profileService
    ) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
        this.operationLogService = operationLogService;
        this.profileService = profileService;
    }

    @Transactional
    public Result<LoginResponseDTO> login(LoginRequestDTO request, HttpServletRequest servletRequest) {
        Optional<Account> accountOptional = resolveLoginAccount(request.getLoginId());

        if (accountOptional.isEmpty()) {
            return Result.failure(401, "Invalid credentials");
        }

        Account account = accountOptional.get();
        if (!Boolean.TRUE.equals(account.getIsActive())) {
            return Result.failure(403, "Account is inactive");
        }
        if (!passwordEncoder.matches(request.getPassword(), account.getPassword())) {
            int failedAttempts = (account.getFailedLoginAttempts() == null ? 0 : account.getFailedLoginAttempts()) + 1;
            account.setFailedLoginAttempts(failedAttempts);
            accountRepository.save(account);
            return new Result<>(
                401,
                "Invalid credentials",
                buildFailedLoginResponse(account, failedAttempts, failedAttempts >= 3)
            );
        }

        account.setFailedLoginAttempts(0);
        accountRepository.save(account);

        String token = jwtUtils.generateToken(account);
        String displayName = resolveLoginDisplayName(account);

        operationLogService.log(account.getAccountId(), "LOGIN", account.getUsername(), "User logged in", true, servletRequest);
        return Result.success(
            "Login success",
            new LoginResponseDTO(
                token,
                account.getAccountId(),
                account.getUsername(),
                account.getEmail(),
                account.getPhone(),
                account.getIdentity(),
                account.getIsActive(),
                displayName,
                account.getPreferredLanguage(),
                0,
                false,
                null
            )
        );
    }

    @Transactional
    public Result<UserInfoResponseDTO> getCurrentUserInfo(String authorization) {
        Result<Long> accountIdResult = resolveAccountId(authorization);
        if (!Integer.valueOf(200).equals(accountIdResult.getCode())) {
            return Result.failure(accountIdResult.getCode(), accountIdResult.getMessage());
        }
        return profileService.getCurrentUserInfo(accountIdResult.getData());
    }

    public Result<Long> resolveAccountId(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return Result.failure(401, "Missing or invalid Authorization header");
        }

        String token = authorization.substring(7);
        if (!jwtUtils.validateToken(token)) {
            return Result.failure(401, "Invalid or expired token");
        }

        Claims claims = jwtUtils.parseToken(token);
        Number accountIdValue = claims.get("accountId", Number.class);
        if (accountIdValue == null) {
            return Result.failure(401, "Invalid token payload");
        }

        return Result.success("Current account resolved", accountIdValue.longValue());
    }

    public Result<Void> logout() {
        return Result.success("Logout success", null);
    }

    private Optional<Account> resolveLoginAccount(String loginId) {
        String normalizedLoginId = loginId == null ? "" : loginId.trim();
        Optional<Account> usernameMatch = accountRepository.findByUsernameIgnoreCase(normalizedLoginId);
        if (usernameMatch.isPresent()) {
            return usernameMatch;
        }
        return accountRepository.findByUsernameOrEmailOrPhone(normalizedLoginId, normalizedLoginId, normalizedLoginId);
    }

    private LoginResponseDTO buildFailedLoginResponse(Account account, int failedAttempts, boolean hintTriggered) {
        return new LoginResponseDTO(
            null,
            account.getAccountId(),
            account.getUsername(),
            account.getEmail(),
            account.getPhone(),
            account.getIdentity(),
            account.getIsActive(),
            resolveLoginDisplayName(account),
            account.getPreferredLanguage(),
            failedAttempts,
            hintTriggered,
            hintTriggered ? account.getPasswordHintKeyword() : null
        );
    }

    private String resolveLoginDisplayName(Account account) {
        String displayName = account.getUsername();
        if (account.getStudent() != null) {
            displayName = account.getStudent().getName();
        } else if (account.getTeacher() != null) {
            displayName = account.getTeacher().getName();
        }
        return displayName;
    }
}
