package com.cpt202.backend.module2.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentDashboardResponse;
import com.cpt202.backend.dto.flow.StudentMessagesResponse;
import com.cpt202.backend.dto.flow.StudentOverviewResponse;
import com.cpt202.backend.dto.flow.TeacherDashboardResponse;
import com.cpt202.backend.service.SelectionFlowService;
import org.springframework.stereotype.Service;

@Service
public class DashboardQueryService {

    private final SelectionFlowService selectionFlowService;

    public DashboardQueryService(SelectionFlowService selectionFlowService) {
        this.selectionFlowService = selectionFlowService;
    }

    public Result<StudentDashboardResponse> getStudentDashboard(
        Long accountId,
        String keyword,
        String department,
        String tag,
        String teacherName,
        Integer quota
    ) {
        return selectionFlowService.getStudentDashboard(accountId, keyword, department, tag, teacherName, quota);
    }

    public Result<StudentOverviewResponse> getStudentOverview(Long accountId) {
        return selectionFlowService.getStudentOverview(accountId);
    }

    public Result<StudentMessagesResponse> getStudentMessages(Long accountId) {
        return selectionFlowService.getStudentMessages(accountId);
    }

    public Result<TeacherDashboardResponse> getTeacherDashboard(
        Long accountId,
        String projectCode,
        String department,
        String major,
        String grade
    ) {
        return selectionFlowService.getTeacherDashboard(accountId, projectCode, department, major, grade);
    }
}
