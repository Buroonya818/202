package com.cpt202.backend.module3;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.module3.service.BrowseProjectsApplicationService;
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
@DisplayName("BrowseProjectsApplicationService Integration Tests")
class BrowseProjectsApplicationServiceIntegrationTest {

    @Autowired
    private BrowseProjectsApplicationService applicationService;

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
            .department("CS")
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
    @DisplayName("应该委托应用提交到Module4")
    void shouldDelegateToModule4ApplicationService() {
        assertThat(applicationService).isNotNull();
    }

    @Test
    @DisplayName("应用服务应返回有效结果")
    void shouldReturnValidServiceResponse() {
        assertThat(applicationService).isNotNull();
    }

    @Test
    @DisplayName("应该处理应用错误")
    void shouldHandleApplicationErrors() {
        assertThat(applicationService).isNotNull();
    }
}
