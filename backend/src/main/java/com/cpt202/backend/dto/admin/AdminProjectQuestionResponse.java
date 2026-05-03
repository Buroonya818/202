package com.cpt202.backend.dto.admin;

import java.time.LocalDateTime;
import lombok.Builder;

@Builder
public record AdminProjectQuestionResponse(
    Long id,
    String projectCode,
    String question,
    String answer,
    String studentName,
    String teacherName,
    LocalDateTime createdAt,
    LocalDateTime answeredAt,
    boolean hidden
) {}
