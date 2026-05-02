package com.cpt202.backend.module2.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentDashboardResponse;
import com.cpt202.backend.dto.flow.StudentMessagesResponse;
import com.cpt202.backend.dto.flow.StudentOverviewResponse;
import com.cpt202.backend.dto.flow.TeacherDashboardResponse;
import com.cpt202.backend.module2.service.DashboardQueryService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flow")
public class DashboardController {

    private final DashboardQueryService dashboardQueryService;

    public DashboardController(DashboardQueryService dashboardQueryService) {
        this.dashboardQueryService = dashboardQueryService;
    }

    @GetMapping("/student/dashboard")
    public Result<StudentDashboardResponse> getStudentDashboard(
        HttpServletRequest request,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String department,
        @RequestParam(required = false) String tag,
        @RequestParam(required = false) String teacherName,
        @RequestParam(required = false) Integer quota
    ) {
        return dashboardQueryService.getStudentDashboard(getCurrentAccountId(request), keyword, department, tag, teacherName, quota);
    }

    @GetMapping("/student/overview")
    public Result<StudentOverviewResponse> getStudentOverview(HttpServletRequest request) {
        return dashboardQueryService.getStudentOverview(getCurrentAccountId(request));
    }

    @GetMapping("/student/messages")
    public Result<StudentMessagesResponse> getStudentMessages(HttpServletRequest request) {
        return dashboardQueryService.getStudentMessages(getCurrentAccountId(request));
    }

    @GetMapping("/teacher/dashboard")
    public Result<TeacherDashboardResponse> getTeacherDashboard(
        HttpServletRequest request,
        @RequestParam(required = false) String projectCode,
        @RequestParam(required = false) String department,
        @RequestParam(required = false) String major,
        @RequestParam(required = false) String grade
    ) {
        return dashboardQueryService.getTeacherDashboard(getCurrentAccountId(request), projectCode, department, major, grade);
    }

    private Long getCurrentAccountId(HttpServletRequest request) {
        Object value = request.getAttribute("currentAccountId");
        if (value instanceof Long longValue) {
            return longValue;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        throw new IllegalArgumentException("Missing current account context");
    }
}
