package com.cpt202.backend.module9;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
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
class AdminOperationLogsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    @DisplayName("管理员发布公告后，操作日志中应存在 EMERGENCY_NOTICE_PUBLISHED 条目")
    void shouldReturnOperationLogAfterAdminPublishesNotice() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Log Test Notice","content":"Testing operation log recording","severity":"INFO"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        MvcResult logsResult = mockMvc.perform(get("/api/admin/operation-logs")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode logs = objectMapper.readTree(logsResult.getResponse().getContentAsString()).path("data");
        boolean found = false;
        for (JsonNode log : logs) {
            if ("EMERGENCY_NOTICE_PUBLISHED".equals(log.path("actionType").asText())) {
                found = true;
                break;
            }
        }
        assertThat(found).as("EMERGENCY_NOTICE_PUBLISHED log entry should exist").isTrue();
    }

    @Test
    @DisplayName("操作日志应按 createdAt 降序排列，最新条目在最前")
    void shouldReturnLogsOrderedByCreatedAtDescending() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"First Notice","content":"First","severity":"INFO"}
                    """))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Second Notice","content":"Second","severity":"WARNING"}
                    """))
            .andExpect(status().isOk());

        MvcResult result = mockMvc.perform(get("/api/admin/operation-logs")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode logs = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(logs.size()).isGreaterThanOrEqualTo(2);

        LocalDateTime firstCreatedAt = LocalDateTime.parse(logs.get(0).path("createdAt").asText());
        LocalDateTime secondCreatedAt = LocalDateTime.parse(logs.get(1).path("createdAt").asText());
        assertThat(firstCreatedAt).isAfterOrEqualTo(secondCreatedAt);
    }

    @Test
    @DisplayName("操作日志条目应包含非空的 username、displayName、actionType 字段，且 success 为 true")
    void shouldPopulateLogFieldsCorrectly() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Field Check Notice","content":"Checking fields","severity":"CRITICAL"}
                    """))
            .andExpect(status().isOk());

        MvcResult result = mockMvc.perform(get("/api/admin/operation-logs")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode logs = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(logs.size()).isGreaterThan(0);

        JsonNode first = logs.get(0);
        assertThat(first.path("username").asText()).isNotBlank();
        assertThat(first.path("displayName").asText()).isNotBlank();
        assertThat(first.path("actionType").asText()).isNotBlank();
        assertThat(first.path("success").asBoolean()).isTrue();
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
