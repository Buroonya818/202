package com.cpt202.backend.shared.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.special.SpecialProjectRequestCreateRequest;
import com.cpt202.backend.dto.special.SpecialProjectRequestResponse;
import com.cpt202.backend.shared.service.SpecialProjectRequestService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flow/student/special-requests")
public class SpecialProjectRequestController {

    private final SpecialProjectRequestService specialProjectRequestService;

    public SpecialProjectRequestController(SpecialProjectRequestService specialProjectRequestService) {
        this.specialProjectRequestService = specialProjectRequestService;
    }

    @GetMapping
    public Result<List<SpecialProjectRequestResponse>> listMine(HttpServletRequest request) {
        return specialProjectRequestService.listMine(getCurrentAccountId(request));
    }

    @PostMapping
    public Result<SpecialProjectRequestResponse> create(
        HttpServletRequest request,
        @Valid @RequestBody SpecialProjectRequestCreateRequest body
    ) {
        return specialProjectRequestService.create(getCurrentAccountId(request), body, request);
    }

    private Long getCurrentAccountId(HttpServletRequest request) {
        Object value = request.getAttribute("currentAccountId");
        if (value instanceof Long longValue) return longValue;
        if (value instanceof Number number) return number.longValue();
        throw new IllegalArgumentException("Missing current account context");
    }
}
