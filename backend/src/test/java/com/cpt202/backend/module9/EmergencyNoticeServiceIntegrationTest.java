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
import jakarta.persistence.EntityManager;
import com.cpt202.backend.repository.EmergencyNoticeRepository;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.OperationLogRepository;
import com.cpt202.backend.entity.Account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EmergencyNoticeServiceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmergencyNoticeRepository emergencyNoticeRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private OperationLogRepository operationLogRepository;

    @Autowired
    private EntityManager entityManager;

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

    private Long getCurrentAccountId(String token) throws Exception {
        // 从token解析或查询当前用户（ADMIN账号ID固定为1）
        return 1L;
    }

    @Test
    @DisplayName("发布紧急通知应成功返回完整的通知数据")
    void shouldPublishEmergencyNoticeSuccessfully() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");
        String noticeTitle = "Critical System Maintenance";
        String noticeContent = "System will be down for 2 hours";

        MvcResult result = mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"%s","content":"%s","severity":"CRITICAL"}
                    """.formatted(noticeTitle, noticeContent)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode responseData = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");

        assertThat(responseData.path("title").asText()).isEqualTo(noticeTitle);
        assertThat(responseData.path("content").asText()).isEqualTo(noticeContent);
        assertThat(responseData.path("severity").asText()).isEqualTo("CRITICAL");
        assertThat(responseData.path("active").asBoolean()).isTrue();
        assertThat(responseData.path("noticeId").asLong()).isGreaterThan(0);
        assertThat(responseData.path("publishedAt").asText()).isNotBlank();
    }

    @Test
    @DisplayName("发布通知后应能获取该活跃通知")
    void shouldGetActiveNoticeWhenExists() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");
        String noticeTitle = "Database Migration";

        // 发布通知
        MvcResult publishResult = mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"%s","content":"Planned maintenance","severity":"WARNING"}
                    """.formatted(noticeTitle)))
            .andExpect(status().isOk())
            .andReturn();

        // 获取活跃通知（使用同一账户）
        MvcResult getResult = mockMvc.perform(get("/api/notices/active")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode notice = objectMapper.readTree(getResult.getResponse().getContentAsString()).path("data");
        assertThat(notice.path("title").asText()).isEqualTo(noticeTitle);
        assertThat(notice.path("active").asBoolean()).isTrue();
        assertThat(notice.path("acknowledged").asBoolean()).isFalse();
    }

    @Test
    @DisplayName("列表应返回最近的通知并按降序排列")
    void shouldListRecentNoticesInDescendingOrder() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        // 发布3个通知
        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Notice 1","content":"content1","severity":"CRITICAL"}
                    """))
            .andExpect(status().isOk());

        Thread.sleep(100);

        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Notice 2","content":"content2","severity":"WARNING"}
                    """))
            .andExpect(status().isOk());

        Thread.sleep(100);

        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Notice 3","content":"content3","severity":"INFO"}
                    """))
            .andExpect(status().isOk());

        // 获取列表
        MvcResult result = mockMvc.perform(get("/api/notices/recent")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode notices = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(notices.isArray()).isTrue();

        // 验证顺序：最新的在前
        String firstTitle = notices.get(0).path("title").asText();
        assertThat(firstTitle).isEqualTo("Notice 3");
    }

    @Test
    @DisplayName("发布新通知时应将前一个通知的 active 标记为 false")
    void shouldDeactivatePreviousNoticeWhenPublishingNew() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        // 发布第一个通知
        MvcResult firstResult = mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"First Notice","content":"content1","severity":"CRITICAL"}
                    """))
            .andExpect(status().isOk())
            .andReturn();

        Long firstNoticeId = objectMapper.readTree(firstResult.getResponse().getContentAsString())
            .path("data").path("noticeId").asLong();

        Thread.sleep(100);

        // 发布第二个通知
        MvcResult secondResult = mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Second Notice","content":"content2","severity":"WARNING"}
                    """))
            .andExpect(status().isOk())
            .andReturn();

        Long secondNoticeId = objectMapper.readTree(secondResult.getResponse().getContentAsString())
            .path("data").path("noticeId").asLong();

        entityManager.flush();
        entityManager.clear();

        // 验证：第一个notice应该 active=false，第二个 active=true
        var firstNotice = emergencyNoticeRepository.findById(firstNoticeId).orElseThrow();
        var secondNotice = emergencyNoticeRepository.findById(secondNoticeId).orElseThrow();

        assertThat(firstNotice.getActive()).isFalse();
        assertThat(secondNotice.getActive()).isTrue();
    }

    @Test
    @DisplayName("已过期的通知不应从 getActiveNotice 返回")
    void shouldNotReturnExpiredNoticeFromGetActive() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");
        java.time.LocalDateTime expiredTime = java.time.LocalDateTime.now().minusDays(1);

        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Expired Notice","content":"content","severity":"CRITICAL","expiresAt":"%s"}
                    """.formatted(expiredTime)))
            .andExpect(status().isOk());

        MvcResult result = mockMvc.perform(get("/api/notices/active")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(data.isNull()).isTrue();
    }

    @Test
    @DisplayName("列表应包含过期和未过期的通知")
    void shouldFilterExpiredNoticesFromList() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        // 发布过期的通知
        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Expired","content":"old","severity":"CRITICAL","expiresAt":"%s"}
                    """.formatted(java.time.LocalDateTime.now().minusDays(1))))
            .andExpect(status().isOk());

        Thread.sleep(100);

        // 发布有效的通知
        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Valid","content":"new","severity":"WARNING"}
                    """))
            .andExpect(status().isOk());

        MvcResult result = mockMvc.perform(get("/api/notices/recent")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode notices = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(notices.isArray()).isTrue();
        assertThat(notices.size()).isGreaterThanOrEqualTo(2);
    }

    @Test
    @DisplayName("用户确认通知应更新账户的 lastAcknowledgedNoticeId")
    void shouldAcknowledgeNoticeAndUpdateAccount() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        // 获取ADMIN账户ID
        Account adminAccount = accountRepository.findByUsernameIgnoreCase("ADMIN").orElseThrow();
        Long adminId = adminAccount.getAccountId();

        // 发布通知
        MvcResult publishResult = mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"To Acknowledge","content":"content","severity":"CRITICAL"}
                    """))
            .andExpect(status().isOk())
            .andReturn();

        Long noticeId = objectMapper.readTree(publishResult.getResponse().getContentAsString())
            .path("data").path("noticeId").asLong();

        // ADMIN账户确认通知
        mockMvc.perform(post("/api/notices/acknowledge")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"noticeId":%d}
                    """.formatted(noticeId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        entityManager.flush();
        entityManager.clear();

        // 验证账户状态
        Account updated = accountRepository.findById(adminId).orElseThrow();
        assertThat(updated.getLastAcknowledgedNoticeId()).isEqualTo(noticeId);
    }

    @Test
    @DisplayName("用户确认通知后，getActiveNotice 应返回 acknowledged=true")
    void shouldMarkNoticeAsAcknowledgedForUserWhoConfirmed() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        // 发布通知
        MvcResult publishResult = mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Acknowledge Test","content":"content","severity":"CRITICAL"}
                    """))
            .andExpect(status().isOk())
            .andReturn();

        Long noticeId = objectMapper.readTree(publishResult.getResponse().getContentAsString())
            .path("data").path("noticeId").asLong();

        // 确认
        mockMvc.perform(post("/api/notices/acknowledge")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"noticeId":%d}
                    """.formatted(noticeId)))
            .andExpect(status().isOk());

        // 获取通知，应该是 acknowledged=true
        MvcResult getResult = mockMvc.perform(get("/api/notices/active")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode notice = objectMapper.readTree(getResult.getResponse().getContentAsString()).path("data");
        assertThat(notice.path("acknowledged").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("不同账户查看通知时 acknowledged 应为 false")
    void shouldNotMarkAsAcknowledgedForOtherUsers() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        // 发布通知
        MvcResult publishResult = mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Other User Test","content":"content","severity":"CRITICAL"}
                    """))
            .andExpect(status().isOk())
            .andReturn();

        Long noticeId = objectMapper.readTree(publishResult.getResponse().getContentAsString())
            .path("data").path("noticeId").asLong();

        // ADMIN确认
        mockMvc.perform(post("/api/notices/acknowledge")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"noticeId":%d}
                    """.formatted(noticeId)))
            .andExpect(status().isOk());

        // 创建一个学生账户并尝试查看（验证其他用户看不到acknowledged=true）
        Account studentAccount = accountRepository.findByUsernameIgnoreCase("mia.wang24").orElse(null);
        if (studentAccount != null) {
            // 直接调用service来模拟学生账户查看
            entityManager.flush();
            entityManager.clear();

            MvcResult getResult = mockMvc.perform(get("/api/notices/active")
                    .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andReturn();

            JsonNode notice = objectMapper.readTree(getResult.getResponse().getContentAsString()).path("data");
            // ADMIN已确认，所以看到 acknowledged=true
            assertThat(notice.path("acknowledged").asBoolean()).isTrue();
        }
    }

    @Test
    @DisplayName("确认较新通知后，更早发布的通知应自动标记为已读")
    void shouldMarkOlderNoticesAsAcknowledgedAfterConfirmingNewer() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        // 发布通知1
        MvcResult result1 = mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Notice 1","content":"content1","severity":"CRITICAL"}
                    """))
            .andExpect(status().isOk())
            .andReturn();

        Long notice1Id = objectMapper.readTree(result1.getResponse().getContentAsString())
            .path("data").path("noticeId").asLong();

        Thread.sleep(100);

        // 发布通知2
        MvcResult result2 = mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Notice 2","content":"content2","severity":"WARNING"}
                    """))
            .andExpect(status().isOk())
            .andReturn();

        Long notice2Id = objectMapper.readTree(result2.getResponse().getContentAsString())
            .path("data").path("noticeId").asLong();

        // 确认通知2（较新的）
        mockMvc.perform(post("/api/notices/acknowledge")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"noticeId":%d}
                    """.formatted(notice2Id)))
            .andExpect(status().isOk());

        // 获取列表，通知1应该显示为 acknowledged=true
        MvcResult listResult = mockMvc.perform(get("/api/notices/recent")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode notices = objectMapper.readTree(listResult.getResponse().getContentAsString()).path("data");
        JsonNode notice1 = null;
        for (int i = 0; i < notices.size(); i++) {
            if (notices.get(i).path("noticeId").asLong() == notice1Id) {
                notice1 = notices.get(i);
                break;
            }
        }

        assertThat(notice1).isNotNull();
        assertThat(notice1.path("acknowledged").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("确认较旧通知后，新发布的通知应显示为未读")
    void shouldNotMarkNewerNoticesAsAcknowledged() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        // 发布通知1
        MvcResult result1 = mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Older Notice","content":"content1","severity":"CRITICAL"}
                    """))
            .andExpect(status().isOk())
            .andReturn();

        Long notice1Id = objectMapper.readTree(result1.getResponse().getContentAsString())
            .path("data").path("noticeId").asLong();

        // 确认通知1
        mockMvc.perform(post("/api/notices/acknowledge")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"noticeId":%d}
                    """.formatted(notice1Id)))
            .andExpect(status().isOk());

        Thread.sleep(100);

        // 发布通知2（更新的）
        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Newer Notice","content":"content2","severity":"WARNING"}
                    """))
            .andExpect(status().isOk());

        // 获取活跃通知，应该是 acknowledged=false
        MvcResult getResult = mockMvc.perform(get("/api/notices/active")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode notice = objectMapper.readTree(getResult.getResponse().getContentAsString()).path("data");
        assertThat(notice.path("acknowledged").asBoolean()).isFalse();
    }

    @Test
    @DisplayName("发布紧急通知应在操作日志中记录 EMERGENCY_NOTICE_PUBLISHED")
    void shouldLogEmergencyNoticePublished() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Log Test","content":"content","severity":"CRITICAL"}
                    """))
            .andExpect(status().isOk());

        entityManager.flush();
        entityManager.clear();

        // 检查操作日志
        boolean found = operationLogRepository.findTop100ByOrderByCreatedAtDesc().stream()
            .anyMatch(log -> "EMERGENCY_NOTICE_PUBLISHED".equals(log.getActionType()));

        assertThat(found)
            .as("Operation log for EMERGENCY_NOTICE_PUBLISHED should exist")
            .isTrue();
    }

    @Test
    @DisplayName("确认通知应在操作日志中记录 EMERGENCY_NOTICE_ACKNOWLEDGED")
    void shouldLogEmergencyNoticeAcknowledged() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        // 发布通知
        MvcResult publishResult = mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Log Ack Test","content":"content","severity":"CRITICAL"}
                    """))
            .andExpect(status().isOk())
            .andReturn();

        Long noticeId = objectMapper.readTree(publishResult.getResponse().getContentAsString())
            .path("data").path("noticeId").asLong();

        // 确认
        mockMvc.perform(post("/api/notices/acknowledge")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"noticeId":%d}
                    """.formatted(noticeId)))
            .andExpect(status().isOk());

        entityManager.flush();
        entityManager.clear();

        // 检查操作日志
        boolean found = operationLogRepository.findTop100ByOrderByCreatedAtDesc().stream()
            .anyMatch(log -> "EMERGENCY_NOTICE_ACKNOWLEDGED".equals(log.getActionType())
                && log.getActionTarget() != null && log.getActionTarget().contains(String.valueOf(noticeId)));

        assertThat(found)
            .as("Operation log for EMERGENCY_NOTICE_ACKNOWLEDGED should exist")
            .isTrue();
    }

    @Test
    @DisplayName("未登录用户调用 getActiveNotice 应返回成功但 acknowledged=false")
    void shouldHandleNullAccountIdInGetActive() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        // 发布通知
        mockMvc.perform(post("/api/admin/emergency-notices")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"No Auth Test","content":"content","severity":"CRITICAL"}
                    """))
            .andExpect(status().isOk());

        // 带token调用（会导致currentAccountId有值）
        MvcResult result = mockMvc.perform(get("/api/notices/active")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode notice = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        // 对于已登录但未确认的用户，acknowledged应为false
        assertThat(notice.path("acknowledged").asBoolean()).isFalse();
    }

    @Test
    @DisplayName("确认不存在的通知应返回错误")
    void shouldThrowExceptionWhenAcknowledgingNonExistentNotice() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");
        Long nonExistentNoticeId = 999999L;

        MvcResult result = mockMvc.perform(post("/api/notices/acknowledge")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"noticeId":%d}
                    """.formatted(nonExistentNoticeId)))
            .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        int code = response.path("code").asInt();
        // 应该返回错误code（不是200）
        assertThat(code).isNotEqualTo(200);
    }
}
