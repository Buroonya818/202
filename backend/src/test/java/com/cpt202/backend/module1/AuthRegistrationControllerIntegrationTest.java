package com.cpt202.backend.module1;

import com.cpt202.backend.dto.auth.RegisterRequestDTO;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("AuthRegistrationController Integration Tests")
class AuthRegistrationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @BeforeEach
    void setUp() {
    }

    private RegisterRequestDTO createValidRequest(String username) {
        RegisterRequestDTO request = new RegisterRequestDTO();
        request.setUsername(username);
        request.setPassword("Password123");
        request.setConfirmPassword("Password123");
        request.setEmail(username + "@example.com");
        request.setPhone("1234567890");
        request.setPasswordHintKeyword("MyFavoriteColor");
        request.setIdentity(AccountIdentity.STUDENT);

        Map<String, String> questions = new HashMap<>();
        questions.put("What is your favorite color?", "Blue");
        questions.put("What is your pet's name?", "Fluffy");
        request.setSecurityQuestions(questions);

        return request;
    }

    @Test
    @DisplayName("POST /api/auth/register 应该成功注册学生")
    void shouldRegisterStudentSuccessfully() throws Exception {
        RegisterRequestDTO request = createValidRequest("newstudent");

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.message").value("Register success"))
            .andExpect(jsonPath("$.data.username").value("newstudent"))
            .andExpect(jsonPath("$.data.identity").value("STUDENT"))
            .andExpect(jsonPath("$.data.isActive").value(true));
    }

    @Test
    @DisplayName("POST /api/auth/register 重复用户名应返回400")
    void shouldRejectDuplicateUsername() throws Exception {
        RegisterRequestDTO request1 = createValidRequest("student1");
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request1)))
            .andExpect(status().isOk());

        RegisterRequestDTO request2 = createValidRequest("student1");
        request2.setEmail("different@example.com");
        request2.setPhone("9876543210");

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request2)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(400))
            .andExpect(jsonPath("$.message").value("Username already exists"));
    }

    @Test
    @DisplayName("POST /api/auth/register 密码不匹配应返回400")
    void shouldRejectMismatchedPasswords() throws Exception {
        RegisterRequestDTO request = createValidRequest("student1");
        request.setPassword("Password123");
        request.setConfirmPassword("DifferentPassword");

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(400))
            .andExpect(jsonPath("$.message").value("Passwords do not match"));
    }

    @Test
    @DisplayName("POST /api/auth/register 不应允许ADMIN注册")
    void shouldRejectAdminRegistration() throws Exception {
        RegisterRequestDTO request = createValidRequest("adminuser");
        request.setIdentity(AccountIdentity.ADMIN);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("POST /api/auth/register 应该成功注册教师")
    void shouldRegisterTeacherSuccessfully() throws Exception {
        RegisterRequestDTO request = createValidRequest("newteacher");
        request.setIdentity(AccountIdentity.TEACHER);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.identity").value("TEACHER"));
    }
}
