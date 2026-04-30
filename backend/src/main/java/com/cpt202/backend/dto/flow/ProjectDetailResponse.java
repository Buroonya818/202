package com.cpt202.backend.dto.flow;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

/**
 * 项目详情页完整响应 DTO
 * 对应接口: GET /api/flow/student/projects/{projectCode}
 */
@Builder
public record ProjectDetailResponse(
    String projectCode,
    String title,
    String description,
    Integer capacity,
    Integer currentMembers,
    Integer raPositions,
    List<String> requiredSkills,
    List<String> tags,
    String posterUrl,
    String outcomePosterUrl,
    String outcomeSummary,
    Boolean outcomePublished,
    TeacherDetail teacher
) {
    @Builder
    public record TeacherDetail(
        Long teacherId,
        String name,
        String department,
        String email,
        String profileSummary,
        String avatarUrl
    ) {}
}
