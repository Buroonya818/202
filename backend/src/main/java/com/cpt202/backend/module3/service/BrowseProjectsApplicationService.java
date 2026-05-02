package com.cpt202.backend.module3.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.SubmitApplicationRequest;
import com.cpt202.backend.service.SelectionFlowService;
import org.springframework.stereotype.Service;

@Service
public class BrowseProjectsApplicationService {

    private final SelectionFlowService selectionFlowService;

    public BrowseProjectsApplicationService(SelectionFlowService selectionFlowService) {
        this.selectionFlowService = selectionFlowService;
    }

    public Result<Void> submitApplication(Long accountId, SubmitApplicationRequest request) {
        return selectionFlowService.submitApplication(accountId, request);
    }
}
