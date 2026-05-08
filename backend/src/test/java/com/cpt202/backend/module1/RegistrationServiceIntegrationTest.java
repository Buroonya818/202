package com.cpt202.backend.module1;

import com.cpt202.backend.dto.auth.RegisterRequestDTO;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.module1.service.RegistrationService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import jakarta.transaction.Transactional;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@DisplayName("RegistrationService Integration Tests")
class RegistrationServiceIntegrationTest {

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @BeforeEach
    void setUp() {
    }

    private RegisterRequestDTO createValidStudentRequest() {
        RegisterRequestDTO request = new RegisterRequestDTO();
        request.setUsername("newstudent");
        request.setPassword("Password123");
        request.setConfirmPassword("Password123");
        request.setEmail("student@example.com");
        request.setPhone("1234567890");
        request.setIdentity(AccountIdentity.STUDENT);

        Map<String, String> questions = new HashMap<>();
        questions.put("What is your favorite color?", "Blue");
        questions.put("What is your pet's name?", "Fluffy");
        request.setSecurityQuestions(questions);

        return request;
    }

    @Test
    @DisplayName("应该成功注册学生账号")
    void shouldRegisterStudentSuccessfully() {
        RegisterRequestDTO request = createValidStudentRequest();

        var result = registrationService.register(request, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getMessage()).isEqualTo("Register success");
        assertThat(result.getData()).isNotNull();
        assertThat(result.getData().getUsername()).isEqualTo("newstudent");
        assertThat(result.getData().getIdentity()).isEqualTo(AccountIdentity.STUDENT);
        assertThat(result.getData().getIsActive()).isTrue();

        Account account = accountRepository.findByUsernameIgnoreCase("newstudent").orElseThrow();
        assertThat(account.getEmail()).isEqualTo("student@example.com");
        assertThat(account.getPhone()).isEqualTo("1234567890");
        assertThat(account.getStudent()).isNotNull();
    }

    @Test
    @DisplayName("应该成功注册教师账号")
    void shouldRegisterTeacherSuccessfully() {
        RegisterRequestDTO request = createValidStudentRequest();
        request.setUsername("newteacher");
        request.setIdentity(AccountIdentity.TEACHER);

        var result = registrationService.register(request, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData().getIdentity()).isEqualTo(AccountIdentity.TEACHER);

        Account account = accountRepository.findByUsernameIgnoreCase("newteacher").orElseThrow();
        assertThat(account.getTeacher()).isNotNull();
    }

    @Test
    @DisplayName("不应允许注册ADMIN身份")
    void shouldRejectAdminRegistration() {
        RegisterRequestDTO request = createValidStudentRequest();
        request.setIdentity(AccountIdentity.ADMIN);

        var result = registrationService.register(request, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("ADMIN registration is not allowed");
    }

    @Test
    @DisplayName("不应允许使用'ADMIN'作为用户名")
    void shouldRejectReservedUsername() {
        RegisterRequestDTO request = createValidStudentRequest();
        request.setUsername("ADMIN");

        var result = registrationService.register(request, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("This username is reserved for system administrators");
    }

    @Test
    @DisplayName("密码不匹配应返回400错误")
    void shouldRejectMismatchedPasswords() {
        RegisterRequestDTO request = createValidStudentRequest();
        request.setPassword("Password123");
        request.setConfirmPassword("DifferentPassword");

        var result = registrationService.register(request, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Passwords do not match");
    }

    @Test
    @DisplayName("重复用户名应返回400错误")
    void shouldRejectDuplicateUsername() {
        RegisterRequestDTO request1 = createValidStudentRequest();
        registrationService.register(request1, null);

        RegisterRequestDTO request2 = createValidStudentRequest();
        request2.setEmail("another@example.com");
        request2.setPhone("9876543210");

        var result = registrationService.register(request2, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Username already exists");
    }

    @Test
    @DisplayName("重复邮箱应返回400错误")
    void shouldRejectDuplicateEmail() {
        RegisterRequestDTO request1 = createValidStudentRequest();
        registrationService.register(request1, null);

        RegisterRequestDTO request2 = createValidStudentRequest();
        request2.setUsername("anotherstudent");
        request2.setPhone("9876543210");

        var result = registrationService.register(request2, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Email already exists");
    }

    @Test
    @DisplayName("重复手机号应返回400错误")
    void shouldRejectDuplicatePhone() {
        RegisterRequestDTO request1 = createValidStudentRequest();
        registrationService.register(request1, null);

        RegisterRequestDTO request2 = createValidStudentRequest();
        request2.setUsername("anotherstudent");
        request2.setEmail("another@example.com");

        var result = registrationService.register(request2, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Phone already exists");
    }

    @Test
    @DisplayName("可选字段为空应该被接受")
    void shouldRegisterWithoutOptionalFields() {
        RegisterRequestDTO request = createValidStudentRequest();
        request.setEmail(null);
        request.setPhone(null);

        var result = registrationService.register(request, null);

        assertThat(result.getCode()).isEqualTo(200);
        Account account = accountRepository.findByUsernameIgnoreCase("newstudent").orElseThrow();
        assertThat(account.getEmail()).isNull();
        assertThat(account.getPhone()).isNull();
    }
}
