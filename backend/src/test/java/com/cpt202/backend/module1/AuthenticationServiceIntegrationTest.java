package com.cpt202.backend.module1;

import com.cpt202.backend.dto.auth.LoginRequestDTO;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.module1.service.AuthenticationService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.StudentRepository;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@DisplayName("AuthenticationService Integration Tests")
class AuthenticationServiceIntegrationTest {

    @Autowired
    private AuthenticationService authenticationService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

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
            .build());
    }

    @Test
    @DisplayName("应该成功登录并返回有效token")
    void shouldLoginSuccessfully() {
        LoginRequestDTO request = new LoginRequestDTO();
        request.setLoginId("testuser");
        request.setPassword(testPassword);

        var result = authenticationService.login(request, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getMessage()).isEqualTo("Login success");
        assertThat(result.getData()).isNotNull();
        assertThat(result.getData().getToken()).isNotNull();
        assertThat(result.getData().getAccountId()).isEqualTo(testAccount.getAccountId());
        assertThat(result.getData().getUsername()).isEqualTo("testuser");
        assertThat(result.getData().getFailedAttempts()).isEqualTo(0);
    }

    @Test
    @DisplayName("无效凭证应返回401错误")
    void shouldRejectInvalidCredentials() {
        LoginRequestDTO request = new LoginRequestDTO();
        request.setLoginId("testuser");
        request.setPassword("WrongPassword");

        var result = authenticationService.login(request, null);

        assertThat(result.getCode()).isEqualTo(401);
        assertThat(result.getMessage()).isEqualTo("Invalid credentials");

        Account updated = accountRepository.findById(testAccount.getAccountId()).orElseThrow();
        assertThat(updated.getFailedLoginAttempts()).isEqualTo(1);
    }

    @Test
    @DisplayName("非活跃账号应返回403错误")
    void shouldRejectInactiveAccount() {
        testAccount.setIsActive(false);
        accountRepository.save(testAccount);

        LoginRequestDTO request = new LoginRequestDTO();
        request.setLoginId("testuser");
        request.setPassword(testPassword);

        var result = authenticationService.login(request, null);

        assertThat(result.getCode()).isEqualTo(403);
        assertThat(result.getMessage()).isEqualTo("Account is inactive");
    }

    @Test
    @DisplayName("多次失败登录应触发密码提示")
    void shouldTriggerPasswordHintAfter3FailedAttempts() {
        testAccount.setPasswordHintKeyword("MyFavoriteColor");
        accountRepository.save(testAccount);

        LoginRequestDTO request = new LoginRequestDTO();
        request.setLoginId("testuser");
        request.setPassword("WrongPassword");

        // 第1次失败
        var result1 = authenticationService.login(request, null);
        assertThat(result1.getData().getFailedAttempts()).isEqualTo(1);
        assertThat(result1.getData().getHintTriggered()).isFalse();

        // 第2次失败
        var result2 = authenticationService.login(request, null);
        assertThat(result2.getData().getFailedAttempts()).isEqualTo(2);
        assertThat(result2.getData().getHintTriggered()).isFalse();

        // 第3次失败 - 触发提示
        var result3 = authenticationService.login(request, null);
        assertThat(result3.getData().getFailedAttempts()).isEqualTo(3);
        assertThat(result3.getData().getHintTriggered()).isTrue();
        assertThat(result3.getData().getPasswordHintKeyword()).isEqualTo("MyFavoriteColor");
    }

    @Test
    @DisplayName("成功登录后应重置失败计数")
    void shouldResetFailedAttemptsOnSuccessfulLogin() {
        testAccount.setFailedLoginAttempts(2);
        accountRepository.save(testAccount);

        LoginRequestDTO request = new LoginRequestDTO();
        request.setLoginId("testuser");
        request.setPassword(testPassword);

        authenticationService.login(request, null);

        Account updated = accountRepository.findById(testAccount.getAccountId()).orElseThrow();
        assertThat(updated.getFailedLoginAttempts()).isEqualTo(0);
    }

    @Test
    @DisplayName("无效Authorization header应返回401")
    void shouldRejectMissingAuthorizationHeader() {
        var result = authenticationService.resolveAccountId(null);

        assertThat(result.getCode()).isEqualTo(401);
        assertThat(result.getMessage()).isEqualTo("Missing or invalid Authorization header");
    }

    @Test
    @DisplayName("格式错误的Authorization header应返回401")
    void shouldRejectMalformedAuthorizationHeader() {
        var result = authenticationService.resolveAccountId("InvalidToken");

        assertThat(result.getCode()).isEqualTo(401);
        assertThat(result.getMessage()).isEqualTo("Missing or invalid Authorization header");
    }

    @Test
    @DisplayName("登出应返回成功消息")
    void shouldLogoutSuccessfully() {
        var result = authenticationService.logout();

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getMessage()).isEqualTo("Logout success");
    }
}
