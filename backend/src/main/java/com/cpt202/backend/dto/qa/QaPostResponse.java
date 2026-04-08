package com.cpt202.backend.dto.qa;

import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.QaPostStatus;
import java.time.LocalDateTime;
import lombok.Builder;

@Builder
public record QaPostResponse(
    Long postId,
    String title,
    String content,
    String authorDisplayName,
    AccountIdentity authorIdentity,
    QaPostStatus status,
    boolean masked,
    int reportCount,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
