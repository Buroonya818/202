package com.cpt202.backend.module6.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.BatchScheduleRequest;
import com.cpt202.backend.dto.flow.InterviewInviteRequest;
import com.cpt202.backend.dto.flow.PublishProjectRequest;
import com.cpt202.backend.module6.service.TeacherApplicationToolsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flow")
public class TeacherApplicationToolsController {

    private final TeacherApplicationToolsService teacherApplicationToolsService;

    public TeacherApplicationToolsController(TeacherApplicationToolsService teacherApplicationToolsService) {
        this.teacherApplicationToolsService = teacherApplicationToolsService;
    }

    @PostMapping("/teacher/applications/{applicationId}/interview")
    public Result<Void> inviteInterview(
        HttpServletRequest request,
        @PathVariable Long applicationId,
        @Valid @RequestBody InterviewInviteRequest body
    ) {
        return teacherApplicationToolsService.inviteInterview(getCurrentAccountId(request), applicationId, body);
    }

    @PostMapping("/teacher/schedule")
    public Result<Void> batchScheduleInterviews(HttpServletRequest request, @Valid @RequestBody BatchScheduleRequest body) {
        return teacherApplicationToolsService.batchScheduleInterviews(getCurrentAccountId(request), body, request);
    }

    @PostMapping("/teacher/projects")
    public Result<Void> publishProject(HttpServletRequest request, @Valid @RequestBody PublishProjectRequest body) {
        return teacherApplicationToolsService.publishProject(getCurrentAccountId(request), body);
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
