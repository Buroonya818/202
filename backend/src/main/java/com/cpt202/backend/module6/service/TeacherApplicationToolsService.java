package com.cpt202.backend.module6.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.BatchScheduleRequest;
import com.cpt202.backend.dto.flow.InterviewInviteRequest;
import com.cpt202.backend.dto.flow.PublishProjectRequest;
import com.cpt202.backend.service.SelectionFlowService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

@Service
public class TeacherApplicationToolsService {

    private final SelectionFlowService selectionFlowService;

    public TeacherApplicationToolsService(SelectionFlowService selectionFlowService) {
        this.selectionFlowService = selectionFlowService;
    }

    public Result<Void> inviteInterview(Long accountId, Long applicationId, InterviewInviteRequest request) {
        return selectionFlowService.inviteInterview(accountId, applicationId, request);
    }

    public Result<Void> batchScheduleInterviews(
        Long accountId,
        BatchScheduleRequest request,
        HttpServletRequest servletRequest
    ) {
        return selectionFlowService.batchScheduleInterviews(accountId, request, servletRequest);
    }

    public Result<Void> publishProject(Long accountId, PublishProjectRequest request) {
        return selectionFlowService.publishProject(accountId, request);
    }
}
