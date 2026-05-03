package com.cpt202.backend.module9.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.admin.AdminDashboardResponse;
import com.cpt202.backend.dto.admin.BlindRecruitingToggleRequest;
import com.cpt202.backend.dto.admin.EmergencyNoticePublishRequest;
import com.cpt202.backend.dto.admin.EmergencyNoticeResponse;
import com.cpt202.backend.dto.admin.AdminProjectQaProjectResponse;
import com.cpt202.backend.dto.admin.AdminProjectQuestionResponse;
import com.cpt202.backend.dto.admin.OperationLogResponse;
import com.cpt202.backend.dto.admin.QaModerationRequest;
import com.cpt202.backend.dto.admin.RecommendationPolicyRequest;
import com.cpt202.backend.dto.admin.SpecialRequestDecisionRequest;
import com.cpt202.backend.dto.admin.SpecialRequestResponse;
import com.cpt202.backend.module9.service.AdminPolicyService;
import com.cpt202.backend.module9.service.EmergencyNoticeService;
import com.cpt202.backend.shared.service.SpecialProjectRequestService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminPolicyService adminPolicyService;
    private final EmergencyNoticeService emergencyNoticeService;
    private final SpecialProjectRequestService specialProjectRequestService;

    public AdminController(
        AdminPolicyService adminPolicyService,
        EmergencyNoticeService emergencyNoticeService,
        SpecialProjectRequestService specialProjectRequestService
    ) {
        this.adminPolicyService = adminPolicyService;
        this.emergencyNoticeService = emergencyNoticeService;
        this.specialProjectRequestService = specialProjectRequestService;
    }

    @GetMapping("/dashboard")
    public Result<AdminDashboardResponse> getDashboard(HttpServletRequest request) {
        ensureAdmin(request);
        return adminPolicyService.getDashboard();
    }

    @DeleteMapping("/accounts/{accountId}")
    public Result<Void> deleteAccount(HttpServletRequest request, @PathVariable Long accountId) {
        ensureAdmin(request);
        return adminPolicyService.deleteAccount(accountId, request);
    }

    @PostMapping("/second-round/initialize")
    public Result<Void> initializeSecondRound(HttpServletRequest request) {
        ensureAdmin(request);
        return adminPolicyService.initializeSecondRound(request);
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

    @GetMapping("/projects/qa")
    public Result<List<AdminProjectQaProjectResponse>> getProjectQaProjects(HttpServletRequest request) {
        ensureAdmin(request);
        return adminPolicyService.getProjectQaProjects();
    }

    @GetMapping("/projects/{projectCode}/questions")
    public Result<List<AdminProjectQuestionResponse>> getProjectQuestionsForAdmin(
        HttpServletRequest request,
        @PathVariable String projectCode
    ) {
        ensureAdmin(request);
        return adminPolicyService.getProjectQuestionsForAdmin(projectCode);
    }

    @PatchMapping("/projects/{projectCode}/questions/{questionId}/hide")
    public Result<Void> hideProjectQuestion(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @PathVariable Long questionId
    ) {
        ensureAdmin(request);
        return adminPolicyService.hideProjectQuestion(projectCode, questionId);
    }

    @PostMapping("/emergency-notices")
    public Result<EmergencyNoticeResponse> publishEmergencyNotice(
        HttpServletRequest request,
        @Valid @RequestBody EmergencyNoticePublishRequest body
    ) {
        ensureAdmin(request);
        return emergencyNoticeService.publishNotice(getCurrentAccountId(request), body, request);
    }

    @GetMapping("/operation-logs")
    public Result<List<OperationLogResponse>> getOperationLogs(HttpServletRequest request) {
        ensureAdmin(request);
        return adminPolicyService.getOperationLogs();
    }

    @GetMapping("/special-requests")
    public Result<List<SpecialRequestResponse>> getSpecialRequests(HttpServletRequest request) {
        ensureAdmin(request);
        return adminPolicyService.getSpecialRequests();
    }

    @PostMapping("/special-requests/{requestId}/decision")
    public Result<SpecialRequestResponse> decideSpecialRequest(
        HttpServletRequest request,
        @PathVariable Long requestId,
        @Valid @RequestBody SpecialRequestDecisionRequest body
    ) {
        ensureAdmin(request);
        return specialProjectRequestService.decide(getCurrentAccountId(request), requestId, body, request);
    }

    @GetMapping("/exports/full-projects.csv")
    public ResponseEntity<byte[]> exportFullProjects(HttpServletRequest request) {
        ensureAdmin(request);
        byte[] content = adminPolicyService.exportAcceptedStudentsCsv(request);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=accepted-students-full-projects.csv")
            .contentType(new MediaType("text", "csv"))
            .body(content);
    }

    private void ensureAdmin(HttpServletRequest request) {
        Object identity = request.getAttribute("currentIdentity");
        if (!"ADMIN".equals(identity)) {
            throw new IllegalArgumentException("Admin permission required");
        }
    }

    private Long getCurrentAccountId(HttpServletRequest request) {
        Object value = request.getAttribute("currentAccountId");
        if (value instanceof Long longValue) return longValue;
        if (value instanceof Number number) return number.longValue();
        throw new IllegalArgumentException("Missing current account context");
    }
}
