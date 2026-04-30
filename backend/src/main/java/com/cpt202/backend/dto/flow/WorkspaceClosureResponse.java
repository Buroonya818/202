package com.cpt202.backend.dto.flow;

import com.cpt202.backend.enums.ProjectClosureStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.Builder;

@Builder
public record WorkspaceClosureResponse(
    String projectCode,
    ProjectClosureStatus closureStatus,
    WorkspaceArtifactResponse finalWork,
    WorkspaceArtifactResponse finalPoster,
    String posterUrl,
    String posterOriginalFilename,
    String posterUpdatedByName,
    LocalDateTime posterUpdatedAt,
    Boolean posterPublishDecision,
    boolean posterPublished,
    String projectSummary,
    String summaryUpdatedByName,
    LocalDateTime summaryUpdatedAt,
    Map<String, Object> teacherSurvey,
    LocalDateTime evaluationOpenedAt,
    LocalDateTime finalizedAt,
    String finalizedByName,
    List<WorkspaceArtifactResponse> workArtifacts,
    List<WorkspaceArtifactResponse> posterArtifacts,
    int activeMemberCount,
    int pendingTerminationCount,
    int studentEvaluationCompletedCount,
    int teacherEvaluationCompletedCount,
    boolean canUpload,
    boolean canOpenEvaluation,
    boolean canSubmitStudentEvaluation,
    boolean canSubmitTeacherEvaluation,
    boolean completed
) {}
