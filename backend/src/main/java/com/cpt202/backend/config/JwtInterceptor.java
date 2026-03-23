package com.cpt202.backend.config;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.module4.Module4ErrorResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.util.JwtUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtils jwtUtils;
    private final AccountRepository accountRepository;
    private final ObjectMapper objectMapper;

    public JwtInterceptor(
        JwtUtils jwtUtils,
        AccountRepository accountRepository,
        ObjectMapper objectMapper
    ) {
        this.jwtUtils = jwtUtils;
        this.accountRepository = accountRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            writeUnauthorized(request, response, "Missing or invalid Authorization header");
            return false;
        }

        String token = authorization.substring(7);
        if (!jwtUtils.validateToken(token)) {
            writeUnauthorized(request, response, "Invalid or expired token");
            return false;
        }

        Claims claims = jwtUtils.parseToken(token);
        Number accountIdValue = claims.get("accountId", Number.class);
        if (accountIdValue == null) {
            writeUnauthorized(request, response, "Invalid token payload");
            return false;
        }

        Long accountId = accountIdValue.longValue();
        Optional<Account> accountOptional = accountRepository.findById(accountId);
        if (accountOptional.isEmpty() || !Boolean.TRUE.equals(accountOptional.get().getIsActive())) {
            writeUnauthorized(request, response, "Account is not available");
            return false;
        }

        request.setAttribute("currentAccountId", accountId);
        request.setAttribute("currentUsername", claims.get("username", String.class));
        request.setAttribute("currentIdentity", claims.get("identity", String.class));
        return true;
    }

    private void writeUnauthorized(HttpServletRequest request, HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        if (request.getRequestURI().startsWith("/api/module4/")) {
            response.getWriter().write(objectMapper.writeValueAsString(
                Module4ErrorResponse.builder()
                    .code("auth_required")
                    .message(message)
                    .details(List.of("The Module 4 student workflow is available only to signed-in student users."))
                    .timestamp(LocalDateTime.now())
                    .nextAction("Log in as a student and try the action again.")
                    .build()
            ));
            return;
        }
        response.getWriter().write(objectMapper.writeValueAsString(Result.failure(401, message)));
    }
}
