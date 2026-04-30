package com.cpt202.backend.controller;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.AnswerProjectQuestionRequest;
import com.cpt202.backend.dto.flow.AssignRoleRequest;
import com.cpt202.backend.dto.flow.ClosureSurveyRequest;
import com.cpt202.backend.dto.flow.DelegateReviewerRequest;
import com.cpt202.backend.dto.flow.FlowNotificationResponse;
import com.cpt202.backend.dto.flow.InterviewInviteRequest;
import com.cpt202.backend.dto.flow.InterviewResponseRequest;
import com.cpt202.backend.dto.flow.OfferBatchRequest;
import com.cpt202.backend.dto.flow.OfferDecisionRequest;
import com.cpt202.backend.dto.flow.PosterPublicationRequest;
import com.cpt202.backend.dto.flow.ProjectDetailResponse;
import com.cpt202.backend.dto.flow.ProjectQuestionResponse;
import com.cpt202.backend.dto.flow.ShowcaseDashboardResponse;
import com.cpt202.backend.dto.flow.StudentApplicationsResponse;
import com.cpt202.backend.dto.flow.StudentApplicationSummaryResponse;
import com.cpt202.backend.dto.flow.StudentDashboardResponse;
import com.cpt202.backend.dto.flow.StudentDelegatedReviewsResponse;
import com.cpt202.backend.dto.flow.StudentMessagesResponse;
import com.cpt202.backend.dto.flow.StudentOverviewResponse;
import com.cpt202.backend.dto.flow.StudentProjectEvaluationRequest;
import com.cpt202.backend.dto.flow.StudentProjectsResponse;
import com.cpt202.backend.dto.flow.StudentWorkspaceResponse;
import com.cpt202.backend.dto.flow.BatchScheduleRequest;
import com.cpt202.backend.dto.flow.PublishProjectRequest;
import com.cpt202.backend.dto.flow.SubmitApplicationRequest;
import com.cpt202.backend.dto.flow.SubmitProjectQuestionRequest;
import com.cpt202.backend.dto.flow.TeacherDashboardResponse;
import com.cpt202.backend.dto.flow.TeacherProjectEvaluationRequest;
import com.cpt202.backend.dto.flow.TeacherWorkspaceProjectResponse;
import com.cpt202.backend.dto.flow.TeacherWorkspaceResponse;
import com.cpt202.backend.dto.flow.TerminationDecisionRequest;
import com.cpt202.backend.dto.flow.TerminationRequest;
import com.cpt202.backend.dto.flow.WorkspaceArtifactResponse;
import com.cpt202.backend.dto.flow.WorkspaceSummaryRequest;
import com.cpt202.backend.enums.ProjectArtifactType;
import java.util.List;
import com.cpt202.backend.service.SelectionFlowService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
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
public class SelectionFlowController {

    private final SelectionFlowService selectionFlowService;

    public SelectionFlowController(SelectionFlowService selectionFlowService) {
        this.selectionFlowService = selectionFlowService;
    }

    @GetMapping("/student/dashboard")
    public Result<StudentDashboardResponse> getStudentDashboard(
        HttpServletRequest request,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String department,
        @RequestParam(required = false) String tag,
        @RequestParam(required = false) String teacherName,
        @RequestParam(required = false) Integer quota
    ) {
        return selectionFlowService.getStudentDashboard(getCurrentAccountId(request), keyword, department, tag, teacherName, quota);
    }

    @GetMapping("/student/overview")
    public Result<StudentOverviewResponse> getStudentOverview(HttpServletRequest request) {
        return selectionFlowService.getStudentOverview(getCurrentAccountId(request));
    }

    @GetMapping("/student/projects")
    public Result<StudentProjectsResponse> getStudentProjects(
        HttpServletRequest request,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String department,
        @RequestParam(required = false) String tag,
        @RequestParam(required = false) String teacherName,
        @RequestParam(required = false) Integer quota
    ) {
        return selectionFlowService.getStudentProjects(getCurrentAccountId(request), keyword, department, tag, teacherName, quota);
    }

    @GetMapping("/teacher/projects/browse")
    public Result<StudentProjectsResponse> getTeacherBrowseProjects(
        HttpServletRequest request,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String department,
        @RequestParam(required = false) String tag,
        @RequestParam(required = false) String teacherName,
        @RequestParam(required = false) Integer quota
    ) {
        return selectionFlowService.getTeacherBrowseProjects(getCurrentAccountId(request), keyword, department, tag, teacherName, quota);
    }

    @GetMapping("/student/favorites")
    public Result<StudentProjectsResponse> getStudentFavoriteProjects(
        HttpServletRequest request,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String department,
        @RequestParam(required = false) String tag,
        @RequestParam(required = false) String teacherName,
        @RequestParam(required = false) Integer quota
    ) {
        return selectionFlowService.getStudentFavoriteProjects(getCurrentAccountId(request), keyword, department, tag, teacherName, quota);
    }

