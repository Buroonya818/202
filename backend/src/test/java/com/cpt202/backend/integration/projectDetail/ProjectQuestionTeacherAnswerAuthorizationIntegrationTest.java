package com.cpt202.backend.integration.projectDetail;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectQuestion;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectQuestionRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.List;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProjectQuestionTeacherAnswerAuthorizationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectQuestionRepository projectQuestionRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("Only the project supervisor can answer project-detail Q&A")
    void shouldRejectNonSupervisorAnswerAndAllowSupervisorAnswer() throws Exception {
        Project project = projectRepository.findByStatus(ProjectStatus.AVAILABLE).stream()
            .filter(item -> item.getTeacher() != null)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Available project with teacher not found"));
        Account studentAccount = accountRepository.findByUsernameIgnoreCase("mia.wang24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        Account supervisorAccount = findTeacherAccount(project.getTeacher().getTeacherId());
        String supervisorName = supervisorAccount.getTeacher().getName();
        Account otherTeacherAccount = accountRepository.findAll().stream()
            .filter(account -> account.getTeacher() != null)
            .filter(account -> !account.getTeacher().getTeacherId().equals(project.getTeacher().getTeacherId()))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Second teacher account not found"));

        ProjectQuestion question = projectQuestionRepository.save(ProjectQuestion.builder()
            .projectCode(project.getProjectCode())
            .studentAccountId(studentAccount.getAccountId())
            .studentName(studentAccount.getStudent().getName())
            .question("Can a non-supervisor answer this?")
            .build());
        entityManager.flush();
        entityManager.clear();

        String otherTeacherToken = loginAndGetToken(otherTeacherAccount.getUsername(), "Password123!");
        mockMvc.perform(post("/api/flow/teacher/projects/{projectCode}/questions/{questionId}/answer",
                    project.getProjectCode(),
                    question.getQuestionId())
                .header(HttpHeaders.AUTHORIZATION, bearer(otherTeacherToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"answer":"Non-supervisor answer"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(403))
            .andExpect(jsonPath("$.message").value("You can only answer questions for your own projects"));

        entityManager.flush();
        entityManager.clear();
        ProjectQuestion unchangedQuestion = projectQuestionRepository.findById(question.getQuestionId())
            .orElseThrow(() -> new IllegalStateException("Question should remain stored"));
        assertThat(unchangedQuestion.getAnswer()).isNull();
        assertThat(unchangedQuestion.getTeacherName()).isNull();

        String supervisorToken = loginAndGetToken(supervisorAccount.getUsername(), "Password123!");
        mockMvc.perform(post("/api/flow/teacher/projects/{projectCode}/questions/{questionId}/answer",
                    project.getProjectCode(),
                    question.getQuestionId())
                .header(HttpHeaders.AUTHORIZATION, bearer(supervisorToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"answer":"Supervisor answer"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        entityManager.flush();
        entityManager.clear();
        ProjectQuestion answeredQuestion = projectQuestionRepository.findById(question.getQuestionId())
            .orElseThrow(() -> new IllegalStateException("Question should remain stored"));
        assertThat(answeredQuestion.getAnswer()).isEqualTo("Supervisor answer");
        assertThat(answeredQuestion.getTeacherName()).isEqualTo(supervisorName);
    }

    private Account findTeacherAccount(Long teacherId) {
        return accountRepository.findAll().stream()
            .filter(account -> account.getTeacher() != null)
            .filter(account -> teacherId.equals(account.getTeacher().getTeacherId()))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Project supervisor account not found"));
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
