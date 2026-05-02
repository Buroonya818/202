package com.cpt202.backend.module8.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.AnswerProjectQuestionRequest;
import com.cpt202.backend.dto.flow.ProjectDetailResponse;
import com.cpt202.backend.dto.flow.ProjectQuestionResponse;
import com.cpt202.backend.dto.flow.SubmitProjectQuestionRequest;
import com.cpt202.backend.module8.service.ProjectDetailService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flow")
public class ProjectDetailController {

    private final ProjectDetailService projectDetailService;

    public ProjectDetailController(ProjectDetailService projectDetailService) {
        this.projectDetailService = projectDetailService;
    }

    @GetMapping("/student/projects/{projectCode}")
    public Result<ProjectDetailResponse> getProjectDetail(@PathVariable String projectCode) {
        return projectDetailService.getProjectDetail(projectCode);
    }

    @GetMapping("/student/projects/{projectCode}/questions")
    public Result<List<ProjectQuestionResponse>> getProjectQuestions(@PathVariable String projectCode) {
        return projectDetailService.getProjectQuestions(projectCode);
    }

    @PostMapping("/student/projects/{projectCode}/questions")
    public Result<Void> submitProjectQuestion(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @Valid @RequestBody SubmitProjectQuestionRequest body
    ) {
        return projectDetailService.submitProjectQuestion(getCurrentAccountId(request), projectCode, body);
    }

    @PostMapping("/teacher/projects/{projectCode}/questions/{questionId}/answer")
    public Result<Void> answerProjectQuestion(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @PathVariable Long questionId,
        @Valid @RequestBody AnswerProjectQuestionRequest body
    ) {
        return projectDetailService.answerProjectQuestion(getCurrentAccountId(request), projectCode, questionId, body);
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
