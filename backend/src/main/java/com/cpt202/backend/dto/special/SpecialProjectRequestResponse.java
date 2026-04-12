package com.cpt202.backend.dto.special;

import com.cpt202.backend.enums.SpecialRequestStatus;
import java.time.LocalDateTime;
import lombok.Builder;

@Builder
public record SpecialProjectRequestResponse(
    Long specialRequestId,
    String projectCode,
    String projectTitle,
    String teacherName,
    String selectedResumeUrl,
    String reasonText,
    String evidenceImageDataUrl,
    SpecialRequestStatus status,
    String adminDecisionNote,
    Long createdApplicationId,
    LocalDateTime createdAt,
    LocalDateTime decidedAt
) {}
