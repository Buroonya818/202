package com.cpt202.backend.dto.flow;

import com.cpt202.backend.enums.ProjectMemberRole;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssignRoleRequest {

    @NotNull
    private ProjectMemberRole role;
}
