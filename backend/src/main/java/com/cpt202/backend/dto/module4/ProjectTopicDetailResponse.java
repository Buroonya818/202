package com.cpt202.backend.dto.module4;

import com.cpt202.backend.enums.ProjectStatus;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ProjectTopicDetailResponse {

    private String id;
    private String title;
    private String description;
    private String keywords;
    private String topicArea;
    private String department;
    private String cycleCode;
    private ProjectStatus status;
    private String supervisorName;
    private List<String> tags;
    private boolean canApply;
    private String statusMessage;
    private String statusBadgeTone;
    private List<String> allowedStudentActions;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
