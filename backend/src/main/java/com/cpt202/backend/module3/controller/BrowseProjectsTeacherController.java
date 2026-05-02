package com.cpt202.backend.module3.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentProjectsResponse;
import com.cpt202.backend.module3.service.BrowseProjectsTeacherQueryService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/browse-projects/teacher")
public class BrowseProjectsTeacherController {

    private final BrowseProjectsTeacherQueryService teacherQueryService;

    public BrowseProjectsTeacherController(BrowseProjectsTeacherQueryService teacherQueryService) {
        this.teacherQueryService = teacherQueryService;
    }

    @GetMapping("/projects")
    public Result<StudentProjectsResponse> getProjects(
        HttpServletRequest request,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String department,
        @RequestParam(required = false) String tag,
        @RequestParam(required = false) String teacherName,
        @RequestParam(required = false) Integer quota
    ) {
        return teacherQueryService.getProjects(getCurrentAccountId(request), keyword, department, tag, teacherName, quota);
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
