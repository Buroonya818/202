package com.cpt202.backend.module2.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentDashboardResponse;
import com.cpt202.backend.dto.flow.StudentMessagesResponse;
import com.cpt202.backend.dto.flow.StudentOverviewResponse;
import com.cpt202.backend.dto.flow.TeacherDashboardResponse;
import com.cpt202.backend.shared.service.FlowNotificationService;
import org.springframework.stereotype.Service;

@Service
public class DashboardQueryService {

    private final FlowNotificationService flowNotificationService;
    private final StudentDashboardQueryService studentDashboardQueryService;
    private final TeacherDashboardQueryService teacherDashboardQueryService;

    public DashboardQueryService(
        FlowNotificationService flowNotificationService,
        StudentDashboardQueryService studentDashboardQueryService,
        TeacherDashboardQueryService teacherDashboardQueryService
    ) {
        this.flowNotificationService = flowNotificationService;
        this.studentDashboardQueryService = studentDashboardQueryService;
        this.teacherDashboardQueryService = teacherDashboardQueryService;
    }

    public Result<StudentDashboardResponse> getStudentDashboard(
        Long accountId,
        String keyword,
        String department,
        String tag,
        String teacherName,
        Integer quota
    ) {
        return studentDashboardQueryService.getStudentDashboard(accountId, keyword, department, tag, teacherName, quota);
    }

    public Result<StudentOverviewResponse> getStudentOverview(Long accountId) {
        return studentDashboardQueryService.getStudentOverview(accountId);
    }

    public Result<StudentMessagesResponse> getStudentMessages(Long accountId) {
        return flowNotificationService.getStudentMessages(accountId);
    }

    public Result<TeacherDashboardResponse> getTeacherDashboard(
        Long accountId,
        String projectCode,
        String department,
        String major,
        String grade
    ) {
        return teacherDashboardQueryService.getTeacherDashboard(accountId, projectCode, department, major, grade);
    }
}
