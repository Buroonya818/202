package com.cpt202.backend.module3.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentProjectsResponse;
import com.cpt202.backend.service.SelectionFlowService;
import org.springframework.stereotype.Service;

@Service
public class BrowseProjectsStudentQueryService {

    private final SelectionFlowService selectionFlowService;

    public BrowseProjectsStudentQueryService(SelectionFlowService selectionFlowService) {
        this.selectionFlowService = selectionFlowService;
    }

    public Result<StudentProjectsResponse> getProjects(
        Long accountId,
        String keyword,
        String department,
        String tag,
        String teacherName,
        Integer quota
    ) {
        return selectionFlowService.getStudentProjects(accountId, keyword, department, tag, teacherName, quota);
    }

    public Result<StudentProjectsResponse> getFavorites(
        Long accountId,
        String keyword,
        String department,
        String tag,
        String teacherName,
        Integer quota
    ) {
        return selectionFlowService.getStudentFavoriteProjects(accountId, keyword, department, tag, teacherName, quota);
    }
}
