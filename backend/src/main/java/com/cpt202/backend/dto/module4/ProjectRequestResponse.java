package com.cpt202.backend.dto.module4;

import com.cpt202.backend.enums.ApplicationStatus;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ProjectRequestResponse {

    private Long id;
    private String projectId;
    private String projectTitle;
    private String cycleCode;
    private ApplicationStatus status;
    private String selectedResumeRef;
    private String selectedResumeLabel;
    private String motivation;
    private String note;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime withdrawnAt;
    private boolean canWithdraw;
    private String statusMessage;
    private String statusBadgeTone;
    private List<String> allowedStudentActions;
}
