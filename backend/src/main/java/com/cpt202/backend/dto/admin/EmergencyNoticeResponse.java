package com.cpt202.backend.dto.admin;

import com.cpt202.backend.enums.NoticeSeverity;
import java.time.LocalDateTime;
import lombok.Builder;

@Builder
public record EmergencyNoticeResponse(
    Long noticeId,
    String title,
    String content,
    NoticeSeverity severity,
    boolean active,
    boolean acknowledged,
    LocalDateTime expiresAt,
    LocalDateTime publishedAt
) {}
