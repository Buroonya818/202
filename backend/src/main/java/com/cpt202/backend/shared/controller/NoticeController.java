package com.cpt202.backend.shared.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.admin.EmergencyNoticeResponse;
import com.cpt202.backend.dto.notice.NoticeAcknowledgeRequest;
import com.cpt202.backend.module9.service.EmergencyNoticeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notices")
public class NoticeController {

    private final EmergencyNoticeService emergencyNoticeService;

    public NoticeController(EmergencyNoticeService emergencyNoticeService) {
        this.emergencyNoticeService = emergencyNoticeService;
    }

    @GetMapping("/active")
    public Result<EmergencyNoticeResponse> getActiveNotice(HttpServletRequest request) {
        return emergencyNoticeService.getActiveNotice(getCurrentAccountId(request));
    }

    @GetMapping("/recent")
    public Result<List<EmergencyNoticeResponse>> getRecentNotices(HttpServletRequest request) {
        return Result.success("Recent notices fetched", emergencyNoticeService.listRecentNotices(getCurrentAccountId(request)));
    }

    @PostMapping("/acknowledge")
    public Result<Void> acknowledgeNotice(HttpServletRequest request, @Valid @RequestBody NoticeAcknowledgeRequest body) {
        return emergencyNoticeService.acknowledgeNotice(getCurrentAccountId(request), body.getNoticeId(), request);
    }

    private Long getCurrentAccountId(HttpServletRequest request) {
        Object value = request.getAttribute("currentAccountId");
        if (value instanceof Long longValue) return longValue;
        if (value instanceof Number number) return number.longValue();
        throw new IllegalArgumentException("Missing current account context");
    }
}