    @GetMapping("/student/applications")
    public Result<StudentApplicationsResponse> getStudentApplications(HttpServletRequest request) {
        return selectionFlowService.getStudentApplications(getCurrentAccountId(request));
    }

    @GetMapping("/student/application-summary")
    public Result<StudentApplicationSummaryResponse> getStudentApplicationSummary(HttpServletRequest request) {
        return selectionFlowService.getStudentApplicationSummary(getCurrentAccountId(request));
    }

    @GetMapping("/student/workspace")
    public Result<StudentWorkspaceResponse> getStudentWorkspace(HttpServletRequest request) {
        return selectionFlowService.getStudentWorkspace(getCurrentAccountId(request));
    }

    @PostMapping(path = "/student/workspace/projects/{projectCode}/artifacts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<WorkspaceArtifactResponse> uploadStudentWorkspaceArtifact(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestParam("artifactType") ProjectArtifactType artifactType,
        @RequestParam("file") MultipartFile file
    ) {
        return selectionFlowService.uploadStudentWorkspaceArtifact(getCurrentAccountId(request), projectCode, artifactType, file, request);
    }

    @PostMapping(path = "/student/workspace/projects/{projectCode}/poster", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Void> uploadStudentWorkspacePoster(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestParam("file") MultipartFile file
    ) {
        return selectionFlowService.uploadStudentWorkspacePoster(getCurrentAccountId(request), projectCode, file, request);
    }

    @PutMapping("/student/workspace/projects/{projectCode}/summary")
    public Result<Void> saveStudentWorkspaceSummary(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestBody WorkspaceSummaryRequest body
    ) {
        return selectionFlowService.saveStudentWorkspaceSummary(getCurrentAccountId(request), projectCode, body, request);
    }

    @PostMapping("/student/workspace/projects/{projectCode}/evaluation")
    public Result<Void> submitStudentProjectEvaluation(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @Valid @RequestBody StudentProjectEvaluationRequest body
    ) {
        return selectionFlowService.submitStudentProjectEvaluation(getCurrentAccountId(request), projectCode, body, request);
    }

    @GetMapping("/student/messages")
    public Result<StudentMessagesResponse> getStudentMessages(HttpServletRequest request) {
        return selectionFlowService.getStudentMessages(getCurrentAccountId(request));
    }

    @GetMapping("/student/delegated-reviews")
    public Result<StudentDelegatedReviewsResponse> getStudentDelegatedReviews(HttpServletRequest request) {
        return selectionFlowService.getStudentDelegatedReviews(getCurrentAccountId(request));
    }

    @GetMapping("/student/notifications")
    public Result<FlowNotificationResponse> getStudentNotifications(HttpServletRequest request) {
        return selectionFlowService.getStudentNotifications(getCurrentAccountId(request));
    }

    @GetMapping("/teacher/notifications")
    public Result<FlowNotificationResponse> getTeacherNotifications(HttpServletRequest request) {
        return selectionFlowService.getTeacherNotifications(getCurrentAccountId(request));
    }

    @PostMapping("/student/favorites/apply-all")
    public Result<Void> applyAllFavorites(HttpServletRequest request) {
        return selectionFlowService.applyAllFavorites(getCurrentAccountId(request));
    }

    @GetMapping("/showcase")
    public Result<ShowcaseDashboardResponse> getShowcaseDashboard(
        HttpServletRequest request,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) Integer year
    ) {
        return selectionFlowService.getShowcaseDashboard(getCurrentAccountId(request), keyword, year);
    }

    @PostMapping("/showcase/{projectCode}/like")
    public Result<Void> likeShowcaseProject(HttpServletRequest request, @PathVariable String projectCode) {
        return selectionFlowService.likeShowcaseProject(getCurrentAccountId(request), projectCode);
    }

    @DeleteMapping("/showcase/{projectCode}/like")
    public Result<Void> unlikeShowcaseProject(HttpServletRequest request, @PathVariable String projectCode) {
        return selectionFlowService.unlikeShowcaseProject(getCurrentAccountId(request), projectCode);
    }

    @PostMapping("/student/applications")
    public Result<Void> submitApplication(HttpServletRequest request, @Valid @RequestBody SubmitApplicationRequest body) {
        return selectionFlowService.submitApplication(getCurrentAccountId(request), body);
    }

    @PostMapping("/student/favorites/{projectCode}")
    public Result<Void> addFavorite(HttpServletRequest request, @PathVariable String projectCode) {
        return selectionFlowService.addFavorite(getCurrentAccountId(request), projectCode);
    }

