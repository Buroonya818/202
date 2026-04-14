package com.cpt202.backend.dto.flow;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

@Builder
public record FlowNotificationResponse(
    List<NotificationItem> items
) {
    @Builder
    public record NotificationItem(
        String id,
        String category,
        String title,
        String message,
        String projectCode,
        String projectTitle,
        Long applicationId,
        LocalDateTime createdAt
    ) {}
}
