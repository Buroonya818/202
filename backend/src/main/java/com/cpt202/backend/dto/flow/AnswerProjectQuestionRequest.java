package com.cpt202.backend.dto.flow;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnswerProjectQuestionRequest(
    @NotBlank(message = "Answer cannot be blank")
    @Size(max = 4000, message = "Answer must be at most 4000 characters")
    String answer
) {}
