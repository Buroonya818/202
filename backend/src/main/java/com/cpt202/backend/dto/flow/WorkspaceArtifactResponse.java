package com.cpt202.backend.dto.flow;

import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectArtifactStatus;
import com.cpt202.backend.enums.ProjectArtifactType;
import java.time.LocalDateTime;
import lombok.Builder;

@Builder
public record WorkspaceArtifactResponse(
    Long artifactId,
    String projectCode,
    ProjectArtifactType artifactType,
    String fileUrl,
    String originalFilename,
    Long uploadedByAccountId,
    String uploadedByName,
    AccountIdentity uploadedByRole,
    ProjectArtifactStatus status,
    LocalDateTime createdAt,
    boolean finalArtifact
) {}
