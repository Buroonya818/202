package com.cpt202.backend.module8.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.ClosureSurveyRequest;
import com.cpt202.backend.dto.flow.PosterPublicationRequest;
import com.cpt202.backend.dto.flow.StudentProjectEvaluationRequest;
import com.cpt202.backend.dto.flow.StudentWorkspaceResponse;
import com.cpt202.backend.dto.flow.TeacherProjectEvaluationRequest;
import com.cpt202.backend.dto.flow.TeacherWorkspaceProjectResponse;
import com.cpt202.backend.dto.flow.TeacherWorkspaceResponse;
import com.cpt202.backend.dto.flow.TerminationDecisionRequest;
import com.cpt202.backend.dto.flow.TerminationRequest;
import com.cpt202.backend.dto.flow.WorkspaceArtifactResponse;
import com.cpt202.backend.dto.flow.WorkspaceSummaryRequest;
import com.cpt202.backend.enums.ProjectArtifactType;
import com.cpt202.backend.module8.service.WorkspaceService;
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
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    public WorkspaceController(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @GetMapping("/student/workspace")
    public Result<StudentWorkspaceResponse> getStudentWorkspace(HttpServletRequest request) {
        return workspaceService.getStudentWorkspace(getCurrentAccountId(request));
    }

    @PostMapping(path = "/student/workspace/projects/{projectCode}/artifacts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<WorkspaceArtifactResponse> uploadStudentWorkspaceArtifact(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestParam("artifactType") ProjectArtifactType artifactType,
        @RequestParam("file") MultipartFile file
    ) {
        return workspaceService.uploadStudentWorkspaceArtifact(getCurrentAccountId(request), projectCode, artifactType, file, request);
    }

    @PostMapping(path = "/student/workspace/projects/{projectCode}/poster", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Void> uploadStudentWorkspacePoster(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestParam("file") MultipartFile file
    ) {
        return workspaceService.uploadStudentWorkspacePoster(getCurrentAccountId(request), projectCode, file, request);
    }

    @PutMapping("/student/workspace/projects/{projectCode}/summary")
    public Result<Void> saveStudentWorkspaceSummary(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestBody WorkspaceSummaryRequest body
    ) {
        return workspaceService.saveStudentWorkspaceSummary(getCurrentAccountId(request), projectCode, body, request);
    }

    @PostMapping("/student/workspace/projects/{projectCode}/evaluation")
    public Result<Void> submitStudentProjectEvaluation(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @Valid @RequestBody StudentProjectEvaluationRequest body
    ) {
        return workspaceService.submitStudentProjectEvaluation(getCurrentAccountId(request), projectCode, body, request);
    }

    @PostMapping("/student/members/{memberId}/termination-request")
    public Result<Void> requestProjectTermination(
        HttpServletRequest request,
        @PathVariable Long memberId,
        @Valid @RequestBody TerminationRequest body
    ) {
        return workspaceService.requestProjectTermination(getCurrentAccountId(request), memberId, body, request);
    }

    @GetMapping("/teacher/workspace")
    public Result<TeacherWorkspaceResponse> getTeacherWorkspace(HttpServletRequest request) {
        return workspaceService.getTeacherWorkspace(getCurrentAccountId(request));
    }

    @GetMapping("/teacher/workspace/projects/{projectCode}")
    public Result<TeacherWorkspaceProjectResponse> getTeacherWorkspaceProject(HttpServletRequest request, @PathVariable String projectCode) {
        return workspaceService.getTeacherWorkspaceProject(getCurrentAccountId(request), projectCode);
    }

    @PostMapping(path = "/teacher/workspace/projects/{projectCode}/artifacts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<WorkspaceArtifactResponse> uploadTeacherWorkspaceArtifact(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestParam("artifactType") ProjectArtifactType artifactType,
        @RequestParam("file") MultipartFile file
    ) {
        return workspaceService.uploadTeacherWorkspaceArtifact(getCurrentAccountId(request), projectCode, artifactType, file, request);
    }

    @PostMapping(path = "/teacher/workspace/projects/{projectCode}/poster", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Void> uploadTeacherWorkspacePoster(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestParam("file") MultipartFile file
    ) {
        return workspaceService.uploadTeacherWorkspacePoster(getCurrentAccountId(request), projectCode, file, request);
    }

    @PutMapping("/teacher/workspace/projects/{projectCode}/summary")
    public Result<Void> saveTeacherWorkspaceSummary(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestBody WorkspaceSummaryRequest body
    ) {
        return workspaceService.saveTeacherWorkspaceSummary(getCurrentAccountId(request), projectCode, body, request);
    }

    @PostMapping("/teacher/workspace/projects/{projectCode}/artifacts/{artifactId}/final")
    public Result<Void> selectFinalWorkspaceArtifact(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @PathVariable Long artifactId
    ) {
        return workspaceService.selectFinalWorkspaceArtifact(getCurrentAccountId(request), projectCode, artifactId, request);
    }

    @PostMapping("/teacher/workspace/projects/{projectCode}/poster-publication")
    public Result<Void> decideWorkspacePosterPublication(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @Valid @RequestBody PosterPublicationRequest body
    ) {
        return workspaceService.decideWorkspacePosterPublication(getCurrentAccountId(request), projectCode, body, request);
    }

    @PostMapping("/teacher/workspace/projects/{projectCode}/closure-survey")
    public Result<Void> saveWorkspaceClosureSurvey(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestBody ClosureSurveyRequest body
    ) {
        return workspaceService.saveWorkspaceClosureSurvey(getCurrentAccountId(request), projectCode, body, request);
    }

    @PostMapping("/teacher/workspace/projects/{projectCode}/finalize")
    public Result<Void> openWorkspaceEvaluationStage(HttpServletRequest request, @PathVariable String projectCode) {
        return workspaceService.openWorkspaceEvaluationStage(getCurrentAccountId(request), projectCode, request);
    }

    @PostMapping("/teacher/workspace/projects/{projectCode}/members/{memberId}/evaluation")
    public Result<Void> submitTeacherProjectEvaluation(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @PathVariable Long memberId,
        @Valid @RequestBody TeacherProjectEvaluationRequest body
    ) {
        return workspaceService.submitTeacherProjectEvaluation(getCurrentAccountId(request), projectCode, memberId, body, request);
    }

    @PostMapping("/teacher/members/{memberId}/termination-decision")
    public Result<Void> decideProjectTermination(
        HttpServletRequest request,
        @PathVariable Long memberId,
        @Valid @RequestBody TerminationDecisionRequest body
    ) {
        return workspaceService.decideProjectTermination(getCurrentAccountId(request), memberId, body, request);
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
