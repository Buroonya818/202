package com.cpt202.backend.module1;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.module1.service.PasswordRecoveryService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.StudentRepository;
import jakarta.transaction.Transactional;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@DisplayName("PasswordRecoveryService Integration Tests")
class PasswordRecoveryServiceIntegrationTest {

    @Autowired
    private PasswordRecoveryService passwordRecoveryService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private Account testAccount;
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

        validSecurityQuestions = new HashMap<>();
        validSecurityQuestions.put("Favorite color?", "Blue");
        validSecurityQuestions.put("Pet's name?", "Fluffy");
    }

    @Test
    @DisplayName("应该成功编码安全问题")
    void shouldEncodeSecurityQuestionsSuccessfully() {
        Map<String, String> encoded = passwordRecoveryService
            .encodeRequiredSecurityQuestions(validSecurityQuestions);

        assertThat(encoded).hasSize(2);
        assertThat(encoded.keySet()).containsExactlyInAnyOrder("Favorite color?", "Pet's name?");
        assertThat(encoded.get("Favorite color?")).isNotEqualTo("Blue");
        assertThat(passwordEncoder.matches("Blue", encoded.get("Favorite color?"))).isTrue();
    }

    @Test
    @DisplayName("不足2个安全问题应抛出异常")
    void shouldRejectInsufficientSecurityQuestions() {
        Map<String, String> questions = new HashMap<>();
        questions.put("Question 1?", "Answer 1");

        assertThatThrownBy(() -> passwordRecoveryService.encodeRequiredSecurityQuestions(questions))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Exactly 2 security questions are required");
    }

    @Test
    @DisplayName("空白安全问题应抛出异常")
    void shouldRejectBlankSecurityQuestions() {
        Map<String, String> questions = new HashMap<>();
        questions.put("  ", "Answer");
        questions.put("Question 2?", "Answer 2");

        assertThatThrownBy(() -> passwordRecoveryService.encodeRequiredSecurityQuestions(questions))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("cannot be blank");
    }

    @Test
    @DisplayName("应该成功设置安全问题")
    void shouldSetSecurityQuestionsSuccessfully() {
        var result = passwordRecoveryService.setSecurityQuestions(
            testAccount.getAccountId(),
            validSecurityQuestions
        );

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getMessage()).isEqualTo("Security questions updated");

        Account updated = accountRepository.findById(testAccount.getAccountId()).orElseThrow();
        assertThat(updated.getSecurityQuestions()).hasSize(2);
    }

    @Test
    @DisplayName("不存在的账号应返回404")
    void shouldReturnNotFoundForNonexistentAccount() {
        var result = passwordRecoveryService.setSecurityQuestions(99999L, validSecurityQuestions);

        assertThat(result.getCode()).isEqualTo(404);
        assertThat(result.getMessage()).isEqualTo("Account not found");
    }

    @Test
    @DisplayName("应该获取重置密码的安全问题")
    void shouldGetResetSecurityQuestionsSuccessfully() {
        testAccount.setSecurityQuestions(
            passwordRecoveryService.encodeRequiredSecurityQuestions(validSecurityQuestions)
        );
        accountRepository.save(testAccount);

        var result = passwordRecoveryService.getResetSecurityQuestions("testuser");

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).hasSize(2);
        assertThat(result.getData()).containsExactlyInAnyOrder("Favorite color?", "Pet's name?");
    }

    @Test
    @DisplayName("未配置安全问题的账号应返回400")
    void shouldRejectResetWhenQuestionsNotConfigured() {
        var result = passwordRecoveryService.getResetSecurityQuestions("testuser");

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Security questions have not been configured");
    }

    @Test
    @DisplayName("应该成功重置密码")
    void shouldResetPasswordSuccessfully() {
        testAccount.setSecurityQuestions(
            passwordRecoveryService.encodeRequiredSecurityQuestions(validSecurityQuestions)
        );
        accountRepository.save(testAccount);

        Map<String, String> answers = new HashMap<>();
        answers.put("Favorite color?", "Blue");
        answers.put("Pet's name?", "Fluffy");

        var result = passwordRecoveryService.resetPassword("testuser", answers, "NewPassword123");

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getMessage()).isEqualTo("Password reset success");

        Account updated = accountRepository.findById(testAccount.getAccountId()).orElseThrow();
        assertThat(passwordEncoder.matches("NewPassword123", updated.getPassword())).isTrue();
        assertThat(updated.getFailedLoginAttempts()).isEqualTo(0);
    }

    @Test
    @DisplayName("错误答案应返回400")
    void shouldRejectIncorrectSecurityAnswers() {
        testAccount.setSecurityQuestions(
            passwordRecoveryService.encodeRequiredSecurityQuestions(validSecurityQuestions)
        );
        accountRepository.save(testAccount);

        Map<String, String> wrongAnswers = new HashMap<>();
        wrongAnswers.put("Favorite color?", "Red");
        wrongAnswers.put("Pet's name?", "Fluffy");

        var result = passwordRecoveryService.resetPassword("testuser", wrongAnswers, "NewPassword123");

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Security question verification failed");
    }

    @Test
    @DisplayName("不存在的账号无法重置密码")
    void shouldRejectPasswordResetForNonexistentAccount() {
        var result = passwordRecoveryService.resetPassword("nonexistent", validSecurityQuestions, "NewPassword123");

        assertThat(result.getCode()).isEqualTo(404);
        assertThat(result.getMessage()).isEqualTo("Account not found");
    }
}
