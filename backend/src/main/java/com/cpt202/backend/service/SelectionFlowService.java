package com.cpt202.backend.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentDelegatedReviewsResponse;
import com.cpt202.backend.module2.service.StudentDashboardQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SelectionFlowService {

    private final StudentDashboardQueryService studentDashboardQueryService;

    public SelectionFlowService(StudentDashboardQueryService studentDashboardQueryService) {
        this.studentDashboardQueryService = studentDashboardQueryService;
    }

    @Transactional
    public Result<StudentDelegatedReviewsResponse> getStudentDelegatedReviews(Long accountId) {
        return studentDashboardQueryService.getStudentDelegatedReviews(accountId);
    }
}
