package com.cpt202.backend.shared.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.qa.QaPostRequest;
import com.cpt202.backend.dto.qa.QaPostResponse;
import com.cpt202.backend.dto.qa.QaReportRequest;
import com.cpt202.backend.shared.service.QaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/qa")
public class QaController {

    private final QaService qaService;

    public QaController(QaService qaService) {
        this.qaService = qaService;
    }

    @GetMapping("/posts")
    public Result<List<QaPostResponse>> listPosts() {
        return qaService.listPublicPosts();
    }

    @PostMapping("/posts")
    public Result<QaPostResponse> createPost(HttpServletRequest request, @Valid @RequestBody QaPostRequest body) {
        return qaService.createPost(getCurrentAccountId(request), body, request);
    }

    @PostMapping("/posts/{postId}/report")
    public Result<Void> reportPost(HttpServletRequest request, @PathVariable Long postId, @RequestBody(required = false) QaReportRequest body) {
        return qaService.reportPost(getCurrentAccountId(request), postId, body == null ? null : body.getReason(), request);
    }

    private Long getCurrentAccountId(HttpServletRequest request) {
        Object value = request.getAttribute("currentAccountId");
        if (value instanceof Long longValue) return longValue;
        if (value instanceof Number number) return number.longValue();
        throw new IllegalArgumentException("Missing current account context");
    }
}
