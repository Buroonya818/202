package com.cpt202.backend.module3;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.module3.service.BrowseProjectsFavoriteService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.FavoriteProjectRepository;
import com.cpt202.backend.repository.ProjectRepository;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@DisplayName("BrowseProjectsFavoriteService Integration Tests")
class BrowseProjectsFavoriteServiceIntegrationTest {

    @Autowired
    private BrowseProjectsFavoriteService favoriteService;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private FavoriteProjectRepository favoriteProjectRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private Account studentAccount;
    private Account teacherAccount;
    private Project project;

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

        Teacher teacher = teacherRepository.save(Teacher.builder()
            .name("Dr. Test")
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

        project = projectRepository.save(Project.builder()
            .projectCode("TEST-001")
            .title("Test Project")
            .description("A test project")
            .status(ProjectStatus.AVAILABLE)
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .build());
    }

    @Test
    @DisplayName("应该成功添加项目到收藏")
    void shouldAddProjectToFavorites() {
        var result = favoriteService.addFavorite(studentAccount.getAccountId(), project.getProjectCode());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(favoriteProjectRepository.existsByAccountAccountIdAndProjectProjectCode(
            studentAccount.getAccountId(), project.getProjectCode())).isTrue();
    }

    @Test
    @DisplayName("重复添加同一项目到收藏")
    void shouldHandleDuplicateFavorites() {
        var result1 = favoriteService.addFavorite(studentAccount.getAccountId(), project.getProjectCode());
        var result2 = favoriteService.addFavorite(studentAccount.getAccountId(), project.getProjectCode());

        assertThat(result1.getCode()).isEqualTo(200);
        assertThat(result2.getCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("应该成功删除项目收藏")
    void shouldRemoveProjectFromFavorites() {
        favoriteService.addFavorite(studentAccount.getAccountId(), project.getProjectCode());
        var result = favoriteService.removeFavorite(studentAccount.getAccountId(), project.getProjectCode());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(favoriteProjectRepository.existsByAccountAccountIdAndProjectProjectCode(
            studentAccount.getAccountId(), project.getProjectCode())).isFalse();
    }

    @Test
    @DisplayName("删除不存在的收藏也应成功")
    void shouldHandleRemoveNonexistentFavorite() {
        var result = favoriteService.removeFavorite(studentAccount.getAccountId(), "NONEXISTENT");

        assertThat(result.getCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("添加不存在的项目应抛出异常")
    void shouldThrowForNonexistentProject() {
        assertThatThrownBy(() ->
            favoriteService.addFavorite(studentAccount.getAccountId(), "NONEXISTENT-001"))
            .isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("非学生账号添加收藏应抛出异常")
    void shouldThrowForNonStudentAccount() {
        assertThatThrownBy(() ->
            favoriteService.addFavorite(teacherAccount.getAccountId(), project.getProjectCode()))
            .isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("应用所有收藏应返回410")
    void shouldReturn410ForApplyAllFavorites() {
        var result = favoriteService.applyAllFavorites(studentAccount.getAccountId());

        assertThat(result.getCode()).isEqualTo(410);
    }
}
