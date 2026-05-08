package com.cpt202.backend.module2;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.module2.service.TeacherDashboardQueryService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.TeacherRepository;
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
@DisplayName("TeacherDashboardQueryService Integration Tests")
class TeacherDashboardQueryServiceIntegrationTest {

    @Autowired
    private TeacherDashboardQueryService teacherDashboardQueryService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private Account teacherAccount;

    @BeforeEach
    void setUp() {
        Teacher teacher = teacherRepository.save(Teacher.builder()
            .name("Test Teacher")
            .department("UNASSIGNED")
            .build());

        teacherAccount = accountRepository.save(Account.builder()
            .username("teacher1")
            .password(passwordEncoder.encode("Password123"))
            .email("teacher@example.com")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .build());
    }

    @Test
    @DisplayName("应该成功获取教师仪表板")
    void shouldGetTeacherDashboard() {
        var result = teacherDashboardQueryService.getTeacherDashboard(
            teacherAccount.getAccountId(), null, null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }
}
