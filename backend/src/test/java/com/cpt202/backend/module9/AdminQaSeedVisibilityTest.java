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
class AdminQaSeedVisibilityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("GET /admin/projects/qa returns at least one project with questionCount > 0 (seed question present)")
    void shouldShowSeedQuestionInQaProjectList() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        MvcResult result = mockMvc.perform(get("/api/admin/projects/qa")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode projects = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(projects.isArray()).isTrue();

        boolean anyWithQuestion = false;
        for (JsonNode project : projects) {
            if (project.path("questionCount").asLong() > 0) {
                anyWithQuestion = true;
                break;
            }
        }
        assertThat(anyWithQuestion)
            .as("At least one project should have questionCount > 0 from the seed question")
            .isTrue();
    }

    @Test
    @DisplayName("GET /admin/projects/{code}/questions returns seed question with hidden=false")
    void shouldReturnSeedQuestionAsVisibleForAdmin() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        MvcResult listResult = mockMvc.perform(get("/api/admin/projects/qa")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode projects = objectMapper.readTree(listResult.getResponse().getContentAsString()).path("data");
        String firstProjectCodeWithQuestion = null;
        for (JsonNode project : projects) {
            if (project.path("questionCount").asLong() > 0) {
                firstProjectCodeWithQuestion = project.path("projectCode").asText();
                break;
            }
        }
        assertThat(firstProjectCodeWithQuestion)
            .as("A project with questions must exist to run this test")
            .isNotBlank();

        MvcResult questionsResult = mockMvc.perform(get("/api/admin/projects/{projectCode}/questions",
                    firstProjectCodeWithQuestion)
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode questions = objectMapper.readTree(questionsResult.getResponse().getContentAsString()).path("data");
        assertThat(questions.isArray()).isTrue();
        assertThat(questions.size()).isGreaterThan(0);

        boolean anyVisible = false;
        for (JsonNode question : questions) {
            if (!question.path("hidden").asBoolean(true)) {
                anyVisible = true;
                break;
            }
        }
        assertThat(anyVisible)
            .as("At least one question should have hidden=false (the seed question)")
            .isTrue();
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
