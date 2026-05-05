package com.cpt202.backend.module7.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.ShowcaseDashboardResponse;
import com.cpt202.backend.module7.service.ShowcaseService;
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
public class ShowcaseController {

    private final ShowcaseService showcaseService;

    public ShowcaseController(ShowcaseService showcaseService) {
        this.showcaseService = showcaseService;
    }

    @GetMapping("/showcase")
    public Result<ShowcaseDashboardResponse> getShowcaseDashboard(
        HttpServletRequest request,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) Integer year
    ) {
        return showcaseService.getShowcaseDashboard(getCurrentAccountId(request), keyword, year);
    }

    @PostMapping("/showcase/{projectCode}/like")
    public Result<Void> likeShowcaseProject(HttpServletRequest request, @PathVariable String projectCode) {
        return showcaseService.likeShowcaseProject(getCurrentAccountId(request), projectCode);
    }

    @DeleteMapping("/showcase/{projectCode}/like")
    public Result<Void> unlikeShowcaseProject(HttpServletRequest request, @PathVariable String projectCode) {
        return showcaseService.unlikeShowcaseProject(getCurrentAccountId(request), projectCode);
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
