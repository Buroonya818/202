package com.cpt202.backend.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.auth.LoginRequestDTO;
import com.cpt202.backend.dto.auth.LoginResponseDTO;
import com.cpt202.backend.dto.auth.RegisterRequestDTO;
import com.cpt202.backend.dto.auth.RegisterResponseDTO;
import com.cpt202.backend.dto.auth.ResetPasswordRequestDTO;
import com.cpt202.backend.dto.auth.SecurityQuestionsRequestDTO;
import com.cpt202.backend.dto.auth.ProfileUpdateRequestDTO;
import com.cpt202.backend.dto.auth.UserInfoResponseDTO;
import com.cpt202.backend.service.AccountService;
import com.cpt202.backend.util.JwtUtils;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
public class AuthController {

    private final AccountService accountService;
    private final JwtUtils jwtUtils;

    public AuthController(AccountService accountService, JwtUtils jwtUtils) {
        this.accountService = accountService;
        this.jwtUtils = jwtUtils;
    }

    @PostMapping("/register")
    public Result<RegisterResponseDTO> register(@Valid @RequestBody RegisterRequestDTO request, HttpServletRequest servletRequest) {
        return accountService.register(request, servletRequest);
    }

    @PostMapping("/login")
    public Result<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO request, HttpServletRequest servletRequest) {
        return accountService.login(request, servletRequest);
    }

    @GetMapping("/me")
    public Result<UserInfoResponseDTO> me(
        @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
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

        return accountService.getCurrentUserInfo(accountIdValue.longValue());
    }

    @PostMapping("/profile")
    public Result<UserInfoResponseDTO> updateProfile(
        @RequestHeader(value = "Authorization", required = false) String authorization,
        @Valid @RequestBody ProfileUpdateRequestDTO request,
        HttpServletRequest servletRequest
    ) {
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

        return accountService.updateProfile(accountIdValue.longValue(), request, servletRequest);
    }

    @PostMapping(path = "/profile/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<UserInfoResponseDTO> uploadAvatar(
        @RequestHeader(value = "Authorization", required = false) String authorization,
        @RequestParam("file") MultipartFile file,
        HttpServletRequest servletRequest
    ) {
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
        return accountService.uploadAvatar(accountIdValue.longValue(), file, servletRequest);
    }

    @PostMapping(path = "/profile/resume", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<UserInfoResponseDTO> uploadResume(
        @RequestHeader(value = "Authorization", required = false) String authorization,
        @RequestParam("file") MultipartFile file,
        HttpServletRequest servletRequest
    ) {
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
        return accountService.uploadStudentResume(accountIdValue.longValue(), file, servletRequest);
    }

    @DeleteMapping("/profile/resumes/{resumeId}")
    public Result<UserInfoResponseDTO> deleteResume(
        @RequestHeader(value = "Authorization", required = false) String authorization,
        @PathVariable String resumeId,
        HttpServletRequest servletRequest
    ) {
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
        return accountService.deleteResume(accountIdValue.longValue(), resumeId, servletRequest);
    }

    @PostMapping("/profile/resumes/{resumeId}/default")
    public Result<UserInfoResponseDTO> setDefaultResume(
        @RequestHeader(value = "Authorization", required = false) String authorization,
        @PathVariable String resumeId,
        HttpServletRequest servletRequest
    ) {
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
        return accountService.setDefaultResume(accountIdValue.longValue(), resumeId, servletRequest);
    }

    @PostMapping("/security-questions")
    public Result<Void> setSecurityQuestions(
        @RequestHeader(value = "Authorization", required = false) String authorization,
        @Valid @RequestBody SecurityQuestionsRequestDTO request
    ) {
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

        return accountService.setSecurityQuestions(accountIdValue.longValue(), request.getSecurityQuestions());
    }

    @GetMapping("/security-questions/{loginId}")
    public Result<List<String>> getSecurityQuestions(@PathVariable String loginId) {
        return accountService.getResetSecurityQuestions(loginId);
    }

    @PostMapping("/reset-password")
    public Result<Void> resetPassword(@Valid @RequestBody ResetPasswordRequestDTO request) {
        Map<String, String> answers = request.getSecurityQuestions();
        return accountService.resetPassword(request.getLoginId(), answers, request.getNewPassword());
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.success("Logout success", null);
    }
}
