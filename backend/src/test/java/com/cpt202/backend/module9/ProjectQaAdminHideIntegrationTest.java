package com.cpt202.backend.module9;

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
import java.util.ArrayList;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProjectQaAdminHideIntegrationTest {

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
    @DisplayName("Admin can hide project-detail Q&A while preserving the stored question")
    void shouldHideProjectQuestionFromNormalProjectDetailList() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");
        String studentToken = loginAndGetToken("mia.wang24", "Password123!");
        Account studentAccount = accountRepository.findByUsernameIgnoreCase("mia.wang24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        Project project = projectRepository.findByStatus(ProjectStatus.AVAILABLE).stream()
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Available project not found"));

        ProjectQuestion visibleQuestion = projectQuestionRepository.save(ProjectQuestion.builder()
            .projectCode(project.getProjectCode())
            .studentAccountId(studentAccount.getAccountId())
            .studentName(studentAccount.getStudent().getName())
            .question("Visible project-detail question")
            .build());
        ProjectQuestion questionToHide = projectQuestionRepository.save(ProjectQuestion.builder()
            .projectCode(project.getProjectCode())
            .studentAccountId(studentAccount.getAccountId())
            .studentName(studentAccount.getStudent().getName())
            .question("Question hidden by admin")
            .build());
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(patch("/api/admin/projects/{projectCode}/questions/{questionId}/hide",
                    project.getProjectCode(),
                    questionToHide.getQuestionId())
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        entityManager.flush();
        entityManager.clear();

        ProjectQuestion hiddenQuestion = projectQuestionRepository.findById(questionToHide.getQuestionId())
            .orElseThrow(() -> new IllegalStateException("Hidden question should remain stored"));
        assertThat(hiddenQuestion.getHidden()).isTrue();

        MvcResult publicResult = mockMvc.perform(get("/api/flow/student/projects/{projectCode}/questions", project.getProjectCode())
                .header(HttpHeaders.AUTHORIZATION, bearer(studentToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();
        JsonNode publicQuestions = objectMapper.readTree(publicResult.getResponse().getContentAsString()).path("data");
        assertThat(questionTexts(publicQuestions))
            .contains(visibleQuestion.getQuestion())
            .doesNotContain(questionToHide.getQuestion());

        MvcResult adminResult = mockMvc.perform(get("/api/admin/projects/{projectCode}/questions", project.getProjectCode())
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();
        JsonNode adminQuestions = objectMapper.readTree(adminResult.getResponse().getContentAsString()).path("data");
        assertThat(questionTexts(adminQuestions)).contains(questionToHide.getQuestion());
        assertThat(hiddenFlagsFor(adminQuestions, questionToHide.getQuestion())).containsExactly(true);
    }

    @Test
    @DisplayName("Admin can unhide a hidden project-detail question")
    void shouldUnhideProjectQuestion() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");
        String studentToken = loginAndGetToken("mia.wang24", "Password123!");
        Account studentAccount = accountRepository.findByUsernameIgnoreCase("mia.wang24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        Project project = projectRepository.findByStatus(ProjectStatus.AVAILABLE).stream()
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Available project not found"));

        ProjectQuestion questionToHide = projectQuestionRepository.save(ProjectQuestion.builder()
            .projectCode(project.getProjectCode())
            .studentAccountId(studentAccount.getAccountId())
            .studentName(studentAccount.getStudent().getName())
            .question("Question to unhide")
            .build());
        entityManager.flush();
        entityManager.clear();

        // 先隐藏问题
        mockMvc.perform(patch("/api/admin/projects/{projectCode}/questions/{questionId}/hide",
                    project.getProjectCode(),
                    questionToHide.getQuestionId())
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        entityManager.flush();
        entityManager.clear();

        // 验证问题已隐藏
        ProjectQuestion hiddenQuestion = projectQuestionRepository.findById(questionToHide.getQuestionId())
            .orElseThrow();
        assertThat(hiddenQuestion.getHidden()).isTrue();

        // 现在取消隐藏
        mockMvc.perform(patch("/api/admin/projects/{projectCode}/questions/{questionId}/unhide",
                    project.getProjectCode(),
                    questionToHide.getQuestionId())
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        entityManager.flush();
        entityManager.clear();

        // 验证问题不再隐藏
        ProjectQuestion unHiddenQuestion = projectQuestionRepository.findById(questionToHide.getQuestionId())
            .orElseThrow();
        assertThat(unHiddenQuestion.getHidden()).isFalse();

        // 验证问题重新出现在公开列表中
        MvcResult publicResult = mockMvc.perform(get("/api/flow/student/projects/{projectCode}/questions", project.getProjectCode())
                .header(HttpHeaders.AUTHORIZATION, bearer(studentToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();
        JsonNode publicQuestions = objectMapper.readTree(publicResult.getResponse().getContentAsString()).path("data");
        assertThat(questionTexts(publicQuestions))
            .contains(questionToHide.getQuestion());
    }

    private List<String> questionTexts(JsonNode questions) {
        List<String> texts = new ArrayList<>();
        questions.forEach(question -> texts.add(question.path("question").asText()));
        return texts;
    }

    private List<Boolean> hiddenFlagsFor(JsonNode questions, String text) {
        List<Boolean> flags = new ArrayList<>();
        questions.forEach(question -> {
            if (text.equals(question.path("question").asText())) {
                flags.add(question.path("hidden").asBoolean());
            }
        });
        return flags;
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
