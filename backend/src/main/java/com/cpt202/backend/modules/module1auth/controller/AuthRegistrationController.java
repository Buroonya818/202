package com.cpt202.backend.modules.module1auth.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.auth.RegisterRequestDTO;
import com.cpt202.backend.dto.auth.RegisterResponseDTO;
import com.cpt202.backend.modules.module1auth.service.RegistrationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthRegistrationController {

    private final RegistrationService registrationService;

    public AuthRegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/register")
    public Result<RegisterResponseDTO> register(@Valid @RequestBody RegisterRequestDTO request, HttpServletRequest servletRequest) {
        return registrationService.register(request, servletRequest);
    }
}