    @DeleteMapping("/student/favorites/{projectCode}")
    public Result<Void> removeFavorite(HttpServletRequest request, @PathVariable String projectCode) {
        return selectionFlowService.removeFavorite(getCurrentAccountId(request), projectCode);
    }

    @GetMapping("/student/projects/{projectCode}")
    public Result<ProjectDetailResponse> getProjectDetail(@PathVariable String projectCode) {
        return selectionFlowService.getProjectDetail(projectCode);
    }

    @GetMapping("/student/projects/{projectCode}/questions")
    public Result<List<ProjectQuestionResponse>> getProjectQuestions(@PathVariable String projectCode) {
        return selectionFlowService.getProjectQuestions(projectCode);
    }

    @PostMapping("/student/projects/{projectCode}/questions")
    public Result<Void> submitProjectQuestion(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @Valid @RequestBody SubmitProjectQuestionRequest body
    ) {
        return selectionFlowService.submitProjectQuestion(getCurrentAccountId(request), projectCode, body);
    }

    @PostMapping("/teacher/projects/{projectCode}/questions/{questionId}/answer")
    public Result<Void> answerProjectQuestion(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @PathVariable Long questionId,
        @Valid @RequestBody AnswerProjectQuestionRequest body
    ) {
        return selectionFlowService.answerProjectQuestion(getCurrentAccountId(request), projectCode, questionId, body);
    }

    @PostMapping("/student/applications/{applicationId}/withdraw")
    public Result<Void> withdrawApplication(HttpServletRequest request, @PathVariable Long applicationId) {
        return selectionFlowService.withdrawApplication(getCurrentAccountId(request), applicationId, request);
    }

    @PostMapping("/student/applications/withdraw-all")
    public Result<Void> withdrawAll(HttpServletRequest request) {
        return selectionFlowService.withdrawAllPendingApplications(getCurrentAccountId(request), request);
    }

    @PostMapping("/student/members/{memberId}/termination-request")
    public Result<Void> requestProjectTermination(
        HttpServletRequest request,
        @PathVariable Long memberId,
        @Valid @RequestBody TerminationRequest body
    ) {
        return selectionFlowService.requestProjectTermination(getCurrentAccountId(request), memberId, body, request);
    }

    @PostMapping("/student/applications/{applicationId}/interview-response")
    public Result<Void> respondInterview(
        HttpServletRequest request,
        @PathVariable Long applicationId,
        @Valid @RequestBody InterviewResponseRequest body
    ) {
        return selectionFlowService.respondInterview(getCurrentAccountId(request), applicationId, body);
    }

    @PostMapping("/student/applications/{applicationId}/offer-response")
    public Result<Void> decideOffer(
        HttpServletRequest request,
        @PathVariable Long applicationId,
        @Valid @RequestBody OfferDecisionRequest body
    ) {
        return selectionFlowService.decideOffer(getCurrentAccountId(request), applicationId, body);
    }

    @GetMapping("/teacher/dashboard")
    public Result<TeacherDashboardResponse> getTeacherDashboard(
        HttpServletRequest request,
        @RequestParam(required = false) String projectCode,
        @RequestParam(required = false) String department,
        @RequestParam(required = false) String major,
        @RequestParam(required = false) String grade
    ) {
        return selectionFlowService.getTeacherDashboard(getCurrentAccountId(request), projectCode, department, major, grade);
    }

    @GetMapping("/teacher/workspace")
    public Result<TeacherWorkspaceResponse> getTeacherWorkspace(HttpServletRequest request) {
        return selectionFlowService.getTeacherWorkspace(getCurrentAccountId(request));
    }

    @GetMapping("/teacher/workspace/projects/{projectCode}")
    public Result<TeacherWorkspaceProjectResponse> getTeacherWorkspaceProject(HttpServletRequest request, @PathVariable String projectCode) {
        return selectionFlowService.getTeacherWorkspaceProject(getCurrentAccountId(request), projectCode);
    }

    @PostMapping(path = "/teacher/workspace/projects/{projectCode}/artifacts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<WorkspaceArtifactResponse> uploadTeacherWorkspaceArtifact(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestParam("artifactType") ProjectArtifactType artifactType,
        @RequestParam("file") MultipartFile file
    ) {
        return selectionFlowService.uploadTeacherWorkspaceArtifact(getCurrentAccountId(request), projectCode, artifactType, file, request);
    }

