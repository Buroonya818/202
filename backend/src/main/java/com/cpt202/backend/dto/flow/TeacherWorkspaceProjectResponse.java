package com.cpt202.backend.dto.flow;

import com.cpt202.backend.enums.ProjectStatus;
import java.util.List;
import lombok.Builder;

@Builder
public record TeacherWorkspaceProjectResponse(
    ProjectHeader project,
    WorkspaceClosureResponse closure,
    List<TeacherWorkspaceResponse.MemberWorkspaceCard> teamMembers
) {
    @Builder
    public record ProjectHeader(
        String projectCode,
        String title,
        String description,
        Integer capacity,
        Integer currentMembers,
        ProjectStatus status,
        String teacherName
    ) {}
}
