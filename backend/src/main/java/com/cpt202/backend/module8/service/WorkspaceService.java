package com.cpt202.backend.module8.service;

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
import com.cpt202.backend.service.SelectionFlowService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class WorkspaceService {

    private final SelectionFlowService selectionFlowService;

    public WorkspaceService(SelectionFlowService selectionFlowService) {
        this.selectionFlowService = selectionFlowService;
    }

    public Result<StudentWorkspaceResponse> getStudentWorkspace(Long accountId) {
        return selectionFlowService.getStudentWorkspace(accountId);
    }

    public Result<WorkspaceArtifactResponse> uploadStudentWorkspaceArtifact(
        Long accountId,
        String projectCode,
        ProjectArtifactType artifactType,
        MultipartFile file,
        HttpServletRequest request
    ) {
        return selectionFlowService.uploadStudentWorkspaceArtifact(accountId, projectCode, artifactType, file, request);
    }

    public Result<Void> uploadStudentWorkspacePoster(
        Long accountId,
        String projectCode,
        MultipartFile file,
        HttpServletRequest request
    ) {
        return selectionFlowService.uploadStudentWorkspacePoster(accountId, projectCode, file, request);
    }

    public Result<Void> saveStudentWorkspaceSummary(
        Long accountId,
        String projectCode,
        WorkspaceSummaryRequest body,
        HttpServletRequest request
    ) {
        return selectionFlowService.saveStudentWorkspaceSummary(accountId, projectCode, body, request);
    }

    public Result<Void> submitStudentProjectEvaluation(
        Long accountId,
        String projectCode,
        StudentProjectEvaluationRequest body,
        HttpServletRequest request
    ) {
        return selectionFlowService.submitStudentProjectEvaluation(accountId, projectCode, body, request);
    }

    public Result<Void> requestProjectTermination(
        Long accountId,
        Long memberId,
        TerminationRequest body,
        HttpServletRequest request
    ) {
        return selectionFlowService.requestProjectTermination(accountId, memberId, body, request);
    }

    public Result<TeacherWorkspaceResponse> getTeacherWorkspace(Long accountId) {
        return selectionFlowService.getTeacherWorkspace(accountId);
    }

    public Result<TeacherWorkspaceProjectResponse> getTeacherWorkspaceProject(Long accountId, String projectCode) {
        return selectionFlowService.getTeacherWorkspaceProject(accountId, projectCode);
    }

    public Result<WorkspaceArtifactResponse> uploadTeacherWorkspaceArtifact(
        Long accountId,
        String projectCode,
        ProjectArtifactType artifactType,
        MultipartFile file,
        HttpServletRequest request
    ) {
        return selectionFlowService.uploadTeacherWorkspaceArtifact(accountId, projectCode, artifactType, file, request);
    }

    public Result<Void> uploadTeacherWorkspacePoster(
        Long accountId,
        String projectCode,
        MultipartFile file,
        HttpServletRequest request
    ) {
        return selectionFlowService.uploadTeacherWorkspacePoster(accountId, projectCode, file, request);
    }

    public Result<Void> saveTeacherWorkspaceSummary(
        Long accountId,
        String projectCode,
        WorkspaceSummaryRequest body,
        HttpServletRequest request
    ) {
        return selectionFlowService.saveTeacherWorkspaceSummary(accountId, projectCode, body, request);
    }

    public Result<Void> selectFinalWorkspaceArtifact(
        Long accountId,
        String projectCode,
        Long artifactId,
        HttpServletRequest request
    ) {
        return selectionFlowService.selectFinalWorkspaceArtifact(accountId, projectCode, artifactId, request);
    }

    public Result<Void> decideWorkspacePosterPublication(
        Long accountId,
        String projectCode,
        PosterPublicationRequest body,
        HttpServletRequest request
    ) {
        return selectionFlowService.decideWorkspacePosterPublication(accountId, projectCode, body, request);
    }

    public Result<Void> saveWorkspaceClosureSurvey(
        Long accountId,
        String projectCode,
        ClosureSurveyRequest body,
        HttpServletRequest request
    ) {
        return selectionFlowService.saveWorkspaceClosureSurvey(accountId, projectCode, body, request);
    }

    public Result<Void> openWorkspaceEvaluationStage(Long accountId, String projectCode, HttpServletRequest request) {
        return selectionFlowService.openWorkspaceEvaluationStage(accountId, projectCode, request);
    }

    public Result<Void> submitTeacherProjectEvaluation(
        Long accountId,
        String projectCode,
        Long memberId,
        TeacherProjectEvaluationRequest body,
        HttpServletRequest request
    ) {
        return selectionFlowService.submitTeacherProjectEvaluation(accountId, projectCode, memberId, body, request);
    }

    public Result<Void> decideProjectTermination(
        Long accountId,
        Long memberId,
        TerminationDecisionRequest body,
        HttpServletRequest request
    ) {
        return selectionFlowService.decideProjectTermination(accountId, memberId, body, request);
    }
}
