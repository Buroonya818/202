package com.cpt202.backend.module9;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminDashboardIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    @DisplayName("Dashboard 的 summary 中 matchedStudents + unmatchedStudents 应等于 studentAccounts")
    void shouldReturnDashboardWithLogicallyConsistentSummaryCounts() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        MvcResult result = mockMvc.perform(get("/api/admin/dashboard")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        JsonNode summary = data.path("summary");

        int matchedStudents = summary.path("matchedStudents").asInt();
        int unmatchedStudents = summary.path("unmatchedStudents").asInt();
        int studentAccounts = summary.path("studentAccounts").asInt();
        int completedTeachers = summary.path("completedTeachers").asInt();
        int incompleteTeachers = summary.path("incompleteTeachers").asInt();
        int teacherAccounts = summary.path("teacherAccounts").asInt();

        assertThat(matchedStudents + unmatchedStudents)
            .as("matchedStudents(%d) + unmatchedStudents(%d) should equal studentAccounts(%d)",
                matchedStudents, unmatchedStudents, studentAccounts)
            .isEqualTo(studentAccounts);

        assertThat(completedTeachers + incompleteTeachers)
            .as("completedTeachers(%d) + incompleteTeachers(%d) should equal teacherAccounts(%d)",
                completedTeachers, incompleteTeachers, teacherAccounts)
            .isEqualTo(teacherAccounts);
    }

    @Test
    @DisplayName("Dashboard 的策略快照（policy）字段应完整且非空")
    void shouldReturnNonNullPolicySnapshotInDashboard() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        MvcResult result = mockMvc.perform(get("/api/admin/dashboard")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode policy = objectMapper.readTree(result.getResponse().getContentAsString())
            .path("data").path("policy");

        assertThat(policy.path("recommendationPolicy").asText()).isNotBlank();
        assertThat(policy.path("studentPopulationTarget").asInt()).isGreaterThanOrEqualTo(0);
        assertThat(policy.isMissingNode()).isFalse();
    }

    @Test
    @DisplayName("发布紧急公告后 Dashboard 应展示 activeNotice 且 activeEmergencyNotices == 1")
    void shouldReflectPublishedEmergencyNoticeInDashboard() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");
        String noticeTitle = "Dashboard Test Emergency";

        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"%s","content":"Dashboard notice content","severity":"CRITICAL"}
                    """.formatted(noticeTitle)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        MvcResult result = mockMvc.perform(get("/api/admin/dashboard")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");

        assertThat(data.path("activeNotice").isNull()).isFalse();
        assertThat(data.path("activeNotice").isMissingNode()).isFalse();
        assertThat(data.path("activeNotice").path("title").asText()).isEqualTo(noticeTitle);
        assertThat(data.path("summary").path("activeEmergencyNotices").asInt()).isEqualTo(1);
    }

    private String loginAndGetToken(String loginId, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"loginId":"%s","password":"%s"}
                    """.formatted(loginId, password)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = root.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
