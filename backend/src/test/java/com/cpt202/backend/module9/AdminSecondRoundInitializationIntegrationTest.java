package com.cpt202.backend.module9;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationWithdrawal;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ApplicationWithdrawalReason;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ApplicationWithdrawalRepository;
import com.cpt202.backend.repository.OperationLogRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminSecondRoundInitializationIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AccountRepository accountRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ApplicationRepository applicationRepository;
    @Autowired private ApplicationWithdrawalRepository applicationWithdrawalRepository;
    @Autowired private SystemPolicySettingsRepository systemPolicySettingsRepository;
    @Autowired private OperationLogRepository operationLogRepository;
    @Autowired private EntityManager entityManager;

    @Test
    @DisplayName("第二轮初始化应更新系统策略中的 secondRoundEnabled 和时间戳")
    void shouldUpdateSystemPolicyWhenSecondRoundInitialized() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        mockMvc.perform(post("/api/admin/second-round/initialize")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        entityManager.flush();
        entityManager.clear();

        var settings = systemPolicySettingsRepository.findAll();
        assertThat(settings).isNotEmpty();
        assertThat(settings.getFirst().getSecondRoundEnabled()).isTrue();
        assertThat(settings.getFirst().getSecondRoundInitializedAt()).isNotNull();
    }

    @Test
    @DisplayName("第二轮初始化应将普通轮次的 PENDING 申请关闭并记录撤回原因")
    void shouldClosePendingOrdinaryApplicationsOnSecondRoundInit() throws Exception {
        Account studentAccount = accountRepository.findByUsernameIgnoreCase("mia.wang24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        Project project = projectRepository.findByStatus(ProjectStatus.AVAILABLE).stream()
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No available project found"));

        Application application = applicationRepository.save(Application.builder()
            .student(studentAccount.getStudent())
            .teacher(project.getTeacher())
            .project(project)
            .status(ApplicationStatus.PENDING)
            .applicationRound(ApplicationRound.NORMAL)
            .applyTime(LocalDateTime.now())
            .build());
        entityManager.flush();

        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");
        mockMvc.perform(post("/api/admin/second-round/initialize")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        entityManager.flush();
        entityManager.clear();

        Application updated = applicationRepository.findById(application.getApplicationId())
            .orElseThrow(() -> new IllegalStateException("Application missing after init"));
        assertThat(updated.getStatus()).isEqualTo(ApplicationStatus.WITHDRAWN);

        ApplicationWithdrawal withdrawal = applicationWithdrawalRepository.findById(application.getApplicationId())
            .orElseThrow(() -> new IllegalStateException("Withdrawal record missing"));
        assertThat(withdrawal.getWithdrawnReason()).isEqualTo(ApplicationWithdrawalReason.WITHDRAWN_BY_SECOND_ROUND_OPEN);
    }

    @Test
    @DisplayName("第二轮初始化应写入 SECOND_ROUND_INITIALIZED 操作日志")
    void shouldCreateOperationLogForSecondRoundInitialization() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        mockMvc.perform(post("/api/admin/second-round/initialize")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        entityManager.flush();
        entityManager.clear();

        boolean found = operationLogRepository.findTop100ByOrderByCreatedAtDesc().stream()
            .anyMatch(log -> "SECOND_ROUND_INITIALIZED".equals(log.getActionType()));
        assertThat(found).as("Operation log for SECOND_ROUND_INITIALIZED should exist").isTrue();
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
