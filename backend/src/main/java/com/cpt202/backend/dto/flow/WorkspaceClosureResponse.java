package com.cpt202.backend.dto.flow;

import com.cpt202.backend.enums.ProjectClosureStatus;
import java.time.LocalDateTime;
import lombok.Builder;

@Builder
public record WorkspaceClosureResponse(
    String projectCode,
    ProjectClosureStatus closureStatus,
    String posterUrl,
    String posterOriginalFilename,
    String posterUpdatedByName,
    LocalDateTime posterUpdatedAt,
    Boolean posterPublishDecision,
    boolean posterPublished,
    String projectSummary,
    String summaryUpdatedByName,
    LocalDateTime summaryUpdatedAt,
    LocalDateTime evaluationOpenedAt,
    LocalDateTime finalizedAt,
    String finalizedByName,
    int activeMemberCount,
    int pendingTerminationCount,
    int studentEvaluationCompletedCount,
    int teacherEvaluationCompletedCount,
    boolean canUpload,
    boolean canSubmitStudentEvaluation,
    boolean canSubmitTeacherEvaluation,
    boolean completed
) {}
