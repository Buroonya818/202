package com.cpt202.backend.integration.flow;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationInterview;
import com.cpt202.backend.entity.ApplicationOffer;
import com.cpt202.backend.entity.ApplicationSubmission;
import com.cpt202.backend.entity.ApplicationWithdrawal;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ApplicationWithdrawalReason;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationInterviewRepository;
import com.cpt202.backend.repository.ApplicationOfferRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ApplicationSubmissionRepository;
import com.cpt202.backend.repository.ApplicationWithdrawalRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApplicationInterviewFlowFixIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApplicationInterviewRepository applicationInterviewRepository;

    @Autowired
    private ApplicationOfferRepository applicationOfferRepository;

    @Autowired
    private ApplicationSubmissionRepository applicationSubmissionRepository;

    @Autowired
    private ApplicationWithdrawalRepository applicationWithdrawalRepository;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private SystemPolicySettingsRepository settingsRepository;

    @Test
    @DisplayName("学生提交申请后教师应能在处理列表和通知中心收到申请")
    void shouldExposeSubmittedApplicationToTeacherDashboardAndNotifications() throws Exception {
        String studentToken = loginAndGetToken("yuki.chen24", "Password123!");
        String teacherToken = loginAndGetToken("prof.sun", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");

        long applicationId = submitApplicationAndGetId(
            studentToken,
            projectCode,
            resumeUrlOf("yuki.chen24"),
            "Teacher receive application regression"
        );

        JsonNode teacherDashboard = getJson("/api/flow/teacher/dashboard", teacherToken);
        JsonNode visibleApplication = findApplicationById(teacherDashboard.path("data").path("applications"), applicationId);
        assertThat(visibleApplication.path("projectCode").asText()).isEqualTo(projectCode);
        assertThat(visibleApplication.path("status").asText()).isEqualTo("PENDING");
        assertThat(visibleApplication.path("phase").asText()).isEqualTo("SUBMITTED");
        assertThat(visibleApplication.path("visibleInProcessingList").asBoolean()).isTrue();

        JsonNode notifications = getJson("/api/flow/teacher/notifications", teacherToken);
        assertThat(notificationCategories(notifications.path("data").path("items")))
            .contains("APPLICATION_SUBMITTED");
    }

    @Test
    @DisplayName("Only the project owner teacher can make application decisions")
    void shouldRestrictApplicationDecisionsToProjectOwnerTeacher() throws Exception {
        String studentToken = loginAndGetToken("li.hua24", "Password123!");
        String ownerTeacherToken = loginAndGetToken("prof.sun", "Password123!");
        String nonOwnerTeacherToken = loginAndGetToken("prof.wang", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");
        String selectedSlot = "2026-05-06 10:00:00";

        long applicationId = submitApplicationAndGetId(
            studentToken,
            projectCode,
            resumeUrlOf("li.hua24"),
            "Owner-only teacher decision coverage"
        );

        JsonNode scheduleResult = postJson(
            "/api/flow/teacher/schedule",
            ownerTeacherToken,
            Map.of(
                "applicationIds", List.of(applicationId),
                "mode", "online",
                "locationOrLink", "https://meeting.example/owner-only",
                "slots", List.of(selectedSlot, "2026-05-06 10:30:00")
            )
        );
        assertBusinessSuccess(scheduleResult);

        JsonNode interviewResponseResult = postJson(
            "/api/flow/student/applications/" + applicationId + "/interview-response",
            studentToken,
            Map.of(
                "accepted", true,
                "selectedSlot", selectedSlot
            )
        );
        assertBusinessSuccess(interviewResponseResult);

        JsonNode nonOwnerOfferResult = postJson(
            "/api/flow/teacher/offers",
            nonOwnerTeacherToken,
            Map.of(
                "projectCode", projectCode,
                "offerApplicationIds", List.of(applicationId)
            )
        );
        assertBusinessFailure(nonOwnerOfferResult, 403, "Only the project supervisor can decide applications");

        JsonNode ownerOfferResult = postJson(
            "/api/flow/teacher/offers",
            ownerTeacherToken,
            Map.of(
                "projectCode", projectCode,
                "offerApplicationIds", List.of(applicationId)
            )
        );
        assertBusinessSuccess(ownerOfferResult);
    }

    @Test
    @DisplayName("Teacher waitlist requests stay rejected without exposing waitlist rank state")
    void shouldRejectTeacherWaitlistRequestWithoutWaitlistRankState() throws Exception {
        String studentToken = loginAndGetToken("li.hua24", "Password123!");
        String teacherToken = loginAndGetToken("prof.sun", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");

        long applicationId = submitApplicationAndGetId(
            studentToken,
            projectCode,
            resumeUrlOf("li.hua24"),
            "Waitlist retirement regression"
        );

        JsonNode waitlistResult = postJson(
            "/api/flow/teacher/offers",
            teacherToken,
            Map.of(
                "projectCode", projectCode,
                "waitlistApplicationIds", List.of(applicationId)
            )
        );
        assertBusinessFailure(waitlistResult, 400, "Waiting list is not supported in the current workflow");

        ApplicationStatus status = applicationRepository.findById(applicationId)
            .orElseThrow(() -> new IllegalStateException("Application not found: " + applicationId))
            .getStatus();
        assertThat(status).isEqualTo(ApplicationStatus.PENDING);

        JsonNode teacherDashboard = getJson("/api/flow/teacher/dashboard", teacherToken);
        JsonNode teacherApplication = findApplicationById(teacherDashboard.path("data").path("applications"), applicationId);
        assertThat(teacherApplication.has("waitingRank")).isFalse();

        JsonNode studentApplications = getJson("/api/flow/student/applications", studentToken);
        JsonNode studentApplication = findApplicationByProjectCode(studentApplications.path("data").path("applications"), projectCode);
        assertThat(studentApplication.has("waitingRank")).isFalse();
    }

    @Test
    @DisplayName("Second-round applications persist enum round and skip teacher interview scheduling")
    void shouldPersistSecondRoundRoundAndSkipTeacherInterviewScheduling() throws Exception {
        // Regression coverage for the major Application database redesign.
        String studentToken = loginAndGetToken("yuki.chen24", "Password123!");
        String teacherToken = loginAndGetToken("prof.sun", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");
        openSecondRoundForProject(projectCode);

        long applicationId = submitApplicationAndGetId(
            studentToken,
            projectCode,
            resumeUrlOf("yuki.chen24"),
            "Second-round application round enum regression"
        );

        Application savedApplication = applicationRepository.findById(applicationId)
            .orElseThrow(() -> new IllegalStateException("Application not found: " + applicationId));
        assertThat(savedApplication.getApplicationRound()).isEqualTo(ApplicationRound.SECOND_ROUND);
        assertThat(applicationInterviewRepository.findById(applicationId)).isEmpty();

        JsonNode singleInviteResult = postJson(
            "/api/flow/teacher/applications/" + applicationId + "/interview",
            teacherToken,
            Map.of("slots", List.of("2026-05-07 10:00:00", "2026-05-07 10:30:00"))
        );
        assertBusinessFailure(singleInviteResult, 400, "Second-round applications skip the interview stage");

        JsonNode batchScheduleResult = postJson(
            "/api/flow/teacher/schedule",
            teacherToken,
            Map.of(
                "applicationIds", List.of(applicationId),
                "mode", "online",
                "locationOrLink", "https://meeting.example/second-round-skip",
                "slots", List.of("2026-05-07 10:00:00", "2026-05-07 10:30:00")
            )
        );
        assertBusinessSuccess(batchScheduleResult);

        Application afterSchedule = applicationRepository.findById(applicationId)
            .orElseThrow(() -> new IllegalStateException("Application not found: " + applicationId));
        assertThat(afterSchedule.getApplicationRound()).isEqualTo(ApplicationRound.SECOND_ROUND);
        assertThat(applicationInterviewRepository.findById(applicationId)).isEmpty();

        JsonNode teacherDashboard = getJson("/api/flow/teacher/dashboard", teacherToken);
        JsonNode teacherApplication = findApplicationById(teacherDashboard.path("data").path("applications"), applicationId);
        assertThat(teacherApplication.path("secondRoundApplication").asBoolean()).isTrue();
        assertThat(teacherApplication.path("phase").asText()).isEqualTo("SUBMITTED");
    }

    @Test
    @DisplayName("Student withdrawal should persist explicit withdrawal reason row")
    void shouldPersistStudentWithdrawalReasonRow() throws Exception {
        String studentToken = loginAndGetToken("li.hua24", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");
        long applicationId = submitApplicationAndGetId(
            studentToken,
            projectCode,
            resumeUrlOf("li.hua24"),
            "Student withdrawal table regression"
        );

        JsonNode withdrawResult = postJson(
            "/api/flow/student/applications/" + applicationId + "/withdraw",
            studentToken,
            Map.of()
        );
        assertBusinessSuccess(withdrawResult);

        // Regression coverage for the major Application database redesign.
        ApplicationWithdrawal withdrawal = applicationWithdrawalRepository.findById(applicationId)
            .orElseThrow(() -> new IllegalStateException("Withdrawal row not found: " + applicationId));
        assertThat(withdrawal.getWithdrawnReason()).isEqualTo(ApplicationWithdrawalReason.STUDENT_WITHDRAWN);
        assertThat(withdrawal.getWithdrawnAt()).isNotNull();

        JsonNode studentApplications = getJson("/api/flow/student/applications", studentToken);
        JsonNode withdrawnApplication = findApplicationByProjectCode(studentApplications.path("data").path("applications"), projectCode);
        assertThat(withdrawnApplication.path("status").asText()).isEqualTo("WITHDRAWN");
        assertThat(withdrawnApplication.path("withdrawnDisplayType").asText()).isEqualTo("STUDENT_WITHDRAWN");
    }

    @Test
    @DisplayName("Admin second-round initialization should persist explicit withdrawal reason row")
    void shouldPersistSecondRoundInitializationWithdrawalReasonRow() throws Exception {
        String studentToken = loginAndGetToken("mia.wang24", "Password123!");
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");
        long applicationId = submitApplicationAndGetId(
            studentToken,
            projectCode,
            resumeUrlOf("mia.wang24"),
            "Second-round initialization withdrawal table regression"
        );

        JsonNode initializeResult = postJson("/api/admin/second-round/initialize", adminToken, Map.of());
        assertBusinessSuccess(initializeResult);

        Application closedApplication = applicationRepository.findById(applicationId)
            .orElseThrow(() -> new IllegalStateException("Application not found: " + applicationId));
        assertThat(closedApplication.getStatus()).isEqualTo(ApplicationStatus.WITHDRAWN);

        // Regression coverage for the major Application database redesign.
        ApplicationWithdrawal withdrawal = applicationWithdrawalRepository.findById(applicationId)
            .orElseThrow(() -> new IllegalStateException("Withdrawal row not found: " + applicationId));
        assertThat(withdrawal.getWithdrawnReason()).isEqualTo(ApplicationWithdrawalReason.WITHDRAWN_BY_SECOND_ROUND_OPEN);
        assertThat(withdrawal.getWithdrawnAt()).isNotNull();

        JsonNode studentApplications = getJson("/api/flow/student/applications", studentToken);
        JsonNode withdrawnApplication = findApplicationByProjectCode(studentApplications.path("data").path("applications"), projectCode);
        assertThat(withdrawnApplication.path("withdrawnDisplayType").asText()).isEqualTo("WITHDRAWN_BY_SECOND_ROUND_OPEN");
    }

    @Test
    @DisplayName("Admin dashboard no longer exposes delegated reviewer fields")
    void shouldReadAdminDashboardWithoutDelegatedReviewerFields() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        JsonNode dashboard = getJson("/api/admin/dashboard", adminToken);

        assertBusinessSuccess(dashboard);
        JsonNode vacancyProjects = dashboard.path("data").path("vacancyProjects");
        assertThat(vacancyProjects).isNotEmpty();
        for (JsonNode vacancyProject : vacancyProjects) {
            assertThat(vacancyProject.has("delegatedReviewerName")).isFalse();
        }
    }

    @Test
    @DisplayName("学生提交退出申请后教师应能在 Workspace 和通知中心收到申请")
    void shouldExposeTerminationRequestToTeacherWorkspaceAndNotifications() throws Exception {
        String studentToken = loginAndGetToken("yuki.chen24", "Password123!");
        String teacherToken = loginAndGetToken("prof.sun", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");
        String selectedSlot = "2026-05-05 10:00:00";

        long applicationId = submitApplicationAndGetId(
            studentToken,
            projectCode,
            resumeUrlOf("yuki.chen24"),
            "Workspace termination notification regression"
        );

        JsonNode scheduleResult = postJson(
            "/api/flow/teacher/schedule",
            teacherToken,
            Map.of(
                "applicationIds", List.of(applicationId),
                "mode", "online",
                "locationOrLink", "https://meeting.example/termination",
                "slots", List.of(selectedSlot, "2026-05-05 10:30:00")
            )
        );
        assertBusinessSuccess(scheduleResult);

        JsonNode interviewResponseResult = postJson(
            "/api/flow/student/applications/" + applicationId + "/interview-response",
            studentToken,
            Map.of(
                "accepted", true,
                "selectedSlot", selectedSlot
            )
        );
        assertBusinessSuccess(interviewResponseResult);

        JsonNode offerResult = postJson(
            "/api/flow/teacher/offers",
            teacherToken,
            Map.of(
                "projectCode", projectCode,
                "offerApplicationIds", List.of(applicationId)
            )
        );
        assertBusinessSuccess(offerResult);

        JsonNode acceptOfferResult = postJson(
            "/api/flow/student/applications/" + applicationId + "/offer-response",
            studentToken,
            Map.of("accepted", true)
        );
        assertBusinessSuccess(acceptOfferResult);

        JsonNode studentWorkspace = getJson("/api/flow/student/workspace", studentToken);
        JsonNode studentProject = findWorkspaceProjectByProjectCode(studentWorkspace.path("data").path("activeProjects"), projectCode);
        long memberId = studentProject.path("memberId").asLong();

        JsonNode terminationResult = postJson(
            "/api/flow/student/members/" + memberId + "/termination-request",
            studentToken,
            Map.of("reason", "Need to leave this project for workload reasons")
        );
        assertBusinessSuccess(terminationResult);

        JsonNode teacherWorkspace = getJson("/api/flow/teacher/workspace", teacherToken);
        JsonNode pendingMember = findWorkspaceMemberByMemberId(teacherWorkspace.path("data").path("activeMembers"), memberId);
        assertThat(pendingMember.path("projectCode").asText()).isEqualTo(projectCode);
        assertThat(pendingMember.path("status").asText()).isEqualTo("PENDING_TERMINATION");
        assertThat(pendingMember.path("canDecideTermination").asBoolean()).isTrue();
        assertThat(teacherWorkspace.path("data").path("summary").path("pendingTerminationCount").asInt()).isGreaterThanOrEqualTo(1);

        JsonNode notifications = getJson("/api/flow/teacher/notifications", teacherToken);
        List<JsonNode> terminationNotifications = notificationsByCategory(
            notifications.path("data").path("items"),
            "PROJECT_TERMINATION_REQUESTED"
        );
        assertThat(terminationNotifications).isNotEmpty();
        assertThat(terminationNotifications)
            .anySatisfy(notification -> {
                assertThat(notification.path("applicationId").asLong()).isEqualTo(applicationId);
                assertThat(notification.path("projectCode").asText()).isEqualTo(projectCode);
            });

        JsonNode terminationApprovalResult = postJson(
            "/api/flow/teacher/members/" + memberId + "/termination-decision",
            teacherToken,
            Map.of("approved", true)
        );
        assertBusinessSuccess(terminationApprovalResult);

        // Regression coverage for the major Application database redesign.
        ApplicationWithdrawal withdrawal = applicationWithdrawalRepository.findById(applicationId)
            .orElseThrow(() -> new IllegalStateException("Withdrawal row not found: " + applicationId));
        assertThat(withdrawal.getWithdrawnReason()).isEqualTo(ApplicationWithdrawalReason.WITHDRAWN_AFTER_APPROVED_EXIT);
        assertThat(withdrawal.getWithdrawnAt()).isNotNull();

        JsonNode studentApplications = getJson("/api/flow/student/applications", studentToken);
        JsonNode withdrawnApplication = findApplicationByProjectCode(studentApplications.path("data").path("applications"), projectCode);
        assertThat(withdrawnApplication.path("status").asText()).isEqualTo("WITHDRAWN");
        assertThat(withdrawnApplication.path("withdrawnDisplayType").asText()).isEqualTo("WITHDRAWN_AFTER_APPROVED_EXIT");
    }

    @Test
    @DisplayName("教师批量排期应拒绝重复时段、超量时段与缺失线上线下信息")
    void shouldValidateTeacherBatchScheduleConstraints() throws Exception {
        String studentToken = loginAndGetToken("yuki.chen24", "Password123!");
        String teacherToken = loginAndGetToken("prof.sun", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");
        long applicationId = submitApplicationAndGetId(
            studentToken,
            projectCode,
            resumeUrlOf("yuki.chen24"),
            "Schedule validation smoke"
        );

        JsonNode duplicateResult = postJson(
            "/api/flow/teacher/schedule",
            teacherToken,
            Map.of(
                "applicationIds", List.of(applicationId),
                "mode", "online",
                "locationOrLink", "https://meeting.example/duplicate",
                "slots", List.of("2026-05-03 10:00:00", "2026-05-03 10:00:00")
            )
        );
        assertBusinessFailure(duplicateResult, "Duplicate interview slots are not allowed");

        JsonNode tooManySlotsResult = postJson(
            "/api/flow/teacher/schedule",
            teacherToken,
            Map.of(
                "applicationIds", List.of(applicationId),
                "mode", "online",
                "locationOrLink", "https://meeting.example/too-many",
                "slots", List.of(
                    "2026-05-03 10:00:00",
                    "2026-05-03 10:30:00",
                    "2026-05-03 11:00:00",
                    "2026-05-03 11:30:00",
                    "2026-05-03 12:00:00",
                    "2026-05-03 12:30:00"
                )
            )
        );
        assertBusinessFailure(tooManySlotsResult, "No more than 5 candidate interview slots are allowed");

        JsonNode missingOnlineLinkResult = postJson(
            "/api/flow/teacher/schedule",
            teacherToken,
            Map.of(
                "applicationIds", List.of(applicationId),
                "mode", "online",
                "locationOrLink", "",
                "slots", List.of("2026-05-03 10:00:00", "2026-05-03 10:30:00")
            )
        );
        assertBusinessFailure(missingOnlineLinkResult, "Online interviews require a meeting link");

        JsonNode missingOfflineLocationResult = postJson(
            "/api/flow/teacher/schedule",
            teacherToken,
            Map.of(
                "applicationIds", List.of(applicationId),
                "mode", "offline",
                "locationOrLink", "",
                "slots", List.of("2026-05-03 10:00:00", "2026-05-03 10:30:00")
            )
        );
        assertBusinessFailure(missingOfflineLocationResult, "Offline interviews require a location");

        JsonNode validScheduleResult = postJson(
            "/api/flow/teacher/schedule",
            teacherToken,
            Map.of(
                "applicationIds", List.of(applicationId),
                "mode", "offline",
                "locationOrLink", "Room 101",
                "slots", List.of("2026-05-03 14:00:00", "2026-05-03 14:30:00")
            )
        );
        assertBusinessSuccess(validScheduleResult);

        JsonNode declineResult = postJson(
            "/api/flow/student/applications/" + applicationId + "/interview-response",
            studentToken,
            Map.of("accepted", false)
        );
        assertBusinessSuccess(declineResult);

        // Regression coverage for the major Application database redesign.
        ApplicationInterview declinedInterview = applicationInterviewRepository.findById(applicationId)
            .orElseThrow(() -> new IllegalStateException("Interview row not found: " + applicationId));
        assertThat(declinedInterview.getInterviewAccepted()).isFalse();
        assertThat(declinedInterview.getSelectedInterviewSlot()).isNull();
        assertThat(declinedInterview.getRespondedAt()).isNotNull();
    }

    @Test
    @DisplayName("学生申请接口应返回真实面试形式、链接与候选时段")
    void shouldExposeInterviewMetadataToStudentApplicationsApi() throws Exception {
        String studentToken = loginAndGetToken("yuki.chen24", "Password123!");
        String teacherToken = loginAndGetToken("prof.sun", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");
        long applicationId = submitApplicationAndGetId(
            studentToken,
            projectCode,
            resumeUrlOf("yuki.chen24"),
            "Student interview metadata coverage"
        );

        JsonNode scheduleResult = postJson(
            "/api/flow/teacher/schedule",
            teacherToken,
            Map.of(
                "applicationIds", List.of(applicationId),
                "mode", "online",
                "locationOrLink", "https://meeting.example/ui-smoke",
                "slots", List.of("2026-05-03 10:00:00", "2026-05-03 10:30:00")
            )
        );
        assertBusinessSuccess(scheduleResult);

        // Regression coverage for the major Application database redesign.
        ApplicationInterview scheduledInterview = applicationInterviewRepository.findById(applicationId)
            .orElseThrow(() -> new IllegalStateException("Interview row not found: " + applicationId));
        assertThat(scheduledInterview.getInterviewSlots())
            .containsExactly("2026-05-03 10:00:00", "2026-05-03 10:30:00");
        assertThat(scheduledInterview.getInterviewMode()).isEqualTo("online");
        assertThat(scheduledInterview.getInterviewLocationOrLink()).isEqualTo("https://meeting.example/ui-smoke");
        assertThat(scheduledInterview.getInvitedAt()).isNotNull();
        assertThat(scheduledInterview.getRespondedAt()).isNull();

        JsonNode studentApplications = getJson("/api/flow/student/applications", studentToken);
        JsonNode application = findApplicationByProjectCode(studentApplications.path("data").path("applications"), projectCode);

        assertThat(application.path("phase").asText()).isEqualTo("INTERVIEW_INVITED");
        assertThat(application.path("status").asText()).isEqualTo("PENDING");
        assertThat(application.path("interviewMode").asText()).isEqualTo("online");
        assertThat(application.path("interviewLocationOrLink").asText()).isEqualTo("https://meeting.example/ui-smoke");
        assertThat(application.path("interviewSlots"))
            .extracting(JsonNode::asText)
            .containsExactly("2026-05-03 10:00:00", "2026-05-03 10:30:00");

        JsonNode interviewResponseResult = postJson(
            "/api/flow/student/applications/" + applicationId + "/interview-response",
            studentToken,
            Map.of(
                "accepted", true,
                "selectedSlot", "2026-05-03 10:00:00"
            )
        );
        assertBusinessSuccess(interviewResponseResult);

        ApplicationInterview acceptedInterview = applicationInterviewRepository.findById(applicationId)
            .orElseThrow(() -> new IllegalStateException("Interview row not found: " + applicationId));
        assertThat(acceptedInterview.getSelectedInterviewSlot()).isEqualTo("2026-05-03 10:00:00");
        assertThat(acceptedInterview.getInterviewAccepted()).isTrue();
        assertThat(acceptedInterview.getRespondedAt()).isNotNull();
    }

    @Test
    @DisplayName("Expired offers are rejected from the application offer row")
    void shouldExpireOverdueOfferFromApplicationOfferRow() throws Exception {
        String studentToken = loginAndGetToken("yuki.chen24", "Password123!");
        String teacherToken = loginAndGetToken("prof.sun", "Password123!");
        String projectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");
        String selectedSlot = "2026-05-08 09:00:00";
        long applicationId = submitApplicationAndGetId(
            studentToken,
            projectCode,
            resumeUrlOf("yuki.chen24"),
            "Offer expiry table coverage"
        );

        assertBusinessSuccess(postJson(
            "/api/flow/teacher/schedule",
            teacherToken,
            Map.of(
                "applicationIds", List.of(applicationId),
                "mode", "online",
                "locationOrLink", "https://meeting.example/expiry",
                "slots", List.of(selectedSlot, "2026-05-08 09:30:00")
            )
        ));
        assertBusinessSuccess(postJson(
            "/api/flow/student/applications/" + applicationId + "/interview-response",
            studentToken,
            Map.of(
                "accepted", true,
                "selectedSlot", selectedSlot
            )
        ));
        assertBusinessSuccess(postJson(
            "/api/flow/teacher/offers",
            teacherToken,
            Map.of(
                "projectCode", projectCode,
                "offerApplicationIds", List.of(applicationId)
            )
        ));

        // Regression coverage for the major Application database redesign.
        ApplicationOffer offer = applicationOfferRepository.findById(applicationId)
            .orElseThrow(() -> new IllegalStateException("Offer row not found: " + applicationId));
        offer.setOfferExpireAt(LocalDateTime.now().minusMinutes(5));
        applicationOfferRepository.saveAndFlush(offer);

        JsonNode studentApplications = getJson("/api/flow/student/applications", studentToken);
        JsonNode application = findApplicationByProjectCode(studentApplications.path("data").path("applications"), projectCode);
        assertThat(application.path("status").asText()).isEqualTo("REJECTED");
        assertThat(applicationRepository.findById(applicationId).orElseThrow().getStatus())
            .isEqualTo(ApplicationStatus.REJECTED);
    }

    @Test
    @DisplayName("学生接受 Offer 后应关闭其他申请并从教师处理列表消失")
    void shouldHideAcceptedAndAutoRejectedApplicationsFromTeacherProcessingLists() throws Exception {
        String studentToken = loginAndGetToken("li.hua24", "Password123!");
        String sunTeacherToken = loginAndGetToken("prof.sun", "Password123!");
        String wangTeacherToken = loginAndGetToken("prof.wang", "Password123!");
        String sunProjectCode = findFirstAvailableProjectCodeForTeacher("prof.sun");
        String wangProjectCode = findFirstAvailableProjectCodeForTeacher("prof.wang");
        String resumeUrl = resumeUrlOf("li.hua24");

        long sunApplicationId = submitApplicationAndGetId(
            studentToken,
            sunProjectCode,
            resumeUrl,
            "Sun project application for accept-offer flow",
            true
        );
        long wangApplicationId = submitApplicationAndGetId(
            studentToken,
            wangProjectCode,
            resumeUrl,
            "Wang project application for auto-close flow"
        );

        JsonNode scheduleResult = postJson(
            "/api/flow/teacher/schedule",
            sunTeacherToken,
            Map.of(
                "applicationIds", List.of(sunApplicationId),
                "mode", "online",
                "locationOrLink", "https://meeting.example/accept-offer",
                "slots", List.of("2026-05-04 09:00:00", "2026-05-04 09:30:00")
            )
        );
        assertBusinessSuccess(scheduleResult);

        JsonNode interviewResponseResult = postJson(
            "/api/flow/student/applications/" + sunApplicationId + "/interview-response",
            studentToken,
            Map.of(
                "accepted", true,
                "selectedSlot", "2026-05-04 09:00:00"
            )
        );
        assertBusinessSuccess(interviewResponseResult);

        JsonNode offerResult = postJson(
            "/api/flow/teacher/offers",
            sunTeacherToken,
            Map.of(
                "projectCode", sunProjectCode,
                "offerApplicationIds", List.of(sunApplicationId)
            )
        );
        assertBusinessSuccess(offerResult);

        // Regression coverage for the major Application database redesign.
        ApplicationOffer issuedOffer = applicationOfferRepository.findById(sunApplicationId)
            .orElseThrow(() -> new IllegalStateException("Offer row not found: " + sunApplicationId));
        assertThat(issuedOffer.getOfferedAt()).isNotNull();
        assertThat(issuedOffer.getOfferExpireAt()).isAfter(LocalDateTime.now());
        assertThat(issuedOffer.getRespondedAt()).isNull();

        JsonNode acceptOfferResult = postJson(
            "/api/flow/student/applications/" + sunApplicationId + "/offer-response",
            studentToken,
            Map.of("accepted", true)
        );
        assertBusinessSuccess(acceptOfferResult);

        // Regression coverage for the major Application database redesign.
        ApplicationOffer acceptedOffer = applicationOfferRepository.findById(sunApplicationId)
            .orElseThrow(() -> new IllegalStateException("Offer row not found: " + sunApplicationId));
        assertThat(acceptedOffer.getRespondedAt()).isNotNull();

        // Regression coverage for the major Application database redesign.
        ApplicationSubmission submission = applicationSubmissionRepository.findById(sunApplicationId)
            .orElseThrow(() -> new IllegalStateException("Submission row not found: " + sunApplicationId));
        assertThat(submission.getGroupLeaderRequest()).isTrue();
        assertThat(submission.getRequestedRole()).isEqualTo(ProjectMemberRole.GROUP_LEADER);
        Account studentAccount = accountRepository.findByUsernameIgnoreCase("li.hua24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        ProjectMember member = projectMemberRepository.findByStudentStudentId(studentAccount.getStudent().getStudentId()).stream()
            .filter(candidate -> sunProjectCode.equals(candidate.getProject().getProjectCode()))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Project member not found for accepted application"));
        assertThat(member.getRole()).isEqualTo(ProjectMemberRole.GROUP_LEADER);

        JsonNode studentApplications = getJson("/api/flow/student/applications", studentToken);
        JsonNode sunApplication = findApplicationByProjectCode(studentApplications.path("data").path("applications"), sunProjectCode);
        JsonNode wangApplication = findApplicationByProjectCode(studentApplications.path("data").path("applications"), wangProjectCode);

        assertThat(sunApplication.path("status").asText()).isEqualTo("ACCEPTED");
        assertThat(wangApplication.path("status").asText()).isEqualTo("REJECTED");
        assertThat(studentApplications.path("data").path("summary").path("hasAcceptedOffer").asBoolean()).isTrue();
        assertThat(studentApplications.path("data").path("summary").path("activeApplicationCount").asInt()).isZero();
        assertThat(studentApplications.path("data").path("summary").path("applicationSlotLimit").asInt()).isZero();

        JsonNode sunTeacherDashboard = getJson("/api/flow/teacher/dashboard", sunTeacherToken);
        JsonNode wangTeacherDashboard = getJson("/api/flow/teacher/dashboard", wangTeacherToken);

        JsonNode acceptedTeacherApplication = findApplicationById(
            sunTeacherDashboard.path("data").path("applications"),
            sunApplicationId
        );
        assertThat(acceptedTeacherApplication.path("status").asText()).isEqualTo("ACCEPTED");
        assertThat(acceptedTeacherApplication.path("visibleInProcessingList").asBoolean()).isFalse();
        assertThat(acceptedTeacherApplication.path("selectedResumeUrl").asText()).isEqualTo(resumeUrl);

        JsonNode rejectedTeacherApplication = findApplicationById(
            wangTeacherDashboard.path("data").path("applications"),
            wangApplicationId
        );
        assertThat(rejectedTeacherApplication.path("status").asText()).isEqualTo("REJECTED");
        assertThat(rejectedTeacherApplication.path("visibleInProcessingList").asBoolean()).isFalse();

        JsonNode illegalRejectResult = postJson(
            "/api/flow/teacher/offers",
            sunTeacherToken,
            Map.of(
                "projectCode", sunProjectCode,
                "rejectApplicationIds", List.of(sunApplicationId)
            )
        );
        assertBusinessFailure(illegalRejectResult, "Accepted applications cannot be rejected now");
    }

    private long submitApplicationAndGetId(String studentToken, String projectCode, String resumeUrl, String motivation) throws Exception {
        return submitApplicationAndGetId(studentToken, projectCode, resumeUrl, motivation, false);
    }

    private long submitApplicationAndGetId(
        String studentToken,
        String projectCode,
        String resumeUrl,
        String motivation,
        boolean groupLeaderRequest
    ) throws Exception {
        JsonNode submitResult = postJson(
            "/api/flow/student/applications",
            studentToken,
            Map.of(
                "projectCode", projectCode,
                "selectedResumeUrl", resumeUrl,
                "motivation", motivation,
                "groupLeaderRequest", groupLeaderRequest
            )
        );
        assertBusinessSuccess(submitResult);

        JsonNode applications = getJson("/api/flow/student/applications", studentToken);
        return findApplicationByProjectCode(applications.path("data").path("applications"), projectCode)
            .path("applicationId")
            .asLong();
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

    private void assertBusinessSuccess(JsonNode response) {
        assertThat(response.path("code").asInt()).isEqualTo(200);
    }

    private void assertBusinessFailure(JsonNode response, String message) {
        assertThat(response.path("code").asInt()).isEqualTo(400);
        assertThat(response.path("message").asText()).isEqualTo(message);
    }

    private void assertBusinessFailure(JsonNode response, int code, String message) {
        assertThat(response.path("code").asInt()).isEqualTo(code);
        assertThat(response.path("message").asText()).isEqualTo(message);
    }

    private JsonNode findApplicationByProjectCode(JsonNode applications, String projectCode) {
        for (JsonNode application : applications) {
            if (projectCode.equals(application.path("projectCode").asText())) {
                return application;
            }
        }
        throw new IllegalStateException("Application not found for project: " + projectCode);
    }

    private JsonNode findApplicationById(JsonNode applications, long applicationId) {
        for (JsonNode application : applications) {
            if (application.path("applicationId").asLong() == applicationId) {
                return application;
            }
        }
        throw new IllegalStateException("Application not found: " + applicationId);
    }

    private JsonNode findWorkspaceProjectByProjectCode(JsonNode projects, String projectCode) {
        for (JsonNode project : projects) {
            if (projectCode.equals(project.path("projectCode").asText())) {
                return project;
            }
        }
        throw new IllegalStateException("Workspace project not found: " + projectCode);
    }

    private JsonNode findWorkspaceMemberByMemberId(JsonNode members, long memberId) {
        for (JsonNode member : members) {
            if (member.path("memberId").asLong() == memberId) {
                return member;
            }
        }
        throw new IllegalStateException("Workspace member not found: " + memberId);
    }

    private List<Long> extractApplicationIds(JsonNode applications) {
        return applications.findValues("applicationId").stream()
            .map(JsonNode::asLong)
            .toList();
    }

    private List<String> notificationCategories(JsonNode notifications) {
        return notifications.findValues("category").stream()
            .map(JsonNode::asText)
            .toList();
    }

    private List<JsonNode> notificationsByCategory(JsonNode notifications, String category) {
        List<JsonNode> matches = new ArrayList<>();
        for (JsonNode notification : notifications) {
            if (category.equals(notification.path("category").asText())) {
                matches.add(notification);
            }
        }
        return matches;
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

    private void openSecondRoundForProject(String projectCode) {
        SystemPolicySettings settings = settingsRepository.findAll().stream()
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("System policy settings not found"));
        settings.setSecondRoundEnabled(true);
        settings.setSecondRoundInitializedAt(LocalDateTime.now().minusMinutes(5));
        settingsRepository.saveAndFlush(settings);

        Project project = projectRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalStateException("Project not found: " + projectCode));
        int currentMembers = project.getCurrentMembers() == null ? 0 : project.getCurrentMembers();
        if (project.getCapacity() == null || project.getCapacity() <= currentMembers) {
            project.setCapacity(currentMembers + 1);
        }
        project.setSecondRoundRequested(true);
        project.setSecondRoundRequestedAt(LocalDateTime.now().minusMinutes(1));
        projectRepository.saveAndFlush(project);
    }

    private String resumeUrlOf(String studentUsername) {
        Account studentAccount = accountRepository.findByUsernameIgnoreCase(studentUsername)
            .orElseThrow(() -> new IllegalStateException("Student account not found: " + studentUsername));
        List<Map<String, Object>> metadata = studentAccount.getStudent().getResumeMetadata();
        assertThat(metadata).as("seeded student resume metadata").isNotEmpty();
        Object url = metadata.getFirst().get("url");
        assertThat(url).isInstanceOf(String.class);
        return (String) url;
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
