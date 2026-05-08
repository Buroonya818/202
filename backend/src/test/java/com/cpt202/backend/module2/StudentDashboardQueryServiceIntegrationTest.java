package com.cpt202.backend.module2;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.module2.service.StudentDashboardQueryService;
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
@DisplayName("StudentDashboardQueryService Integration Tests")
class StudentDashboardQueryServiceIntegrationTest {

    @Autowired
    private StudentDashboardQueryService studentDashboardQueryService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private Account studentAccount;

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
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());
    }

    @Test
    @DisplayName("应该成功获取学生仪表板")
    void shouldGetStudentDashboard() {
        var result = studentDashboardQueryService.getStudentDashboard(
            studentAccount.getAccountId(), null, null, null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该成功获取学生概览")
    void shouldGetStudentOverview() {
        var result = studentDashboardQueryService.getStudentOverview(
            studentAccount.getAccountId());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该成功获取学生委托审评")
    void shouldGetStudentDelegatedReviews() {
        var result = studentDashboardQueryService.getStudentDelegatedReviews(
            studentAccount.getAccountId());

        assertThat(result.getCode()).isEqualTo(200);
    }
}
