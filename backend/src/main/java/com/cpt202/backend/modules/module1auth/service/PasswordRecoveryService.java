package com.cpt202.backend.modules.module1auth.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.repository.AccountRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordRecoveryService {

    public static final int SECURITY_QUESTION_COUNT = 2;

    private final AccountRepository accountRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public PasswordRecoveryService(AccountRepository accountRepository, BCryptPasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Map<String, String> encodeRequiredSecurityQuestions(Map<String, String> securityQuestions) {
        if (securityQuestions == null || securityQuestions.size() != SECURITY_QUESTION_COUNT) {
            throw new IllegalArgumentException("Exactly 2 security questions are required");
        }

        Map<String, String> encodedQuestions = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : securityQuestions.entrySet()) {
            String question = entry.getKey() == null ? "" : entry.getKey().trim();
            String answer = entry.getValue() == null ? "" : entry.getValue().trim();
            if (question.isBlank() || answer.isBlank()) {
                throw new IllegalArgumentException("Security question and answer cannot be blank");
            }
            encodedQuestions.put(question, passwordEncoder.encode(answer));
        }
        return encodedQuestions;
    }

    @Transactional
    public Result<Void> setSecurityQuestions(Long accountId, Map<String, String> securityQuestions) {
        Optional<Account> accountOptional = accountRepository.findById(accountId);
        if (accountOptional.isEmpty()) {
            return Result.failure(404, "Account not found");
        }

        Account account = accountOptional.get();
        account.setSecurityQuestions(encodeRequiredSecurityQuestions(securityQuestions));
        accountRepository.save(account);
        return Result.success("Security questions updated", null);
    }

    public Result<List<String>> getResetSecurityQuestions(String loginId) {
        Optional<Account> accountOptional = resolveLoginAccount(loginId);
        if (accountOptional.isEmpty()) {
            return Result.failure(404, "Account not found");
        }

        Map<String, String> storedQuestions = accountOptional.get().getSecurityQuestions();
        if (storedQuestions == null || storedQuestions.size() < SECURITY_QUESTION_COUNT) {
            return Result.failure(400, "Security questions have not been configured");
        }

        return Result.success("Security questions fetched", new ArrayList<>(storedQuestions.keySet()));
    }

    @Transactional
    public Result<Void> resetPassword(String loginId, Map<String, String> securityQuestions, String newPassword) {
        Optional<Account> accountOptional = resolveLoginAccount(loginId);
        if (accountOptional.isEmpty()) {
            return Result.failure(404, "Account not found");
        }
        if (securityQuestions == null || securityQuestions.size() != SECURITY_QUESTION_COUNT) {
            return Result.failure(400, "Exactly 2 answers are required");
        }

        Account account = accountOptional.get();
        Map<String, String> storedQuestions = account.getSecurityQuestions();
        if (storedQuestions == null || storedQuestions.size() < SECURITY_QUESTION_COUNT) {
            return Result.failure(400, "Security questions have not been configured");
        }

        for (Map.Entry<String, String> entry : securityQuestions.entrySet()) {
            String question = entry.getKey() == null ? "" : entry.getKey().trim();
            String answer = entry.getValue() == null ? "" : entry.getValue().trim();
            String storedHash = storedQuestions.get(question);
            if (storedHash == null || answer.isBlank() || !passwordEncoder.matches(answer, storedHash)) {
                return Result.failure(400, "Security question verification failed");
            }
        }

        account.setPassword(passwordEncoder.encode(newPassword));
        account.setFailedLoginAttempts(0);
        accountRepository.save(account);
        return Result.success("Password reset success", null);
    }

    private Optional<Account> resolveLoginAccount(String loginId) {
        String normalizedLoginId = loginId == null ? "" : loginId.trim();
        Optional<Account> usernameMatch = accountRepository.findByUsernameIgnoreCase(normalizedLoginId);
        if (usernameMatch.isPresent()) {
            return usernameMatch;
        }
        return accountRepository.findByUsernameOrEmailOrPhone(normalizedLoginId, normalizedLoginId, normalizedLoginId);
    }
}
