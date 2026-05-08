package com.cpt202.backend.module2;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentDashboardResponse;
import com.cpt202.backend.dto.flow.StudentOverviewResponse;
import com.cpt202.backend.dto.flow.TeacherDashboardResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.module2.service.DashboardQueryService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.StudentRepository;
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
@DisplayName("DashboardQueryService Integration Tests")
class DashboardQueryServiceIntegrationTest {

    @Autowired
    private DashboardQueryService dashboardQueryService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private Account studentAccount;
    private Account teacherAccount;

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
    @DisplayName("应该成功获取学生仪表板")
    void shouldGetStudentDashboard() {
        Result<StudentDashboardResponse> result = dashboardQueryService.getStudentDashboard(
            studentAccount.getAccountId(), null, null, null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该成功获取学生概览")
    void shouldGetStudentOverview() {
        Result<StudentOverviewResponse> result = dashboardQueryService.getStudentOverview(
            studentAccount.getAccountId());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该成功获取教师仪表板")
    void shouldGetTeacherDashboard() {
        Result<TeacherDashboardResponse> result = dashboardQueryService.getTeacherDashboard(
            teacherAccount.getAccountId(), null, null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该成功获取学生消息")
    void shouldGetStudentMessages() {
        var result = dashboardQueryService.getStudentMessages(studentAccount.getAccountId());

        assertThat(result.getCode()).isEqualTo(200);
    }
}
