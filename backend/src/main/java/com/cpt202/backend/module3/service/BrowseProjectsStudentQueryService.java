package com.cpt202.backend.module3.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentProjectsResponse;
import org.springframework.stereotype.Service;

@Service
public class BrowseProjectsStudentQueryService {

    private final BrowseProjectsQuerySupport querySupport;

    public BrowseProjectsStudentQueryService(BrowseProjectsQuerySupport querySupport) {
        this.querySupport = querySupport;
    }

    public Result<StudentProjectsResponse> getProjects(
        Long accountId,
        String keyword,
        String department,
        String tag,
        String teacherName,
        Integer quota
    ) {
        return querySupport.getStudentProjects(accountId, keyword, department, tag, teacherName, quota);
    }

    public Result<StudentProjectsResponse> getFavorites(
        Long accountId,
        String keyword,
        String department,
        String tag,
        String teacherName,
        Integer quota
    ) {
        return querySupport.getStudentFavoriteProjects(accountId, keyword, department, tag, teacherName, quota);
    }
}
