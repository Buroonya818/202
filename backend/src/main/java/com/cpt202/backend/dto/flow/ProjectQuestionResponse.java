package com.cpt202.backend.dto.flow;

import java.time.LocalDateTime;
import lombok.Builder;

/**
 * 项目 Q&A 单条记录响应 DTO
 * 对应接口: GET /api/flow/student/projects/{projectCode}/questions
 */
@Builder
public record ProjectQuestionResponse(
    Long id,
    String question,
    String answer,
    String studentName,
    String teacherName,
    LocalDateTime createdAt,
    LocalDateTime answeredAt
) {}
