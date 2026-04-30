package com.cpt202.backend.integration.flow;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

        JsonNode projectDetail = getJson("/api/flow/student/projects/" + projectCode, studentToken);
        assertThat(projectDetail.path("data").path("outcomePublished").asBoolean()).isTrue();
        assertThat(projectDetail.path("data").path("outcomePosterUrl").asText()).isEqualTo(studentClosure.path("posterUrl").asText());
        assertThat(projectDetail.path("data").path("outcomeSummary").asText()).isEqualTo("A concise outcome summary written once and shared by the whole project team.");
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

    private long submitApplicationAndGetId(String studentToken, String projectCode) throws Exception {
        Account studentAccount = accountRepository.findByUsernameIgnoreCase("yuki.chen24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        JsonNode submitResult = postJson(
            "/api/flow/student/applications",
            studentToken,
            Map.of(
                "projectCode", projectCode,
                "selectedResumeUrl", studentAccount.getStudent().getResumeLinks().getFirst(),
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
