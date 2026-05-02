package com.cpt202.backend.module4.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.InterviewResponseRequest;
import com.cpt202.backend.dto.flow.OfferDecisionRequest;
import com.cpt202.backend.dto.flow.StudentApplicationsResponse;
import com.cpt202.backend.dto.flow.StudentApplicationSummaryResponse;
import com.cpt202.backend.dto.flow.SubmitApplicationRequest;
import com.cpt202.backend.module4.service.StudentApplicationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flow")
public class StudentApplicationController {

    private final StudentApplicationService studentApplicationService;

    public StudentApplicationController(StudentApplicationService studentApplicationService) {
        this.studentApplicationService = studentApplicationService;
    }

    @GetMapping("/student/applications")
    public Result<StudentApplicationsResponse> getStudentApplications(HttpServletRequest request) {
        return studentApplicationService.getStudentApplications(getCurrentAccountId(request));
    }

    @GetMapping("/student/application-summary")
    public Result<StudentApplicationSummaryResponse> getStudentApplicationSummary(HttpServletRequest request) {
        return studentApplicationService.getStudentApplicationSummary(getCurrentAccountId(request));
    }

    @PostMapping("/student/applications")
    public Result<Void> submitApplication(HttpServletRequest request, @Valid @RequestBody SubmitApplicationRequest body) {
        return studentApplicationService.submitApplication(getCurrentAccountId(request), body);
    }

    @PostMapping("/student/applications/{applicationId}/withdraw")
    public Result<Void> withdrawApplication(HttpServletRequest request, @PathVariable Long applicationId) {
        return studentApplicationService.withdrawApplication(getCurrentAccountId(request), applicationId, request);
    }

    @PostMapping("/student/applications/withdraw-all")
    public Result<Void> withdrawAll(HttpServletRequest request) {
        return studentApplicationService.withdrawAllPendingApplications(getCurrentAccountId(request), request);
    }

    @PostMapping("/student/applications/{applicationId}/interview-response")
    public Result<Void> respondInterview(
        HttpServletRequest request,
        @PathVariable Long applicationId,
        @Valid @RequestBody InterviewResponseRequest body
    ) {
        return studentApplicationService.respondInterview(getCurrentAccountId(request), applicationId, body);
    }

    @PostMapping("/student/applications/{applicationId}/offer-response")
    public Result<Void> decideOffer(
        HttpServletRequest request,
        @PathVariable Long applicationId,
        @Valid @RequestBody OfferDecisionRequest body
    ) {
        return studentApplicationService.decideOffer(getCurrentAccountId(request), applicationId, body);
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
