package com.cpt202.backend.module2.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentDelegatedReviewsResponse;
import com.cpt202.backend.module2.service.StudentDashboardQueryService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flow")
public class StudentDelegatedReviewController {

    private final StudentDashboardQueryService studentDashboardQueryService;

    public StudentDelegatedReviewController(StudentDashboardQueryService studentDashboardQueryService) {
        this.studentDashboardQueryService = studentDashboardQueryService;
    }

    @GetMapping("/student/delegated-reviews")
    public Result<StudentDelegatedReviewsResponse> getStudentDelegatedReviews(HttpServletRequest request) {
        return studentDashboardQueryService.getStudentDelegatedReviews(getCurrentAccountId(request));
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
