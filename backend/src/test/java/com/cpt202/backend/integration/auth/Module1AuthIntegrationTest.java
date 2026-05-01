package com.cpt202.backend.integration.auth;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.repository.AccountRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:module1-auth-smoke;MODE=MYSQL;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never",
    "app.seed.reset-on-startup=false"
})
@AutoConfigureMockMvc
@Transactional
class Module1AuthIntegrationTest {

    private static final String ORIGINAL_PASSWORD = "Password123!";
    private static final String NEW_PASSWORD = "NewPassword123!";
    private static final String QUESTION_ONE = "What was your first programming language?";
    private static final String QUESTION_TWO = "What city did you first study in?";
    private static final String ANSWER_ONE = "Java";
    private static final String ANSWER_TWO = "Suzhou";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Test
    @DisplayName("Module 1 registration stores security answers and supports password reset")
    void shouldRegisterWithSecurityQuestionsAndResetPassword() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toLowerCase();
        String username = "module1.student." + suffix;
        String phoneTail = String.format("%08d", Math.abs(suffix.hashCode()) % 100_000_000);
        String phone = "+86138" + phoneTail;

        JsonNode registerResponse = postJson("/api/auth/register", """
            {
              "username": "%s",
              "password": "%s",
              "confirmPassword": "%s",
              "identity": "STUDENT",
              "passwordHintKeyword": "compiler",
              "email": "%s@example.test",
              "phone": "%s",
              "securityQuestions": {
                "%s": "%s",
                "%s": "%s"
              }
            }
            """.formatted(
                username,
                ORIGINAL_PASSWORD,
                ORIGINAL_PASSWORD,
                username,
                phone,
                QUESTION_ONE,
                ANSWER_ONE,
                QUESTION_TWO,
                ANSWER_TWO
            ));
        assertOk(registerResponse);

        Account savedAccount = accountRepository.findByUsernameIgnoreCase(username)
            .orElseThrow(() -> new IllegalStateException("Registered account not found"));
        assertThat(savedAccount.getStudent()).isNotNull();
        assertThat(savedAccount.getStudent().getName()).isEqualTo(username);
        assertThat(savedAccount.getStudent().getDepartment()).isEqualTo("UNASSIGNED");
        assertThat(savedAccount.getSecurityQuestions()).containsOnlyKeys(QUESTION_ONE, QUESTION_TWO);
        assertThat(passwordEncoder.matches(ANSWER_ONE, savedAccount.getSecurityQuestions().get(QUESTION_ONE))).isTrue();
        assertThat(passwordEncoder.matches(ANSWER_TWO, savedAccount.getSecurityQuestions().get(QUESTION_TWO))).isTrue();

        JsonNode questionsResponse = getJson("/api/auth/security-questions/" + username);
        assertOk(questionsResponse);
        Set<String> returnedQuestions = new HashSet<>();
        questionsResponse.path("data").forEach(node -> returnedQuestions.add(node.asText()));
        assertThat(returnedQuestions).containsExactlyInAnyOrder(QUESTION_ONE, QUESTION_TWO);

        JsonNode resetResponse = postJson("/api/auth/reset-password", """
            {
              "loginId": "%s",
              "securityQuestions": {
                "%s": "%s",
                "%s": "%s"
              },
              "newPassword": "%s"
            }
            """.formatted(username, QUESTION_ONE, ANSWER_ONE, QUESTION_TWO, ANSWER_TWO, NEW_PASSWORD));
        assertOk(resetResponse);

        JsonNode oldPasswordResponse = postJson("/api/auth/login", """
            {"loginId":"%s","password":"%s"}
            """.formatted(username, ORIGINAL_PASSWORD));
        assertThat(oldPasswordResponse.path("code").asInt()).isEqualTo(401);

        JsonNode newPasswordLogin = postJson("/api/auth/login", """
            {"loginId":"%s","password":"%s"}
            """.formatted(username, NEW_PASSWORD));
        assertOk(newPasswordLogin);
        assertThat(newPasswordLogin.path("data").path("token").asText()).isNotBlank();
        assertThat(newPasswordLogin.path("data").path("identity").asText()).isEqualTo("STUDENT");
    }

    @Test
    @DisplayName("Module 1 registration rejects missing security questions")
    void shouldRejectRegistrationWithoutSecurityQuestions() throws Exception {
        String username = "module1.missing.security." + UUID.randomUUID().toString().substring(0, 8);

        JsonNode response = postJson("/api/auth/register", """
            {
              "username": "%s",
              "password": "%s",
              "confirmPassword": "%s",
              "identity": "STUDENT",
              "passwordHintKeyword": "compiler"
            }
            """.formatted(username, ORIGINAL_PASSWORD, ORIGINAL_PASSWORD));

        assertThat(response.path("code").asInt()).isEqualTo(400);
        assertThat(response.path("message").asText().toLowerCase()).contains("security question");
        assertThat(accountRepository.findByUsernameIgnoreCase(username)).isEmpty();
    }

    private JsonNode postJson(String url, String body) throws Exception {
        MvcResult result = mockMvc.perform(post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode getJson(String url) throws Exception {
        MvcResult result = mockMvc.perform(get(url))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private void assertOk(JsonNode response) {
        assertThat(response.path("code").asInt()).isEqualTo(200);
    }
}
