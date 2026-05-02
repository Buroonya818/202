package com.cpt202.backend.module8.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.AnswerProjectQuestionRequest;
import com.cpt202.backend.dto.flow.ProjectDetailResponse;
import com.cpt202.backend.dto.flow.ProjectQuestionResponse;
import com.cpt202.backend.dto.flow.SubmitProjectQuestionRequest;
import com.cpt202.backend.service.SelectionFlowService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ProjectDetailService {

    private final SelectionFlowService selectionFlowService;

    public ProjectDetailService(SelectionFlowService selectionFlowService) {
        this.selectionFlowService = selectionFlowService;
    }

    public Result<ProjectDetailResponse> getProjectDetail(String projectCode) {
        return selectionFlowService.getProjectDetail(projectCode);
    }

    public Result<List<ProjectQuestionResponse>> getProjectQuestions(String projectCode) {
        return selectionFlowService.getProjectQuestions(projectCode);
    }

    public Result<Void> submitProjectQuestion(
        Long accountId,
        String projectCode,
        SubmitProjectQuestionRequest request
    ) {
        return selectionFlowService.submitProjectQuestion(accountId, projectCode, request);
    }

    public Result<Void> answerProjectQuestion(
        Long accountId,
        String projectCode,
        Long questionId,
        AnswerProjectQuestionRequest request
    ) {
        return selectionFlowService.answerProjectQuestion(accountId, projectCode, questionId, request);
    }
}
