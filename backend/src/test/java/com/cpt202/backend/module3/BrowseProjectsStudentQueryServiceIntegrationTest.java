package com.cpt202.backend.module3;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.module3.service.BrowseProjectsStudentQueryService;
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
@DisplayName("BrowseProjectsStudentQueryService Integration Tests")
class BrowseProjectsStudentQueryServiceIntegrationTest {

    @Autowired
    private BrowseProjectsStudentQueryService studentQueryService;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private Account studentAccount;

    @BeforeEach
    void setUp() {
        Student student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("Computer Science")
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
    @DisplayName("应该成功获取学生的所有项目")
    void shouldGetAllStudentProjects() {
        var result = studentQueryService.getProjects(
            studentAccount.getAccountId(), null, null, null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该按过滤条件获取学生项目")
    void shouldGetStudentProjects_WithFilters() {
        var result = studentQueryService.getProjects(
            studentAccount.getAccountId(), "AI", "Computer Science", null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该成功获取学生收藏的项目")
    void shouldGetStudentFavorites() {
        var result = studentQueryService.getFavorites(
            studentAccount.getAccountId(), null, null, null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该按过滤条件获取学生收藏项目")
    void shouldGetStudentFavorites_WithFilters() {
        var result = studentQueryService.getFavorites(
            studentAccount.getAccountId(), "Project", "Computer Science", null, null, 3);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该用多个过滤条件查询")
    void shouldQueryWithAllFilters() {
        var result = studentQueryService.getProjects(
            studentAccount.getAccountId(), "AI", "Computer Science", "python", "Dr", 5);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("多个过滤器组合查询应成功")
    void shouldHandleMultipleFilters() {
        var result = studentQueryService.getProjects(
            studentAccount.getAccountId(), "Research", "CS", "Python", "Dr.", 5);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }
}
