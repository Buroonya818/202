package com.cpt202.backend.module8.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.PosterPublicationRequest;
import com.cpt202.backend.dto.flow.TeacherProjectEvaluationRequest;
import com.cpt202.backend.dto.flow.TeacherWorkspaceProjectResponse;
import com.cpt202.backend.dto.flow.TeacherWorkspaceResponse;
import com.cpt202.backend.dto.flow.TerminationDecisionRequest;
import com.cpt202.backend.dto.flow.WorkspaceSummaryRequest;
import com.cpt202.backend.module8.service.TeacherWorkspaceService;
import com.cpt202.backend.module8.service.WorkspaceEvaluationService;
import com.cpt202.backend.module8.service.WorkspaceOutcomeService;
import com.cpt202.backend.module8.service.WorkspaceTerminationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/flow")
public class TeacherWorkspaceController {

    // 老师 Workspace 的入口层。URL 仍沿用原来的 /api/flow/...，这里只负责分发。
    private final TeacherWorkspaceService teacherWorkspaceService;
    private final WorkspaceOutcomeService workspaceOutcomeService;
    private final WorkspaceEvaluationService workspaceEvaluationService;
    private final WorkspaceTerminationService workspaceTerminationService;

    public TeacherWorkspaceController(
        TeacherWorkspaceService teacherWorkspaceService,
        WorkspaceOutcomeService workspaceOutcomeService,
        WorkspaceEvaluationService workspaceEvaluationService,
        WorkspaceTerminationService workspaceTerminationService
    ) {
        this.teacherWorkspaceService = teacherWorkspaceService;
        this.workspaceOutcomeService = workspaceOutcomeService;
        this.workspaceEvaluationService = workspaceEvaluationService;
        this.workspaceTerminationService = workspaceTerminationService;
    }

    // 老师 Workspace 首页：项目列表、成员列表和整体统计。
    @GetMapping("/teacher/workspace")
    public Result<TeacherWorkspaceResponse> getTeacherWorkspace(HttpServletRequest request) {
        return teacherWorkspaceService.getTeacherWorkspace(getCurrentAccountId(request));
    }

    // 老师进入单个项目的 Workspace 详情页。
    @GetMapping("/teacher/workspace/projects/{projectCode}")
    public Result<TeacherWorkspaceProjectResponse> getTeacherWorkspaceProject(HttpServletRequest request, @PathVariable String projectCode) {
        return teacherWorkspaceService.getTeacherWorkspaceProject(getCurrentAccountId(request), projectCode);
    }

    // 老师上传或替换项目 poster。这里和学生上传写的是同一份 outcome。
    @PostMapping(path = "/teacher/workspace/projects/{projectCode}/poster", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Void> uploadTeacherWorkspacePoster(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestParam("file") MultipartFile file
    ) {
        return workspaceOutcomeService.uploadTeacherWorkspacePoster(getCurrentAccountId(request), projectCode, file, request);
    }

    // 老师保存项目 summary，最终给 Project Detail / Showcase 复用。
    @PutMapping("/teacher/workspace/projects/{projectCode}/summary")
    public Result<Void> saveTeacherWorkspaceSummary(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestBody WorkspaceSummaryRequest body
    ) {
        return workspaceOutcomeService.saveTeacherWorkspaceSummary(getCurrentAccountId(request), projectCode, body, request);
    }

    // 老师做最终发布决定：Publish 或 Keep Private。这一步就是 Workspace 的完成点。
    @PostMapping("/teacher/workspace/projects/{projectCode}/poster-publication")
    public Result<Void> decideWorkspacePosterPublication(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @Valid @RequestBody PosterPublicationRequest body
    ) {
        return workspaceOutcomeService.decideWorkspacePosterPublication(getCurrentAccountId(request), projectCode, body, request);
    }

    // 老师给某个学生写评价。这个水印叫 Evaluated，不等同于项目 Completed。
    @PostMapping("/teacher/workspace/projects/{projectCode}/members/{memberId}/evaluation")
    public Result<Void> submitTeacherProjectEvaluation(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @PathVariable Long memberId,
        @Valid @RequestBody TeacherProjectEvaluationRequest body
    ) {
        return workspaceEvaluationService.submitTeacherProjectEvaluation(getCurrentAccountId(request), projectCode, memberId, body, request);
    }

    // 老师处理学生退出申请：同意会移除成员，拒绝会恢复 ACTIVE 并留下反馈。
    @PostMapping("/teacher/members/{memberId}/termination-decision")
    public Result<Void> decideProjectTermination(
        HttpServletRequest request,
        @PathVariable Long memberId,
        @Valid @RequestBody TerminationDecisionRequest body
    ) {
        return workspaceTerminationService.decideProjectTermination(getCurrentAccountId(request), memberId, body, request);
    }

    // 和学生 controller 一样，从 JWT 拦截器写入的 request attribute 中取账号 ID。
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
