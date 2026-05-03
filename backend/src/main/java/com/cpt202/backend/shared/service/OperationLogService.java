package com.cpt202.backend.shared.service;

import com.cpt202.backend.dto.admin.OperationLogResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.OperationLog;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.OperationLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OperationLogService {

    private final OperationLogRepository operationLogRepository;
    private final AccountRepository accountRepository;

    public OperationLogService(OperationLogRepository operationLogRepository, AccountRepository accountRepository) {
        this.operationLogRepository = operationLogRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional
    public void log(Long accountId, String actionType, String actionTarget, String description, boolean success, HttpServletRequest request) {
        log(accountId, actionType, actionTarget, description, success, request, null);
    }

    @Transactional
    public void log(
        Long accountId,
        String actionType,
        String actionTarget,
        String description,
        boolean success,
        HttpServletRequest request,
        Map<String, Object> metadata
    ) {
        Account account = accountId == null ? null : accountRepository.findById(accountId).orElse(null);
        String displayName = null;
        String username = null;
        if (account != null) {
            username = account.getUsername();
            if (account.getStudent() != null) {
                displayName = account.getStudent().getName();
            } else if (account.getTeacher() != null) {
                displayName = account.getTeacher().getName();
            } else {
                displayName = account.getUsername();
            }
        }
        operationLogRepository.save(OperationLog.builder()
            .accountId(accountId)
            .username(username)
            .displayName(displayName)
            .identity(account == null ? null : account.getIdentity())
            .actionType(actionType)
            .actionTarget(actionTarget)
            .description(description)
            .success(success)
            .ipAddress(resolveIpAddress(request))
            .metadata(metadata)
            .build());
    }

    @Transactional(readOnly = true)
    public List<OperationLogResponse> listRecentLogs() {
        return operationLogRepository.findTop100ByOrderByCreatedAtDesc().stream()
            .map(log -> OperationLogResponse.builder()
                .logId(log.getLogId())
                .accountId(log.getAccountId())
                .username(log.getUsername())
                .displayName(log.getDisplayName())
                .identity(log.getIdentity())
                .actionType(log.getActionType())
                .actionTarget(log.getActionTarget())
                .description(log.getDescription())
                .ipAddress(log.getIpAddress())
                .success(Boolean.TRUE.equals(log.getSuccess()))
                .metadata(log.getMetadata())
                .createdAt(log.getCreatedAt())
                .build())
            .toList();
    }

    private String resolveIpAddress(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
