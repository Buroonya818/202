package com.cpt202.backend.modules.module1auth.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.auth.LoginRequestDTO;
import com.cpt202.backend.dto.auth.LoginResponseDTO;
import com.cpt202.backend.dto.auth.UserInfoResponseDTO;
import com.cpt202.backend.modules.module1auth.service.AuthenticationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthSessionController {

    private final AuthenticationService authenticationService;

    public AuthSessionController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @PostMapping("/login")
    public Result<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO request, HttpServletRequest servletRequest) {
        return authenticationService.login(request, servletRequest);
    }

    @GetMapping("/me")
    public Result<UserInfoResponseDTO> me(
        @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        return authenticationService.getCurrentUserInfo(authorization);
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        return authenticationService.logout();
    }
}
