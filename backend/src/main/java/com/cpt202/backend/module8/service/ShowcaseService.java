package com.cpt202.backend.module8.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.ShowcaseDashboardResponse;
import com.cpt202.backend.service.SelectionFlowService;
import org.springframework.stereotype.Service;

@Service
public class ShowcaseService {

    private final SelectionFlowService selectionFlowService;

    public ShowcaseService(SelectionFlowService selectionFlowService) {
        this.selectionFlowService = selectionFlowService;
    }

    public Result<ShowcaseDashboardResponse> getShowcaseDashboard(Long accountId, String keyword, Integer year) {
        return selectionFlowService.getShowcaseDashboard(accountId, keyword, year);
    }

    public Result<Void> likeShowcaseProject(Long accountId, String projectCode) {
        return selectionFlowService.likeShowcaseProject(accountId, projectCode);
    }

    public Result<Void> unlikeShowcaseProject(Long accountId, String projectCode) {
        return selectionFlowService.unlikeShowcaseProject(accountId, projectCode);
    }
}
