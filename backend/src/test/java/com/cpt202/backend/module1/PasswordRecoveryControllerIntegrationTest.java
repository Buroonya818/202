package com.cpt202.backend.module1;

import com.cpt202.backend.dto.auth.ResetPasswordRequestDTO;
import com.cpt202.backend.dto.auth.SecurityQuestionsRequestDTO;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.module1.service.PasswordRecoveryService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.util.JwtUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("PasswordRecoveryController Integration Tests")
class PasswordRecoveryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private PasswordRecoveryService passwordRecoveryService;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    private Account testAccount;
    private String testToken;
    private Map<String, String> validSecurityQuestions;

    @BeforeEach
    void setUp() {
        Student student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("UNASSIGNED")
            .build());

        testAccount = accountRepository.save(Account.builder()
            .username("testuser")
            .password(passwordEncoder.encode("OldPassword123"))
            .email("test@example.com")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        testToken = jwtUtils.generateToken(testAccount);

        validSecurityQuestions = new HashMap<>();
        validSecurityQuestions.put("Favorite color?", "Blue");
        validSecurityQuestions.put("Pet's name?", "Fluffy");
    }

    @Test
    @DisplayName("POST /api/auth/security-questions 应该成功设置安全问题")
    void shouldSetSecurityQuestionsSuccessfully() throws Exception {
        SecurityQuestionsRequestDTO request = new SecurityQuestionsRequestDTO();
        request.setSecurityQuestions(validSecurityQuestions);

        mockMvc.perform(post("/api/auth/security-questions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + testToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.message").value("Security questions updated"));
    }

    @Test
    @DisplayName("POST /api/auth/security-questions 无Authorization应返回401")
    void shouldRejectMissingAuthorizationForSecurityQuestions() throws Exception {
        SecurityQuestionsRequestDTO request = new SecurityQuestionsRequestDTO();
        request.setSecurityQuestions(validSecurityQuestions);

        mockMvc.perform(post("/api/auth/security-questions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("GET /api/auth/security-questions/{loginId} 应该返回安全问题列表")
    void shouldGetSecurityQuestionsSuccessfully() throws Exception {
        testAccount.setSecurityQuestions(
            passwordRecoveryService.encodeRequiredSecurityQuestions(validSecurityQuestions)
        );
        accountRepository.save(testAccount);

        mockMvc.perform(get("/api/auth/security-questions/testuser"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    @DisplayName("GET /api/auth/security-questions/{loginId} 未配置问题应返回400")
    void shouldReturnErrorWhenQuestionsNotConfigured() throws Exception {
        mockMvc.perform(get("/api/auth/security-questions/testuser"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("POST /api/auth/reset-password 应该成功重置密码")
    void shouldResetPasswordSuccessfully() throws Exception {
        testAccount.setSecurityQuestions(
            passwordRecoveryService.encodeRequiredSecurityQuestions(validSecurityQuestions)
        );
        accountRepository.save(testAccount);

        ResetPasswordRequestDTO request = new ResetPasswordRequestDTO();
        request.setLoginId("testuser");
        request.setNewPassword("NewPassword456");
        request.setSecurityQuestions(validSecurityQuestions);

        mockMvc.perform(post("/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.message").value("Password reset success"));
    }

    @Test
    @DisplayName("POST /api/auth/reset-password 错误答案应返回400")
    void shouldRejectIncorrectAnswers() throws Exception {
        testAccount.setSecurityQuestions(
            passwordRecoveryService.encodeRequiredSecurityQuestions(validSecurityQuestions)
        );
        accountRepository.save(testAccount);

        ResetPasswordRequestDTO request = new ResetPasswordRequestDTO();
        request.setLoginId("testuser");
        request.setNewPassword("NewPassword456");

        Map<String, String> wrongAnswers = new HashMap<>();
        wrongAnswers.put("Favorite color?", "Red");
        wrongAnswers.put("Pet's name?", "Fluffy");
        request.setSecurityQuestions(wrongAnswers);

        mockMvc.perform(post("/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(400));
    }
}
