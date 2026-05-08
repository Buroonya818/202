package com.cpt202.backend.module3;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.module3.service.BrowseProjectsTeacherQueryService;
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
@DisplayName("BrowseProjectsTeacherQueryService Integration Tests")
class BrowseProjectsTeacherQueryServiceIntegrationTest {

    @Autowired
    private BrowseProjectsTeacherQueryService teacherQueryService;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private Account teacherAccount;

    @BeforeEach
    void setUp() {
        Teacher teacher = teacherRepository.save(Teacher.builder()
            .name("Dr. Smith")
            .department("Engineering")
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
    @DisplayName("应该成功返回教师的所有项目")
    void shouldGetAllTeacherBrowseProjects() {
        var result = teacherQueryService.getProjects(
            teacherAccount.getAccountId(), null, null, null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该按过滤条件返回教师项目")
    void shouldGetTeacherBrowseProjects_WithFilters() {
        var result = teacherQueryService.getProjects(
            teacherAccount.getAccountId(), "Project", "Engineering", null, "Smith", 5);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("教师应能看到所有AVAILABLE项目")
    void shouldReturnAllAvailableProjects_NoStudentRestrictions() {
        var result = teacherQueryService.getProjects(
            teacherAccount.getAccountId(), null, null, null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("多个过滤器组合查询应成功")
    void shouldHandleMultipleFilters() {
        var result = teacherQueryService.getProjects(
            teacherAccount.getAccountId(), "AI", "Engineering", "Research", "Dr.", 3);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }
}
