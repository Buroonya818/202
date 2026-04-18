package com.cpt202.backend.dto.flow;

import java.util.List;

public record PublishProjectRequest(
    String title,
    String projectCode,
    Integer capacity,
    Integer offerLimit,
    String department,
    String location,
    String description,
    List<String> additionalQuestions
) {}
