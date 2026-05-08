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
class RecommendationPolicyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("POST INTERDISCIPLINARY_HORIZON_BROADENING → 200; dashboard policy reflects change")
    void shouldPersistInterdisciplinaryPolicy() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        mockMvc.perform(post("/api/admin/recommendation-policy")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"policy":"INTERDISCIPLINARY_HORIZON_BROADENING"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        MvcResult dashResult = mockMvc.perform(get("/api/admin/dashboard")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode policy = objectMapper.readTree(dashResult.getResponse().getContentAsString())
            .path("data").path("policy");
        assertThat(policy.path("recommendationPolicy").asText())
            .isEqualTo("INTERDISCIPLINARY_HORIZON_BROADENING");
    }

    @Test
    @DisplayName("POST DEFAULT → 200; dashboard policy reflects DEFAULT")
    void shouldPersistDefaultPolicy() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        mockMvc.perform(post("/api/admin/recommendation-policy")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"policy":"DEFAULT"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        MvcResult dashResult = mockMvc.perform(get("/api/admin/dashboard")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode policy = objectMapper.readTree(dashResult.getResponse().getContentAsString())
            .path("data").path("policy");
        assertThat(policy.path("recommendationPolicy").asText()).isEqualTo("DEFAULT");
    }

    @Test
    @DisplayName("POST with invalid policy value → code 400 in response body")
    void shouldRejectInvalidPolicyValue() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        mockMvc.perform(post("/api/admin/recommendation-policy")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"policy":"DEFINITELY_NOT_A_VALID_POLICY"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(400));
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
