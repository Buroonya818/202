package com.cpt202.backend.shared.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.FlowNotificationResponse;
import com.cpt202.backend.shared.service.FlowNotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flow")
public class FlowNotificationController {

    private final FlowNotificationService flowNotificationService;

    public FlowNotificationController(FlowNotificationService flowNotificationService) {
        this.flowNotificationService = flowNotificationService;
    }

    @GetMapping("/student/notifications")
    public Result<FlowNotificationResponse> getStudentNotifications(HttpServletRequest request) {
        return flowNotificationService.getStudentNotifications(getCurrentAccountId(request));
    }

    @GetMapping("/teacher/notifications")
    public Result<FlowNotificationResponse> getTeacherNotifications(HttpServletRequest request) {
        return flowNotificationService.getTeacherNotifications(getCurrentAccountId(request));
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
