package com.cpt202.backend.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.AssignRoleRequest;
import com.cpt202.backend.dto.flow.DelegateReviewerRequest;
import com.cpt202.backend.dto.flow.FlowNotificationResponse;
import com.cpt202.backend.dto.flow.OfferBatchRequest;
import com.cpt202.backend.dto.flow.StudentDelegatedReviewsResponse;
import com.cpt202.backend.dto.flow.StudentProjectsResponse;
import com.cpt202.backend.module5.service.TeacherApplicationDecisionService;
import com.cpt202.backend.service.SelectionFlowService;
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
@RequestMapping("/api/flow")
public class SelectionFlowController {

    private final SelectionFlowService selectionFlowService;
    private final TeacherApplicationDecisionService teacherApplicationDecisionService;

    public SelectionFlowController(
        SelectionFlowService selectionFlowService,
        TeacherApplicationDecisionService teacherApplicationDecisionService
    ) {
        this.selectionFlowService = selectionFlowService;
        this.teacherApplicationDecisionService = teacherApplicationDecisionService;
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
        return selectionFlowService.getStudentProjects(getCurrentAccountId(request), keyword, department, tag, teacherName, quota);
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
        return selectionFlowService.getTeacherBrowseProjects(getCurrentAccountId(request), keyword, department, tag, teacherName, quota);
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
        return selectionFlowService.getStudentFavoriteProjects(getCurrentAccountId(request), keyword, department, tag, teacherName, quota);
    }

    @GetMapping("/student/delegated-reviews")
    public Result<StudentDelegatedReviewsResponse> getStudentDelegatedReviews(HttpServletRequest request) {
        return selectionFlowService.getStudentDelegatedReviews(getCurrentAccountId(request));
    }

    @GetMapping("/student/notifications")
    public Result<FlowNotificationResponse> getStudentNotifications(HttpServletRequest request) {
        return selectionFlowService.getStudentNotifications(getCurrentAccountId(request));
    }

    @GetMapping("/teacher/notifications")
    public Result<FlowNotificationResponse> getTeacherNotifications(HttpServletRequest request) {
        return selectionFlowService.getTeacherNotifications(getCurrentAccountId(request));
    }

    @PostMapping("/student/favorites/apply-all")
    public Result<Void> applyAllFavorites(HttpServletRequest request) {
        return selectionFlowService.applyAllFavorites(getCurrentAccountId(request));
    }

    @PostMapping("/student/favorites/{projectCode}")
    public Result<Void> addFavorite(HttpServletRequest request, @PathVariable String projectCode) {
        return selectionFlowService.addFavorite(getCurrentAccountId(request), projectCode);
    }

    @DeleteMapping("/student/favorites/{projectCode}")
    public Result<Void> removeFavorite(HttpServletRequest request, @PathVariable String projectCode) {
        return selectionFlowService.removeFavorite(getCurrentAccountId(request), projectCode);
    }

    @PostMapping("/student/delegated/offers")
    public Result<Void> delegatedIssueOffers(HttpServletRequest request, @Valid @RequestBody OfferBatchRequest body) {
        return teacherApplicationDecisionService.issueOffers(getCurrentAccountId(request), body, request);
    }

    @PostMapping("/teacher/applications/{applicationId}/role")
    public Result<Void> assignRole(
        HttpServletRequest request,
        @PathVariable Long applicationId,
        @Valid @RequestBody AssignRoleRequest body
    ) {
        return selectionFlowService.assignRole(getCurrentAccountId(request), applicationId, body);
    }

    @PostMapping("/teacher/projects/{projectCode}/delegate")
    public Result<Void> delegateReviewer(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestBody DelegateReviewerRequest body
    ) {
        return selectionFlowService.delegateReviewer(getCurrentAccountId(request), projectCode, body);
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
