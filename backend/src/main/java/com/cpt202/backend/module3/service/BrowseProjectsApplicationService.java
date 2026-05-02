package com.cpt202.backend.module3.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.SubmitApplicationRequest;
import com.cpt202.backend.module4.service.StudentApplicationService;
import org.springframework.stereotype.Service;

@Service
public class BrowseProjectsApplicationService {

    private final StudentApplicationService studentApplicationService;

    public BrowseProjectsApplicationService(StudentApplicationService studentApplicationService) {
        this.studentApplicationService = studentApplicationService;
    }

    public Result<Void> submitApplication(Long accountId, SubmitApplicationRequest request) {
        return studentApplicationService.submitApplication(accountId, request);
    }
}
