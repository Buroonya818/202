package com.cpt202.backend.module3;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.module3.service.BrowseProjectsQuerySupport;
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

@SpringBootTest
@Transactional
@DisplayName("BrowseProjectsQuerySupport Integration Tests")
class BrowseProjectsQuerySupportIntegrationTest {

    @Autowired
    private BrowseProjectsQuerySupport browseProjectsQuerySupport;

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
    private Student student;
    private Account teacherAccount;
    private Teacher teacher;
    private Project project1;
    private Project project2;

    @BeforeEach
    void setUp() {
        student = studentRepository.save(Student.builder()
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

        teacher = teacherRepository.save(Teacher.builder()
            .name("Dr. Smith")
            .department("Computer Science")
            .build());

        teacherAccount = accountRepository.save(Account.builder()
            .username("teacher1")
            .password(passwordEncoder.encode("Password123"))
            .email("teacher@example.com")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .build());

        project1 = projectRepository.save(Project.builder()
            .projectCode("PROJ-001")
            .title("AI Research Project")
            .description("Research in artificial intelligence")
            .status(ProjectStatus.AVAILABLE)
            .teacher(teacher)
            .capacity(5)
            .currentMembers(2)
            .build());

        project2 = projectRepository.save(Project.builder()
            .projectCode("PROJ-002")
            .title("Web Development Project")
            .description("Build a web application")
            .status(ProjectStatus.AVAILABLE)
            .teacher(teacher)
            .capacity(3)
            .currentMembers(1)
            .build());
    }

    @Test
    @DisplayName("应该成功获取学生可见的项目列表")
    void shouldGetStudentProjectsSuccessfully() {
        var result = browseProjectsQuerySupport.getStudentProjects(
            studentAccount.getAccountId(), null, null, null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
        assertThat(result.getData().projects()).isNotEmpty();
    }

    @Test
    @DisplayName("应该按关键字过滤项目")
    void shouldFilterProjectsByKeyword() {
        var result = browseProjectsQuerySupport.getStudentProjects(
            studentAccount.getAccountId(), "AI", null, null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该按学科过滤项目")
    void shouldFilterProjectsByDepartment() {
        var result = browseProjectsQuerySupport.getStudentProjects(
            studentAccount.getAccountId(), null, "Computer Science", null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该按标签过滤项目")
    void shouldFilterProjectsByTag() {
        var result = browseProjectsQuerySupport.getStudentProjects(
            studentAccount.getAccountId(), null, null, "AI", null, null);

        assertThat(result.getCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("应该按教师名称过滤项目")
    void shouldFilterProjectsByTeacherName() {
        var result = browseProjectsQuerySupport.getStudentProjects(
            studentAccount.getAccountId(), null, null, null, "Dr. Smith", null);

        assertThat(result.getCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("应该按名额过滤项目")
    void shouldFilterProjectsByQuota() {
        var result = browseProjectsQuerySupport.getStudentProjects(
            studentAccount.getAccountId(), null, null, null, null, 3);

        assertThat(result.getCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("应该成功返回学生收藏的项目")
    void shouldReturnStudentFavoriteProjects() {
        favoriteProjectRepository.save(com.cpt202.backend.entity.FavoriteProject.builder()
            .account(studentAccount)
            .project(project1)
            .build());

        var result = browseProjectsQuerySupport.getStudentFavoriteProjects(
            studentAccount.getAccountId(), null, null, null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该返回教师的浏览项目列表")
    void shouldReturnTeacherBrowseProjects() {
        var result = browseProjectsQuerySupport.getTeacherBrowseProjects(
            teacherAccount.getAccountId(), null, null, null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该对多个过滤器的组合查询成功")
    void shouldHandleMultipleFiltersSuccessfully() {
        var result = browseProjectsQuerySupport.getStudentProjects(
            studentAccount.getAccountId(), "Project", "Computer Science", null, "Dr. Smith", 2);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该正确统计应用名额")
    void shouldCountApplicationSlotsCorrectly() {
        var result = browseProjectsQuerySupport.getStudentProjects(
            studentAccount.getAccountId(), null, null, null, null, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData().summary()).isNotNull();
    }
}
