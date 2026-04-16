package com.cpt202.backend.dto.flow;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 学生提交问题请求体
 * 对应接口: POST /api/flow/student/projects/{projectCode}/questions
 */
public record SubmitProjectQuestionRequest(
    @NotBlank(message = "Question cannot be blank")
    @Size(max = 2000, message = "Question must be at most 2000 characters")
    String question
) {}
