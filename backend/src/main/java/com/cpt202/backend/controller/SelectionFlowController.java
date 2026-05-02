package com.cpt202.backend.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.FlowNotificationResponse;
import com.cpt202.backend.dto.flow.OfferBatchRequest;
import com.cpt202.backend.dto.flow.StudentDelegatedReviewsResponse;
import com.cpt202.backend.module5.service.TeacherApplicationDecisionService;
import com.cpt202.backend.service.SelectionFlowService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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

    @PostMapping("/student/delegated/offers")
    public Result<Void> delegatedIssueOffers(HttpServletRequest request, @Valid @RequestBody OfferBatchRequest body) {
        return teacherApplicationDecisionService.issueOffers(getCurrentAccountId(request), body, request);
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
