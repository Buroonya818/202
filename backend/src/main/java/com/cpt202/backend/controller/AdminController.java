package com.cpt202.backend.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.admin.AdminDashboardResponse;
import com.cpt202.backend.dto.admin.BlindRecruitingToggleRequest;
import com.cpt202.backend.dto.admin.QaModerationRequest;
import com.cpt202.backend.dto.admin.RecommendationPolicyRequest;
import com.cpt202.backend.service.AdminPolicyService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminPolicyService adminPolicyService;

    public AdminController(AdminPolicyService adminPolicyService) {
        this.adminPolicyService = adminPolicyService;
    }

    @GetMapping("/dashboard")
    public Result<AdminDashboardResponse> getDashboard(HttpServletRequest request) {
        ensureAdmin(request);
        return adminPolicyService.getDashboard();
    }

    @DeleteMapping("/accounts/{accountId}")
    public Result<Void> deleteAccount(HttpServletRequest request, @PathVariable Long accountId) {
        ensureAdmin(request);
        return adminPolicyService.deleteAccount(accountId);
    }

    @PostMapping("/second-round/initialize")
    public Result<Void> initializeSecondRound(HttpServletRequest request) {
        ensureAdmin(request);
        return adminPolicyService.initializeSecondRound();
    }

    @PostMapping("/blind-recruiting")
    public Result<Void> toggleBlindRecruiting(HttpServletRequest request, @Valid @RequestBody BlindRecruitingToggleRequest body) {
        ensureAdmin(request);
        return adminPolicyService.setBlindRecruiting(Boolean.TRUE.equals(body.getEnabled()));
    }

    @PostMapping("/recommendation-policy")
    public Result<Void> updateRecommendationPolicy(HttpServletRequest request, @Valid @RequestBody RecommendationPolicyRequest body) {
        ensureAdmin(request);
        return adminPolicyService.setRecommendationPolicy(body.getPolicy());
    }

    @PostMapping("/qa/posts/{postId}/moderate")
    public Result<Void> moderateQaPost(
        HttpServletRequest request,
        @PathVariable Long postId,
        @Valid @RequestBody QaModerationRequest body
    ) {
        ensureAdmin(request);
        return adminPolicyService.moderateQaPost(postId, body);
    }

    private void ensureAdmin(HttpServletRequest request) {
        Object identity = request.getAttribute("currentIdentity");
        if (!"ADMIN".equals(identity)) {
            throw new IllegalArgumentException("Admin permission required");
        }
    }
}
