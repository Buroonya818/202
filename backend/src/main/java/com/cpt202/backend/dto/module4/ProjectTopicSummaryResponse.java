package com.cpt202.backend.dto.module4;

import com.cpt202.backend.enums.ProjectStatus;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ProjectTopicSummaryResponse {

    private String id;
    private String title;
    private String topicArea;
    private String department;
    private String cycleCode;
    private ProjectStatus status;
    private String supervisorName;
    private String keywords;
    private List<String> tags;
    private boolean canApply;
    private String statusMessage;
    private String statusBadgeTone;
    private List<String> allowedStudentActions;
}
