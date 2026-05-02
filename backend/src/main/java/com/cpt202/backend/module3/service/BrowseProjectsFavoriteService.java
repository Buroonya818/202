package com.cpt202.backend.module3.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.service.SelectionFlowService;
import org.springframework.stereotype.Service;

@Service
public class BrowseProjectsFavoriteService {

    private final SelectionFlowService selectionFlowService;

    public BrowseProjectsFavoriteService(SelectionFlowService selectionFlowService) {
        this.selectionFlowService = selectionFlowService;
    }

    public Result<Void> addFavorite(Long accountId, String projectCode) {
        return selectionFlowService.addFavorite(accountId, projectCode);
    }

    public Result<Void> removeFavorite(Long accountId, String projectCode) {
        return selectionFlowService.removeFavorite(accountId, projectCode);
    }
}
