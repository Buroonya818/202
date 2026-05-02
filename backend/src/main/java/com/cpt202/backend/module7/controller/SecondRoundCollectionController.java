package com.cpt202.backend.module7.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.module7.service.SecondRoundCollectionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flow")
public class SecondRoundCollectionController {

    private final SecondRoundCollectionService secondRoundCollectionService;

    public SecondRoundCollectionController(SecondRoundCollectionService secondRoundCollectionService) {
        this.secondRoundCollectionService = secondRoundCollectionService;
    }

    @PostMapping("/teacher/projects/{projectCode}/second-round-request")
    public Result<Void> requestSecondRound(HttpServletRequest request, @PathVariable String projectCode) {
        return secondRoundCollectionService.requestSecondRound(getCurrentAccountId(request), projectCode);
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
