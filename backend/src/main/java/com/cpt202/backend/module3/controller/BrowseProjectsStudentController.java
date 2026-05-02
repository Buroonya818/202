package com.cpt202.backend.module3.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentProjectsResponse;
import com.cpt202.backend.dto.flow.SubmitApplicationRequest;
import com.cpt202.backend.module3.service.BrowseProjectsApplicationService;
import com.cpt202.backend.module3.service.BrowseProjectsFavoriteService;
import com.cpt202.backend.module3.service.BrowseProjectsStudentQueryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/browse-projects/student")
public class BrowseProjectsStudentController {

    private final BrowseProjectsStudentQueryService studentQueryService;
    private final BrowseProjectsApplicationService applicationService;
    private final BrowseProjectsFavoriteService favoriteService;

    public BrowseProjectsStudentController(
        BrowseProjectsStudentQueryService studentQueryService,
        BrowseProjectsApplicationService applicationService,
        BrowseProjectsFavoriteService favoriteService
    ) {
        this.studentQueryService = studentQueryService;
        this.applicationService = applicationService;
        this.favoriteService = favoriteService;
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
        return studentQueryService.getProjects(getCurrentAccountId(request), keyword, department, tag, teacherName, quota);
    }

    @GetMapping("/favorites")
    public Result<StudentProjectsResponse> getFavorites(
        HttpServletRequest request,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String department,
        @RequestParam(required = false) String tag,
        @RequestParam(required = false) String teacherName,
        @RequestParam(required = false) Integer quota
    ) {
        return studentQueryService.getFavorites(getCurrentAccountId(request), keyword, department, tag, teacherName, quota);
    }

    @PostMapping("/applications")
    public Result<Void> submitApplication(HttpServletRequest request, @Valid @RequestBody SubmitApplicationRequest body) {
        return applicationService.submitApplication(getCurrentAccountId(request), body);
    }

    @PostMapping("/favorites/{projectCode}")
    public Result<Void> addFavorite(HttpServletRequest request, @PathVariable String projectCode) {
        return favoriteService.addFavorite(getCurrentAccountId(request), projectCode);
    }

    @DeleteMapping("/favorites/{projectCode}")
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
