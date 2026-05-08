package com.cpt202.backend.module2;

import com.cpt202.backend.dto.auth.ProfileUpdateRequestDTO;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.enums.AccountIdentity;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("AccountProfileController Integration Tests")
class AccountProfileControllerIntegrationTest {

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

    private Account studentAccount;
    private String studentToken;

    @BeforeEach
    void setUp() {
        Student student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("UNASSIGNED")
            .build());

        studentAccount = accountRepository.save(Account.builder()
            .username("student1")
            .password(passwordEncoder.encode("Password123"))
            .email("student@example.com")
            .phone("1234567890")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        studentToken = jwtUtils.generateToken(studentAccount);
    }

    @Test
    @DisplayName("POST /api/auth/profile 应该成功更新profile")
    void shouldUpdateProfileSuccessfully() throws Exception {
        ProfileUpdateRequestDTO request = new ProfileUpdateRequestDTO();
        request.setName("Updated Name");
        request.setDepartment("Engineering");

        mockMvc.perform(post("/api/auth/profile")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("POST /api/auth/profile 无Authorization应返回401")
    void shouldRejectProfileUpdateWithoutAuth() throws Exception {
        ProfileUpdateRequestDTO request = new ProfileUpdateRequestDTO();
        request.setName("Updated Name");

        mockMvc.perform(post("/api/auth/profile")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("POST /api/auth/profile 重复邮箱应返回400")
    void shouldRejectProfileUpdateWithDuplicateEmail() throws Exception {
        Student otherStudent = studentRepository.save(Student.builder()
            .name("Other Student")
            .department("UNASSIGNED")
            .build());

        Account otherAccount = accountRepository.save(Account.builder()
            .username("other")
            .password(passwordEncoder.encode("Password123"))
            .email("other@example.com")
            .identity(AccountIdentity.STUDENT)
            .student(otherStudent)
            .isActive(true)
            .build());

        ProfileUpdateRequestDTO request = new ProfileUpdateRequestDTO();
        request.setEmail(otherAccount.getEmail());

        mockMvc.perform(post("/api/auth/profile")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(400))
            .andExpect(jsonPath("$.message").value("Email already exists"));
    }
}
