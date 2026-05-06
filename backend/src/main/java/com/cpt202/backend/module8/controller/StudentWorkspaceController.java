package com.cpt202.backend.module8.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentProjectEvaluationRequest;
import com.cpt202.backend.dto.flow.StudentWorkspaceResponse;
import com.cpt202.backend.dto.flow.TerminationRequest;
import com.cpt202.backend.dto.flow.WorkspaceSummaryRequest;
import com.cpt202.backend.module8.service.StudentWorkspaceService;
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
public class StudentWorkspaceController {

    // 学生 Workspace 的入口层，只保留 URL 和参数转发，具体业务放到 service 里。
    private final StudentWorkspaceService studentWorkspaceService;
    private final WorkspaceOutcomeService workspaceOutcomeService;
    private final WorkspaceEvaluationService workspaceEvaluationService;
    private final WorkspaceTerminationService workspaceTerminationService;

    public StudentWorkspaceController(
        StudentWorkspaceService studentWorkspaceService,
        WorkspaceOutcomeService workspaceOutcomeService,
        WorkspaceEvaluationService workspaceEvaluationService,
        WorkspaceTerminationService workspaceTerminationService
    ) {
        this.studentWorkspaceService = studentWorkspaceService;
        this.workspaceOutcomeService = workspaceOutcomeService;
        this.workspaceEvaluationService = workspaceEvaluationService;
        this.workspaceTerminationService = workspaceTerminationService;
    }

    // 学生进入 Workspace 首页时加载：项目卡片、closure 状态、评价状态等。
    @GetMapping("/student/workspace")
    public Result<StudentWorkspaceResponse> getStudentWorkspace(HttpServletRequest request) {
        return studentWorkspaceService.getStudentWorkspace(getCurrentAccountId(request));
    }

    // 学生上传项目 poster。学生和老师共用同一个最终 outcome，因此转给 outcome service 处理。
    @PostMapping(path = "/student/workspace/projects/{projectCode}/poster", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Void> uploadStudentWorkspacePoster(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestParam("file") MultipartFile file
    ) {
        return workspaceOutcomeService.uploadStudentWorkspacePoster(getCurrentAccountId(request), projectCode, file, request);
    }

    // 学生保存项目 summary，同样写到项目共享的 ProjectClosure 上。
    @PutMapping("/student/workspace/projects/{projectCode}/summary")
    public Result<Void> saveStudentWorkspaceSummary(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestBody WorkspaceSummaryRequest body
    ) {
        return workspaceOutcomeService.saveStudentWorkspaceSummary(getCurrentAccountId(request), projectCode, body, request);
    }

    // 学生提交自己的项目体验评价。评价是可选项，不再决定项目是否完成。
    @PostMapping("/student/workspace/projects/{projectCode}/evaluation")
    public Result<Void> submitStudentProjectEvaluation(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @Valid @RequestBody StudentProjectEvaluationRequest body
    ) {
        return workspaceEvaluationService.submitStudentProjectEvaluation(getCurrentAccountId(request), projectCode, body, request);
    }

    // 学生在第二轮开启前申请退出已加入的项目。
    @PostMapping("/student/members/{memberId}/termination-request")
    public Result<Void> requestProjectTermination(
        HttpServletRequest request,
        @PathVariable Long memberId,
        @Valid @RequestBody TerminationRequest body
    ) {
        return workspaceTerminationService.requestProjectTermination(getCurrentAccountId(request), memberId, body, request);
    }

    // JWT 拦截器会把当前账号 ID 放到 request attribute，这里只做统一取值。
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
