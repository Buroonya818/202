package com.cpt202.backend.integration.flow;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectClosure;
import com.cpt202.backend.entity.ProjectShowcaseProfile;
import com.cpt202.backend.enums.PosterPublicationState;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectClosureRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.ProjectShowcaseProfileRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WorkspaceOutcomeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectClosureRepository projectClosureRepository;

    @Autowired
    private ProjectShowcaseProfileRepository projectShowcaseProfileRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    @DisplayName("Workspace should share one poster and one 300-char summary between student, teacher, and detail page")
    void shouldShareSingleWorkspaceOutcomeAcrossRolesAndProjectDetail() throws Exception {
        String studentToken = loginAndGetToken("yuki.chen24", "Password123!");
        String teacherToken = loginAndGetToken("prof.sun", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");
        long applicationId = submitApplicationAndGetId(studentToken, projectCode);
        acceptApplication(studentToken, teacherToken, applicationId, projectCode);

        uploadStudentPoster(studentToken, projectCode, "workspace-poster.pdf");
        JsonNode summaryResult = putJson(
            "/api/flow/teacher/workspace/projects/" + projectCode + "/summary",
            teacherToken,
            Map.of("summary", "A concise outcome summary written once and shared by the whole project team.")
        );
        assertBusinessSuccess(summaryResult);

        JsonNode studentWorkspace = getJson("/api/flow/student/workspace", studentToken);
        JsonNode studentProject = findWorkspaceProjectByProjectCode(studentWorkspace.path("data").path("activeProjects"), projectCode);
        JsonNode studentClosure = studentProject.path("closure");
        assertThat(studentClosure.path("posterUrl").asText()).contains("/uploads/workspace/" + projectCode);
        assertThat(studentClosure.path("posterOriginalFilename").asText()).isEqualTo("workspace-poster.pdf");
        assertThat(studentClosure.path("posterUpdatedByName").asText()).isEqualTo("Yuki Chen");
        assertThat(studentClosure.path("projectSummary").asText()).isEqualTo("A concise outcome summary written once and shared by the whole project team.");
        assertThat(studentClosure.path("summaryUpdatedByName").asText()).isEqualTo("Dr. Haoran Sun");

        JsonNode publishResult = postJson(
            "/api/flow/teacher/workspace/projects/" + projectCode + "/poster-publication",
            teacherToken,
            Map.of("publish", true)
        );
        assertBusinessSuccess(publishResult);

        JsonNode lockedWorkspace = getJson("/api/flow/student/workspace", studentToken);
        JsonNode lockedProject = findWorkspaceProjectByProjectCode(lockedWorkspace.path("data").path("activeProjects"), projectCode);
        JsonNode lockedClosure = lockedProject.path("closure");
        assertThat(lockedProject.path("projectStatus").asText()).isEqualTo("COMPLETED");
        assertThat(lockedClosure.path("closureStatus").asText()).isEqualTo("COMPLETED");
        assertThat(lockedClosure.path("canUpload").asBoolean()).isFalse();
        assertThat(lockedClosure.path("canSubmitStudentEvaluation").asBoolean()).isTrue();

        JsonNode editAfterDecision = putJson(
            "/api/flow/student/workspace/projects/" + projectCode + "/summary",
            studentToken,
            Map.of("summary", "This edit should be locked after the publication decision.")
        );
        assertBusinessFailure(editAfterDecision, 400);

        JsonNode projectDetail = getJson("/api/flow/student/projects/" + projectCode, studentToken);
        assertThat(projectDetail.path("data").path("outcomePublished").asBoolean()).isTrue();
        assertThat(projectDetail.path("data").path("outcomePosterUrl").asText()).isEqualTo(studentClosure.path("posterUrl").asText());
        assertThat(projectDetail.path("data").path("outcomeSummary").asText()).isEqualTo("A concise outcome summary written once and shared by the whole project team.");

        JsonNode showcase = getJson("/api/flow/showcase", studentToken);
        JsonNode showcaseProject = findShowcaseProjectByProjectCode(showcase.path("data").path("projects"), projectCode);
        assertThat(showcaseProject.path("cover").asText()).isEqualTo(studentClosure.path("posterUrl").asText());

        int likesBeforeTeacherLike = showcaseProject.path("likes").asInt();
        assertBusinessSuccess(postJson("/api/flow/showcase/" + projectCode + "/like", teacherToken, Map.of()));
        JsonNode teacherShowcase = getJson("/api/flow/showcase", teacherToken);
        JsonNode teacherLikedProject = findShowcaseProjectByProjectCode(teacherShowcase.path("data").path("projects"), projectCode);
        assertThat(teacherLikedProject.path("liked").asBoolean()).isTrue();
        assertThat(teacherLikedProject.path("likes").asInt()).isEqualTo(likesBeforeTeacherLike + 1);
    }

    @Test
    @DisplayName("Workspace summary should reject text longer than 300 characters")
    void shouldRejectWorkspaceSummaryLongerThan300Characters() throws Exception {
        String studentToken = loginAndGetToken("yuki.chen24", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");
        long applicationId = submitApplicationAndGetId(studentToken, projectCode);
        acceptApplication(studentToken, loginAndGetToken("prof.sun", "Password123!"), applicationId, projectCode);

        JsonNode result = putJson(
            "/api/flow/student/workspace/projects/" + projectCode + "/summary",
            studentToken,
            Map.of("summary", "x".repeat(301))
        );

        assertThat(result.path("code").asInt()).isEqualTo(400);
        assertThat(result.path("message").asText()).isEqualTo("Project summary must be at most 300 characters");
    }

    @Test
    @DisplayName("Workspace closure response should expose only poster summary and evaluation state")
    void shouldExposeOnlyPosterSummaryClosureContract() throws Exception {
        String teacherToken = loginAndGetToken("prof.sun", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");

        JsonNode teacherProject = getJson("/api/flow/teacher/workspace/projects/" + projectCode, teacherToken);
        JsonNode closure = teacherProject.path("data").path("closure");

        assertThat(closure.has("posterUrl")).isTrue();
        assertThat(closure.has("projectSummary")).isTrue();
        assertNoJsonField(closure, "finalWork");
        assertNoJsonField(closure, "finalPoster");
        assertNoJsonField(closure, "workArtifacts");
        assertNoJsonField(closure, "posterArtifacts");
        assertNoJsonField(closure, "teacherSurvey");
        assertNoJsonField(closure, "canOpenEvaluation");
    }

    @Test
    @DisplayName("Poster publication should be modeled as one explicit tri-state while preserving public behavior")
    void shouldModelPosterPublicationAsSingleTriState() throws Exception {
        String studentToken = loginAndGetToken("yuki.chen24", "Password123!");
        String sunTeacherToken = loginAndGetToken("prof.sun", "Password123!");
        String sunProjectCode = seedCompletedProjectWithUndecidedClosureAndProfile("prof.sun", "sun-undecided.pdf", "/posters/sun-fallback.pdf");

        ProjectClosure undecidedClosure = projectClosureRepository.findById(sunProjectCode).orElseThrow();
        assertThat(undecidedClosure.getPosterPublicationState()).isEqualTo(PosterPublicationState.UNDECIDED);

        JsonNode undecidedDetail = getJson("/api/flow/student/projects/" + sunProjectCode, studentToken);
        assertThat(undecidedDetail.path("data").path("outcomePublished").asBoolean()).isTrue();
        assertThat(undecidedDetail.path("data").path("outcomePosterUrl").asText()).isEqualTo("/posters/sun-fallback.pdf");
        JsonNode undecidedShowcase = getJson("/api/flow/showcase", studentToken);
        assertThat(findShowcaseProjectByProjectCode(undecidedShowcase.path("data").path("projects"), sunProjectCode).path("cover").asText())
            .isEqualTo("/posters/sun-fallback.pdf");

        assertBusinessSuccess(postJson(
            "/api/flow/teacher/workspace/projects/" + sunProjectCode + "/poster-publication",
            sunTeacherToken,
            Map.of("publish", true)
        ));
        ProjectClosure publishedClosure = projectClosureRepository.findById(sunProjectCode).orElseThrow();
        assertThat(publishedClosure.getPosterPublicationState()).isEqualTo(PosterPublicationState.PUBLISHED);

        JsonNode publishedWorkspace = getJson("/api/flow/teacher/workspace/projects/" + sunProjectCode, sunTeacherToken);
        JsonNode publishedClosureJson = publishedWorkspace.path("data").path("closure");
        assertThat(publishedWorkspace.path("data").path("project").path("status").asText()).isEqualTo("COMPLETED");
        assertThat(publishedClosureJson.path("closureStatus").asText()).isEqualTo("COMPLETED");
        assertThat(publishedClosureJson.path("posterPublishDecision").asBoolean()).isTrue();
        assertThat(publishedClosureJson.path("posterPublished").asBoolean()).isTrue();
        JsonNode publishedDetail = getJson("/api/flow/student/projects/" + sunProjectCode, studentToken);
        assertThat(publishedDetail.path("data").path("outcomePosterUrl").asText()).contains("sun-undecided.pdf");
        JsonNode publishedShowcase = getJson("/api/flow/showcase", studentToken);
        assertThat(findShowcaseProjectByProjectCode(publishedShowcase.path("data").path("projects"), sunProjectCode).path("cover").asText())
            .contains("sun-undecided.pdf");

        String wangTeacherToken = loginAndGetToken("prof.wang", "Password123!");
        String wangProjectCode = seedCompletedProjectWithUndecidedClosureAndProfile("prof.wang", "wang-private.pdf", "/posters/wang-fallback.pdf");
        assertBusinessSuccess(postJson(
            "/api/flow/teacher/workspace/projects/" + wangProjectCode + "/poster-publication",
            wangTeacherToken,
            Map.of("publish", false)
        ));
        ProjectClosure privateClosure = projectClosureRepository.findById(wangProjectCode).orElseThrow();
        assertThat(privateClosure.getPosterPublicationState()).isEqualTo(PosterPublicationState.PRIVATE);

        JsonNode privateWorkspace = getJson("/api/flow/teacher/workspace/projects/" + wangProjectCode, wangTeacherToken);
        JsonNode privateClosureJson = privateWorkspace.path("data").path("closure");
        assertThat(privateWorkspace.path("data").path("project").path("status").asText()).isEqualTo("COMPLETED");
        assertThat(privateClosureJson.path("closureStatus").asText()).isEqualTo("COMPLETED");
        assertThat(privateClosureJson.path("posterPublishDecision").asBoolean()).isFalse();
        assertThat(privateClosureJson.path("posterPublished").asBoolean()).isFalse();
        JsonNode privateDetail = getJson("/api/flow/student/projects/" + wangProjectCode, studentToken);
        assertThat(privateDetail.path("data").path("outcomePublished").asBoolean()).isFalse();
        assertThat(privateDetail.path("data").path("outcomePosterUrl").isMissingNode() || privateDetail.path("data").path("outcomePosterUrl").isNull()).isTrue();
        JsonNode privateShowcase = getJson("/api/flow/showcase", studentToken);
        assertThat(containsShowcaseProject(privateShowcase.path("data").path("projects"), wangProjectCode)).isFalse();
    }

    @Test
    @DisplayName("Final work artifact and manual evaluation endpoints should be retired")
    void shouldRetireFinalWorkWorkspaceEndpoints() throws Exception {
        String studentToken = loginAndGetToken("yuki.chen24", "Password123!");
        String teacherToken = loginAndGetToken("prof.sun", "Password123!");
        MockMultipartFile file = new MockMultipartFile(
            "file",
            "old-final-work.pdf",
            "application/pdf",
            "old-final-work".getBytes()
        );

        mockMvc.perform(multipart("/api/flow/student/workspace/projects/{projectCode}/artifacts", "PROJ-OLD-0000")
                .file(file)
                .param("artifactType", "WORK")
                .header(HttpHeaders.AUTHORIZATION, bearer(studentToken)))
            .andExpect(status().isNotFound());

        mockMvc.perform(multipart("/api/flow/teacher/workspace/projects/{projectCode}/artifacts", "PROJ-OLD-0000")
                .file(file)
                .param("artifactType", "WORK")
                .header(HttpHeaders.AUTHORIZATION, bearer(teacherToken)))
            .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/flow/teacher/workspace/projects/{projectCode}/artifacts/{artifactId}/final", "PROJ-OLD-0000", 1L)
                .header(HttpHeaders.AUTHORIZATION, bearer(teacherToken)))
            .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/flow/teacher/workspace/projects/{projectCode}/closure-survey", "PROJ-OLD-0000")
                .header(HttpHeaders.AUTHORIZATION, bearer(teacherToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/flow/teacher/workspace/projects/{projectCode}/finalize", "PROJ-OLD-0000")
                .header(HttpHeaders.AUTHORIZATION, bearer(teacherToken)))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Keeping outcome private should require a poster, allow empty summary, lock outcome, and stay out of public surfaces")
    void shouldKeepWorkspaceOutcomePrivateAfterPosterDecision() throws Exception {
        String studentToken = loginAndGetToken("yuki.chen24", "Password123!");
        String teacherToken = loginAndGetToken("prof.sun", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");
        long applicationId = submitApplicationAndGetId(studentToken, projectCode);
        acceptApplication(studentToken, teacherToken, applicationId, projectCode);

        JsonNode privateWithoutPoster = postJson(
            "/api/flow/teacher/workspace/projects/" + projectCode + "/poster-publication",
            teacherToken,
            Map.of("publish", false)
        );
        assertBusinessFailure(privateWithoutPoster, 400);

        uploadStudentPoster(studentToken, projectCode, "private-outcome.pdf");
        JsonNode privateDecision = postJson(
            "/api/flow/teacher/workspace/projects/" + projectCode + "/poster-publication",
            teacherToken,
            Map.of("publish", false)
        );
        assertBusinessSuccess(privateDecision);

        JsonNode studentWorkspace = getJson("/api/flow/student/workspace", studentToken);
        JsonNode project = findWorkspaceProjectByProjectCode(studentWorkspace.path("data").path("activeProjects"), projectCode);
        JsonNode closure = project.path("closure");
        assertThat(project.path("projectStatus").asText()).isEqualTo("COMPLETED");
        assertThat(closure.path("closureStatus").asText()).isEqualTo("COMPLETED");
        assertThat(closure.path("posterPublishDecision").asBoolean()).isFalse();
        assertThat(closure.path("posterPublished").asBoolean()).isFalse();
        assertThat(closure.path("posterUrl").asText()).contains("/uploads/workspace/" + projectCode);
        assertThat(closure.path("projectSummary").isMissingNode() || closure.path("projectSummary").isNull()).isTrue();
        assertThat(closure.path("canUpload").asBoolean()).isFalse();
        assertThat(closure.path("canSubmitTeacherEvaluation").asBoolean()).isTrue();

        JsonNode teacherProject = getJson("/api/flow/teacher/workspace/projects/" + projectCode, teacherToken);
        long memberId = teacherProject.path("data").path("teamMembers").get(0).path("memberId").asLong();
        assertBusinessSuccess(postJson(
            "/api/flow/teacher/workspace/projects/" + projectCode + "/members/" + memberId + "/evaluation",
            teacherToken,
            Map.of("teacherAdvice", "Strong delivery and thoughtful final reflection.")
        ));

        JsonNode advisedWorkspace = getJson("/api/flow/student/workspace", studentToken);
        JsonNode advisedProject = findWorkspaceProjectByProjectCode(advisedWorkspace.path("data").path("activeProjects"), projectCode);
        JsonNode teacherEvaluation = advisedProject.path("evaluation");
        assertThat(teacherEvaluation.path("teacherEvaluated").asBoolean()).isTrue();
        assertThat(teacherEvaluation.path("teacherAdvice").asText()).isEqualTo("Strong delivery and thoughtful final reflection.");

        JsonNode projectDetail = getJson("/api/flow/student/projects/" + projectCode, studentToken);
        assertThat(projectDetail.path("data").path("outcomePublished").asBoolean()).isFalse();
        assertThat(projectDetail.path("data").path("outcomePosterUrl").isMissingNode() || projectDetail.path("data").path("outcomePosterUrl").isNull()).isTrue();
        assertThat(projectDetail.path("data").path("outcomeSummary").isMissingNode() || projectDetail.path("data").path("outcomeSummary").isNull()).isTrue();

        JsonNode showcase = getJson("/api/flow/showcase", studentToken);
        assertThat(containsShowcaseProject(showcase.path("data").path("projects"), projectCode)).isFalse();
    }

    @Test
    @DisplayName("Anonymous student evaluation should expose only submitted state to student and no student signal to teacher")
    void shouldProtectAnonymousStudentEvaluationInWorkspaceResponses() throws Exception {
        String studentToken = loginAndGetToken("yuki.chen24", "Password123!");
        String teacherToken = loginAndGetToken("prof.sun", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");
        long applicationId = submitApplicationAndGetId(studentToken, projectCode);
        acceptApplication(studentToken, teacherToken, applicationId, projectCode);

        uploadStudentPoster(studentToken, projectCode, "anonymous-evaluation.pdf");
        assertBusinessSuccess(postJson(
            "/api/flow/teacher/workspace/projects/" + projectCode + "/poster-publication",
            teacherToken,
            Map.of("publish", true)
        ));

        JsonNode completedWorkspace = getJson("/api/flow/student/workspace", studentToken);
        JsonNode completedProject = findWorkspaceProjectByProjectCode(completedWorkspace.path("data").path("activeProjects"), projectCode);
        assertThat(completedProject.path("projectStatus").asText()).isEqualTo("COMPLETED");
        assertThat(completedProject.path("closure").path("closureStatus").asText()).isEqualTo("COMPLETED");
        assertBusinessSuccess(postJson(
            "/api/flow/student/workspace/projects/" + projectCode + "/evaluation",
            studentToken,
            Map.of(
                "rating", 5,
                "review", "This anonymous feedback should not leak through workspace JSON.",
                "survey", Map.of("clarity", "excellent")
            )
        ));

        JsonNode studentWorkspace = getJson("/api/flow/student/workspace", studentToken);
        JsonNode studentProject = findWorkspaceProjectByProjectCode(studentWorkspace.path("data").path("activeProjects"), projectCode);
        JsonNode studentEvaluation = studentProject.path("evaluation");
        assertThat(studentEvaluation.path("studentEvaluated").asBoolean()).isTrue();
        assertThat(studentEvaluation.path("studentRating").isMissingNode() || studentEvaluation.path("studentRating").isNull()).isTrue();
        assertThat(studentEvaluation.path("studentReview").isMissingNode() || studentEvaluation.path("studentReview").isNull()).isTrue();
        assertThat(studentEvaluation.path("studentSurvey").isMissingNode() || studentEvaluation.path("studentSurvey").isNull()).isTrue();

        JsonNode teacherProject = getJson("/api/flow/teacher/workspace/projects/" + projectCode, teacherToken);
        JsonNode teacherClosure = teacherProject.path("data").path("closure");
        assertThat(teacherClosure.path("studentEvaluationCompletedCount").asInt()).isZero();
        JsonNode teacherMember = teacherProject.path("data").path("teamMembers").get(0);
        JsonNode teacherEvaluation = teacherMember.path("evaluation");
        assertThat(teacherEvaluation.path("studentEvaluated").asBoolean()).isFalse();
        assertThat(teacherEvaluation.path("studentRating").isMissingNode() || teacherEvaluation.path("studentRating").isNull()).isTrue();
        assertThat(teacherEvaluation.path("studentReview").isMissingNode() || teacherEvaluation.path("studentReview").isNull()).isTrue();
        assertThat(teacherEvaluation.path("studentSurvey").isMissingNode() || teacherEvaluation.path("studentSurvey").isNull()).isTrue();
    }

    @Test
    @DisplayName("Rejected exit members should still participate in workspace evaluation")
    void shouldAllowRejectedExitMemberToParticipateInWorkspaceEvaluation() throws Exception {
        String studentToken = loginAndGetToken("yuki.chen24", "Password123!");
        String teacherToken = loginAndGetToken("prof.sun", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");
        long applicationId = submitApplicationAndGetId(studentToken, projectCode);
        acceptApplication(studentToken, teacherToken, applicationId, projectCode);

        JsonNode initialWorkspace = getJson("/api/flow/student/workspace", studentToken);
        JsonNode initialProject = findWorkspaceProjectByProjectCode(initialWorkspace.path("data").path("activeProjects"), projectCode);
        long memberId = initialProject.path("memberId").asLong();
        assertBusinessSuccess(postJson(
            "/api/flow/student/members/" + memberId + "/termination-request",
            studentToken,
            Map.of("reason", "I want to leave before closure.")
        ));
        assertBusinessFailure(postJson(
            "/api/flow/teacher/members/" + memberId + "/termination-decision",
            teacherToken,
            Map.of("approved", false, "feedback", "")
        ), 400);
        assertBusinessSuccess(postJson(
            "/api/flow/teacher/members/" + memberId + "/termination-decision",
            teacherToken,
            Map.of("approved", false, "feedback", "Please stay on the project and finish the poster.")
        ));

        uploadStudentPoster(studentToken, projectCode, "rejected-exit-evaluation.pdf");
        assertBusinessSuccess(postJson(
            "/api/flow/teacher/workspace/projects/" + projectCode + "/poster-publication",
            teacherToken,
            Map.of("publish", true)
        ));

        JsonNode studentEvaluationAttempt = postJson(
            "/api/flow/student/workspace/projects/" + projectCode + "/evaluation",
            studentToken,
            Map.of("rating", 4, "review", "I stayed on the project and should still evaluate it.", "survey", Map.of())
        );
        assertBusinessSuccess(studentEvaluationAttempt);

        JsonNode teacherEvaluationAttempt = postJson(
            "/api/flow/teacher/workspace/projects/" + projectCode + "/members/" + memberId + "/evaluation",
            teacherToken,
            Map.of("teacherAdvice", "Thank you for staying on the project.", "survey", Map.of())
        );
        assertBusinessSuccess(teacherEvaluationAttempt);

        JsonNode studentWorkspace = getJson("/api/flow/student/workspace", studentToken);
        JsonNode studentProject = findWorkspaceProjectByProjectCode(studentWorkspace.path("data").path("activeProjects"), projectCode);
        assertThat(studentProject.path("teacherFeedback").asText()).isEqualTo("Please stay on the project and finish the poster.");
        assertThat(studentProject.path("evaluation").path("studentEvaluated").asBoolean()).isTrue();
        assertThat(studentProject.path("evaluation").path("teacherEvaluated").asBoolean()).isTrue();
        assertThat(studentProject.path("evaluation").path("teacherAdvice").asText()).isEqualTo("Thank you for staying on the project.");
        assertThat(studentProject.path("closure").path("studentEvaluationCompletedCount").asInt()).isEqualTo(1);
        assertThat(studentProject.path("closure").path("teacherEvaluationCompletedCount").asInt()).isEqualTo(1);

        JsonNode teacherProject = getJson("/api/flow/teacher/workspace/projects/" + projectCode, teacherToken);
        JsonNode teacherMember = findTeacherWorkspaceMemberById(teacherProject.path("data").path("teamMembers"), memberId);
        assertThat(teacherMember.path("teacherFeedback").asText()).isEqualTo("Please stay on the project and finish the poster.");
        assertThat(teacherMember.path("evaluation").path("teacherEvaluated").asBoolean()).isTrue();
        assertThat(teacherProject.path("data").path("closure").path("studentEvaluationCompletedCount").asInt()).isZero();
        assertThat(teacherProject.path("data").path("closure").path("teacherEvaluationCompletedCount").asInt()).isEqualTo(1);
    }

    private void uploadStudentPoster(String token, String projectCode, String filename) throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file",
            filename,
            "application/pdf",
            "poster-pdf-content".getBytes()
        );
        MvcResult result = mockMvc.perform(multipart("/api/flow/student/workspace/projects/{projectCode}/poster", projectCode)
                .file(file)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();
        assertBusinessSuccess(objectMapper.readTree(result.getResponse().getContentAsString()));
    }

    private String seedCompletedProjectWithUndecidedClosureAndProfile(String teacherUsername, String closurePosterFilename, String profilePosterUrl) {
        String projectCode = findFirstAvailableProjectCodeForTeacher(teacherUsername);
        Project project = projectRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalStateException("Project not found: " + projectCode));
        project.setStatus(ProjectStatus.COMPLETED);
        projectRepository.saveAndFlush(project);

        ProjectClosure closure = ProjectClosure.builder()
            .project(project)
            .projectCode(projectCode)
            .posterUrl("/uploads/workspace/" + projectCode + "/" + closurePosterFilename)
            .posterOriginalFilename(closurePosterFilename)
            .posterPublicationState(PosterPublicationState.UNDECIDED)
            .projectSummary("Seeded closure summary")
            .build();
        entityManager.persist(closure);

        ProjectShowcaseProfile profile = projectShowcaseProfileRepository.findById(projectCode).orElse(null);
        if (profile == null) {
            profile = ProjectShowcaseProfile.builder()
                .project(project)
                .projectCode(projectCode)
                .build();
            entityManager.persist(profile);
        }
        profile.setPosterUrl(profilePosterUrl);
        profile.setAcademicYear(2026);
        profile.setLikesCount(0);
        profile.setIsExcellent(false);
        entityManager.flush();
        return projectCode;
    }

    private long submitApplicationAndGetId(String studentToken, String projectCode) throws Exception {
        Account studentAccount = accountRepository.findByUsernameIgnoreCase("yuki.chen24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        List<Map<String, Object>> resumeMetadata = studentAccount.getStudent().getResumeMetadata();
        assertThat(resumeMetadata).as("seeded student resume metadata").isNotEmpty();
        Object resumeUrl = resumeMetadata.getFirst().get("url");
        assertThat(resumeUrl).isInstanceOf(String.class);
        JsonNode submitResult = postJson(
            "/api/flow/student/applications",
            studentToken,
            Map.of(
                "projectCode", projectCode,
                "selectedResumeUrl", resumeUrl,
                "motivation", "Workspace outcome regression",
                "groupLeaderRequest", false
            )
        );
        assertBusinessSuccess(submitResult);

        JsonNode applications = getJson("/api/flow/student/applications", studentToken);
        return findApplicationByProjectCode(applications.path("data").path("applications"), projectCode)
            .path("applicationId")
            .asLong();
    }

    private void acceptApplication(String studentToken, String teacherToken, long applicationId, String projectCode) throws Exception {
        String selectedSlot = "2026-05-05 10:00:00";
        assertBusinessSuccess(postJson(
            "/api/flow/teacher/schedule",
            teacherToken,
            Map.of(
                "applicationIds", List.of(applicationId),
                "mode", "online",
                "locationOrLink", "https://meeting.example/outcome",
                "slots", List.of(selectedSlot, "2026-05-05 10:30:00")
            )
        ));
        assertBusinessSuccess(postJson(
            "/api/flow/student/applications/" + applicationId + "/interview-response",
            studentToken,
            Map.of("accepted", true, "selectedSlot", selectedSlot)
        ));
        assertBusinessSuccess(postJson(
            "/api/flow/teacher/offers",
            teacherToken,
            Map.of("projectCode", projectCode, "offerApplicationIds", List.of(applicationId))
        ));
        assertBusinessSuccess(postJson(
            "/api/flow/student/applications/" + applicationId + "/offer-response",
            studentToken,
            Map.of("accepted", true)
        ));
    }

    private JsonNode getJson(String url, String token) throws Exception {
        MvcResult result = mockMvc.perform(get(url)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode postJson(String url, String token, Object body) throws Exception {
        MvcResult result = mockMvc.perform(post(url)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode putJson(String url, String token, Object body) throws Exception {
        MvcResult result = mockMvc.perform(put(url)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private void assertBusinessSuccess(JsonNode response) {
        assertThat(response.path("code").asInt()).isEqualTo(200);
    }

    private void assertBusinessFailure(JsonNode response, int expectedCode) {
        assertThat(response.path("code").asInt()).isEqualTo(expectedCode);
    }

    private void assertNoJsonField(JsonNode node, String fieldName) {
        assertThat(node.has(fieldName)).as("retired JSON field %s should not be present", fieldName).isFalse();
    }

    private JsonNode findApplicationByProjectCode(JsonNode applications, String projectCode) {
        for (JsonNode application : applications) {
            if (projectCode.equals(application.path("projectCode").asText())) {
                return application;
            }
        }
        throw new IllegalStateException("Application not found for project: " + projectCode);
    }

    private JsonNode findWorkspaceProjectByProjectCode(JsonNode projects, String projectCode) {
        for (JsonNode project : projects) {
            if (projectCode.equals(project.path("projectCode").asText())) {
                return project;
            }
        }
        throw new IllegalStateException("Workspace project not found: " + projectCode);
    }

    private JsonNode findTeacherWorkspaceMemberById(JsonNode members, long memberId) {
        for (JsonNode member : members) {
            if (memberId == member.path("memberId").asLong()) {
                return member;
            }
        }
        throw new IllegalStateException("Workspace member not found: " + memberId);
    }

    private JsonNode findShowcaseProjectByProjectCode(JsonNode projects, String projectCode) {
        for (JsonNode project : projects) {
            if (projectCode.equals(project.path("projectCode").asText())) {
                return project;
            }
        }
        throw new IllegalStateException("Showcase project not found: " + projectCode);
    }

    private boolean containsShowcaseProject(JsonNode projects, String projectCode) {
        for (JsonNode project : projects) {
            if (projectCode.equals(project.path("projectCode").asText())) {
                return true;
            }
        }
        return false;
    }

    private String findFirstAvailableProjectCodeForTeacher(String teacherUsername) {
        Account teacherAccount = accountRepository.findByUsernameIgnoreCase(teacherUsername)
            .orElseThrow(() -> new IllegalStateException("Teacher account not found: " + teacherUsername));
        return projectRepository.findByTeacherTeacherId(teacherAccount.getTeacher().getTeacherId()).stream()
            .filter(project -> project.getStatus() == ProjectStatus.AVAILABLE)
            .sorted(Comparator.comparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .map(Project::getProjectCode)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No available project found for " + teacherUsername));
    }

    private String loginAndGetToken(String loginId, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"loginId":"%s","password":"%s"}
                    """.formatted(loginId, password)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(200);
        String token = response.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
