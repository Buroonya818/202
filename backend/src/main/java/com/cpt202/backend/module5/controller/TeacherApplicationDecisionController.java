package com.cpt202.backend.module5.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.OfferBatchRequest;
import com.cpt202.backend.module5.service.TeacherApplicationDecisionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flow")
public class TeacherApplicationDecisionController {

    private final TeacherApplicationDecisionService teacherApplicationDecisionService;

    public TeacherApplicationDecisionController(TeacherApplicationDecisionService teacherApplicationDecisionService) {
        this.teacherApplicationDecisionService = teacherApplicationDecisionService;
    }

    @PostMapping("/teacher/offers")
    public Result<Void> issueOffers(HttpServletRequest request, @Valid @RequestBody OfferBatchRequest body) {
        return teacherApplicationDecisionService.issueOffers(getCurrentAccountId(request), body, request);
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
