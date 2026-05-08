package com.cpt202.backend.module1;

import com.cpt202.backend.dto.auth.LoginRequestDTO;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.PreferredLanguage;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.util.JwtUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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
@DisplayName("AuthSessionController Integration Tests")
class AuthSessionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    private Account testAccount;
    private String testPassword = "TestPassword123";

    @BeforeEach
    void setUp() {
        Student student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("UNASSIGNED")
            .build());

        testAccount = accountRepository.save(Account.builder()
            .username("testuser")
            .password(passwordEncoder.encode(testPassword))
            .email("test@example.com")
            .phone("1234567890")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .failedLoginAttempts(0)
            .preferredLanguage(PreferredLanguage.ENGLISH)
            .build());
    }

    @Test
    @DisplayName("POST /api/auth/login 应该返回token")
    void shouldLoginSuccessfully() throws Exception {
        LoginRequestDTO request = new LoginRequestDTO();
        request.setLoginId("testuser");
        request.setPassword(testPassword);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.message").value("Login success"))
            .andExpect(jsonPath("$.data.token").exists())
            .andExpect(jsonPath("$.data.accountId").value(testAccount.getAccountId().intValue()))
            .andExpect(jsonPath("$.data.username").value("testuser"))
            .andExpect(jsonPath("$.data.email").value("test@example.com"));
    }

    @Test
    @DisplayName("POST /api/auth/login 无效凭证应返回401")
    void shouldRejectInvalidCredentials() throws Exception {
        LoginRequestDTO request = new LoginRequestDTO();
        request.setLoginId("testuser");
        request.setPassword("WrongPassword");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(401))
            .andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    @Test
    @DisplayName("POST /api/auth/login 非活跃账号应返回403")
    void shouldRejectInactiveAccount() throws Exception {
        testAccount.setIsActive(false);
        accountRepository.save(testAccount);

        LoginRequestDTO request = new LoginRequestDTO();
        request.setLoginId("testuser");
        request.setPassword(testPassword);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(403))
            .andExpect(jsonPath("$.message").value("Account is inactive"));
    }

    @Test
    @DisplayName("GET /api/auth/me 应该返回当前用户信息")
    void shouldGetCurrentUserInfo() throws Exception {
        String token = jwtUtils.generateToken(testAccount);

        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("GET /api/auth/me 无Authorization header应返回401")
    void shouldRejectMissingAuthHeader() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("GET /api/auth/me 格式错误的token应返回401")
    void shouldRejectMalformedToken() throws Exception {
        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "InvalidToken"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /api/auth/logout 应该返回成功")
    void shouldLogoutSuccessfully() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.message").value("Logout success"));
    }
}
