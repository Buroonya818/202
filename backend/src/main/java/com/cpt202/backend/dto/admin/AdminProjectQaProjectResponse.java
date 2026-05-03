package com.cpt202.backend.dto.admin;

import lombok.Builder;

@Builder
public record AdminProjectQaProjectResponse(
    String projectCode,
    String title,
    String teacherName,
    long questionCount,
    long hiddenQuestionCount
) {}
