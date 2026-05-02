package com.cpt202.backend.module6.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.BatchScheduleRequest;
import com.cpt202.backend.dto.flow.InterviewInviteRequest;
import com.cpt202.backend.dto.flow.PublishProjectRequest;
import com.cpt202.backend.module5.service.TeacherApplicationDecisionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

@Service
public class TeacherApplicationToolsService {

    private final TeacherApplicationDecisionService teacherApplicationDecisionService;
    private final TeacherProjectPublishService teacherProjectPublishService;

    public TeacherApplicationToolsService(
        TeacherApplicationDecisionService teacherApplicationDecisionService,
        TeacherProjectPublishService teacherProjectPublishService
    ) {
        this.teacherApplicationDecisionService = teacherApplicationDecisionService;
        this.teacherProjectPublishService = teacherProjectPublishService;
    }

    public Result<Void> inviteInterview(Long accountId, Long applicationId, InterviewInviteRequest request) {
        return teacherApplicationDecisionService.inviteInterview(accountId, applicationId, request);
    }

    public Result<Void> batchScheduleInterviews(
        Long accountId,
        BatchScheduleRequest request,
        HttpServletRequest servletRequest
    ) {
        return teacherApplicationDecisionService.batchScheduleInterviews(accountId, request, servletRequest);
    }

    public Result<Void> publishProject(Long accountId, PublishProjectRequest request) {
        return teacherProjectPublishService.publishProject(accountId, request);
    }
}
