package com.cpt202.backend.dto.admin;

import com.cpt202.backend.enums.AccountIdentity;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.Builder;

@Builder
public record OperationLogResponse(
    Long logId,
    Long accountId,
    String username,
    String displayName,
    AccountIdentity identity,
    String actionType,
    String actionTarget,
    String description,
    String ipAddress,
    boolean success,
    Map<String, Object> metadata,
    LocalDateTime createdAt
) {}