    @PostMapping(path = "/teacher/workspace/projects/{projectCode}/poster", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Void> uploadTeacherWorkspacePoster(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestParam("file") MultipartFile file
    ) {
        return selectionFlowService.uploadTeacherWorkspacePoster(getCurrentAccountId(request), projectCode, file, request);
    }

    @PutMapping("/teacher/workspace/projects/{projectCode}/summary")
    public Result<Void> saveTeacherWorkspaceSummary(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestBody WorkspaceSummaryRequest body
    ) {
        return selectionFlowService.saveTeacherWorkspaceSummary(getCurrentAccountId(request), projectCode, body, request);
    }

    @PostMapping("/teacher/workspace/projects/{projectCode}/artifacts/{artifactId}/final")
    public Result<Void> selectFinalWorkspaceArtifact(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @PathVariable Long artifactId
    ) {
        return selectionFlowService.selectFinalWorkspaceArtifact(getCurrentAccountId(request), projectCode, artifactId, request);
    }

    @PostMapping("/teacher/workspace/projects/{projectCode}/poster-publication")
    public Result<Void> decideWorkspacePosterPublication(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @Valid @RequestBody PosterPublicationRequest body
    ) {
        return selectionFlowService.decideWorkspacePosterPublication(getCurrentAccountId(request), projectCode, body, request);
    }

    @PostMapping("/teacher/workspace/projects/{projectCode}/closure-survey")
    public Result<Void> saveWorkspaceClosureSurvey(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestBody ClosureSurveyRequest body
    ) {
        return selectionFlowService.saveWorkspaceClosureSurvey(getCurrentAccountId(request), projectCode, body, request);
    }

    @PostMapping("/teacher/workspace/projects/{projectCode}/finalize")
    public Result<Void> openWorkspaceEvaluationStage(HttpServletRequest request, @PathVariable String projectCode) {
        return selectionFlowService.openWorkspaceEvaluationStage(getCurrentAccountId(request), projectCode, request);
    }

    @PostMapping("/teacher/workspace/projects/{projectCode}/members/{memberId}/evaluation")
    public Result<Void> submitTeacherProjectEvaluation(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @PathVariable Long memberId,
        @Valid @RequestBody TeacherProjectEvaluationRequest body
    ) {
        return selectionFlowService.submitTeacherProjectEvaluation(getCurrentAccountId(request), projectCode, memberId, body, request);
    }

    @PostMapping("/teacher/members/{memberId}/termination-decision")
    public Result<Void> decideProjectTermination(
        HttpServletRequest request,
        @PathVariable Long memberId,
        @Valid @RequestBody TerminationDecisionRequest body
    ) {
        return selectionFlowService.decideProjectTermination(getCurrentAccountId(request), memberId, body, request);
    }

    @PostMapping("/teacher/applications/{applicationId}/interview")
    public Result<Void> inviteInterview(
        HttpServletRequest request,
        @PathVariable Long applicationId,
        @Valid @RequestBody InterviewInviteRequest body
    ) {
        return selectionFlowService.inviteInterview(getCurrentAccountId(request), applicationId, body);
    }

    @PostMapping("/teacher/schedule")
    public Result<Void> batchScheduleInterviews(HttpServletRequest request, @Valid @RequestBody BatchScheduleRequest body) {
        return selectionFlowService.batchScheduleInterviews(getCurrentAccountId(request), body, request);
    }

    @PostMapping("/teacher/projects")
    public Result<Void> publishProject(HttpServletRequest request, @Valid @RequestBody PublishProjectRequest body) {
        return selectionFlowService.publishProject(getCurrentAccountId(request), body);
    }

    @PostMapping("/teacher/offers")
    public Result<Void> issueOffers(HttpServletRequest request, @Valid @RequestBody OfferBatchRequest body) {
        return selectionFlowService.issueOffers(getCurrentAccountId(request), body, request);
    }

    @PostMapping("/student/delegated/offers")
    public Result<Void> delegatedIssueOffers(HttpServletRequest request, @Valid @RequestBody OfferBatchRequest body) {
        return selectionFlowService.issueOffers(getCurrentAccountId(request), body, request);
    }

    @PostMapping("/teacher/applications/{applicationId}/role")
    public Result<Void> assignRole(
        HttpServletRequest request,
        @PathVariable Long applicationId,
        @Valid @RequestBody AssignRoleRequest body
    ) {
        return selectionFlowService.assignRole(getCurrentAccountId(request), applicationId, body);
    }

    @PostMapping("/teacher/projects/{projectCode}/second-round-request")
    public Result<Void> requestSecondRound(HttpServletRequest request, @PathVariable String projectCode) {
        return selectionFlowService.requestSecondRound(getCurrentAccountId(request), projectCode);
    }

    @PostMapping("/teacher/projects/{projectCode}/delegate")
    public Result<Void> delegateReviewer(
        HttpServletRequest request,
        @PathVariable String projectCode,
        @RequestBody DelegateReviewerRequest body
    ) {
        return selectionFlowService.delegateReviewer(getCurrentAccountId(request), projectCode, body);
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
