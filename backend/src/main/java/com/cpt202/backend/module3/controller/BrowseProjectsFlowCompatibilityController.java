package com.cpt202.backend.module3.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentProjectsResponse;
import com.cpt202.backend.module3.service.BrowseProjectsFavoriteService;
import com.cpt202.backend.module3.service.BrowseProjectsStudentQueryService;
import com.cpt202.backend.module3.service.BrowseProjectsTeacherQueryService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flow")
public class BrowseProjectsFlowCompatibilityController {

    private final BrowseProjectsStudentQueryService studentQueryService;
    private final BrowseProjectsTeacherQueryService teacherQueryService;
    private final BrowseProjectsFavoriteService favoriteService;

    public BrowseProjectsFlowCompatibilityController(
        BrowseProjectsStudentQueryService studentQueryService,
        BrowseProjectsTeacherQueryService teacherQueryService,
        BrowseProjectsFavoriteService favoriteService
    ) {
        this.studentQueryService = studentQueryService;
        this.teacherQueryService = teacherQueryService;
        this.favoriteService = favoriteService;
    }

    @GetMapping("/student/projects")
    public Result<StudentProjectsResponse> getStudentProjects(
        HttpServletRequest request,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String department,
        @RequestParam(required = false) String tag,
        @RequestParam(required = false) String teacherName,
        @RequestParam(required = false) Integer quota
    ) {
        return studentQueryService.getProjects(getCurrentAccountId(request), keyword, department, tag, teacherName, quota);
    }

    @GetMapping("/teacher/projects/browse")
    public Result<StudentProjectsResponse> getTeacherBrowseProjects(
        HttpServletRequest request,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String department,
        @RequestParam(required = false) String tag,
        @RequestParam(required = false) String teacherName,
        @RequestParam(required = false) Integer quota
    ) {
        return teacherQueryService.getProjects(getCurrentAccountId(request), keyword, department, tag, teacherName, quota);
    }

    @GetMapping("/student/favorites")
    public Result<StudentProjectsResponse> getStudentFavoriteProjects(
        HttpServletRequest request,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String department,
        @RequestParam(required = false) String tag,
        @RequestParam(required = false) String teacherName,
        @RequestParam(required = false) Integer quota
    ) {
        return studentQueryService.getFavorites(getCurrentAccountId(request), keyword, department, tag, teacherName, quota);
    }

    @PostMapping("/student/favorites/apply-all")
    public Result<Void> applyAllFavorites(HttpServletRequest request) {
        return favoriteService.applyAllFavorites(getCurrentAccountId(request));
    }

    @PostMapping("/student/favorites/{projectCode}")
    public Result<Void> addFavorite(HttpServletRequest request, @PathVariable String projectCode) {
        return favoriteService.addFavorite(getCurrentAccountId(request), projectCode);
    }

    @DeleteMapping("/student/favorites/{projectCode}")
    public Result<Void> removeFavorite(HttpServletRequest request, @PathVariable String projectCode) {
        return favoriteService.removeFavorite(getCurrentAccountId(request), projectCode);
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
