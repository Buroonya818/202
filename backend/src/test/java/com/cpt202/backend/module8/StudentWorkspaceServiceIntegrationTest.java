package com.cpt202.backend.module8;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentWorkspaceResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.module8.service.StudentWorkspaceService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@DisplayName("StudentWorkspaceService Integration Tests")
class StudentWorkspaceServiceIntegrationTest {

    @Autowired
    private StudentWorkspaceService studentWorkspaceService;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private Account studentAccount;
    private Student student;
    private Teacher teacher;
    private Project project;

    @BeforeEach
    void setUp() {
        teacher = teacherRepository.save(Teacher.builder()
            .name("Dr. Test Teacher")
            .department("Engineering")
            .build());

        student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("CS")
            .resumeMetadata(List.of(Map.of("url", "https://example.com/resume.pdf")))
            .build());

        studentAccount = accountRepository.save(Account.builder()
            .username("student1")
            .password(passwordEncoder.encode("Password123"))
            .email("student@example.com")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        project = projectRepository.save(Project.builder()
            .projectCode("PROJ-001")
            .title("Workspace Test Project")
            .description("A test project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(1)
            .status(ProjectStatus.AVAILABLE)
            .requiredSkills(List.of("Java"))
            .tags(List.of("Backend"))
            .build());

        projectMemberRepository.save(ProjectMember.builder()
            .project(project)
            .student(student)
            .status(ProjectMemberStatus.ACTIVE)
            .joinTime(LocalDateTime.now())
            .build());
    }

    @Test
    @DisplayName("应该成功获取学生工作区")
    void shouldGetStudentWorkspaceSuccessfully() {
        Result<StudentWorkspaceResponse> result = studentWorkspaceService.getStudentWorkspace(
            studentAccount.getAccountId());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
        assertThat(result.getData().summary()).isNotNull();
        assertThat(result.getData().summary().activeProjectCount()).isGreaterThan(0);
    }

    @Test
    @DisplayName("应该显示活跃项目和待终止项目的数量")
    void shouldCountActiveAndTerminationProjects() {
        Project project2 = projectRepository.save(Project.builder()
            .projectCode("PROJ-002")
            .title("Another Project")
            .description("Another test project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(1)
            .status(ProjectStatus.AVAILABLE)
            .requiredSkills(List.of("Python"))
            .tags(List.of("Backend"))
            .build());

        projectMemberRepository.save(ProjectMember.builder()
            .project(project2)
            .student(student)
            .status(ProjectMemberStatus.PENDING_TERMINATION)
            .joinTime(LocalDateTime.now())
            .build());

        Result<StudentWorkspaceResponse> result = studentWorkspaceService.getStudentWorkspace(
            studentAccount.getAccountId());

        assertThat(result.getData().summary().pendingTerminationCount()).isGreaterThan(0);
    }

    @Test
    @DisplayName("应该返回项目卡片列表")
    void shouldReturnProjectCardsList() {
        Result<StudentWorkspaceResponse> result = studentWorkspaceService.getStudentWorkspace(
            studentAccount.getAccountId());

        assertThat(result.getData().activeProjects()).isNotEmpty();
    }

    @Test
    @DisplayName("应该包含策略快照信息")
    void shouldIncludePolicySnapshot() {
        Result<StudentWorkspaceResponse> result = studentWorkspaceService.getStudentWorkspace(
            studentAccount.getAccountId());

        assertThat(result.getData().policy()).isNotNull();
    }

    @Test
    @DisplayName("学生没有项目时应返回空列表")
    void shouldReturnEmptyListWhenNoProjects() {
        Student newStudent = studentRepository.save(Student.builder()
            .name("New Student")
            .department("CS")
            .resumeMetadata(List.of())
            .build());

        Account newAccount = accountRepository.save(Account.builder()
            .username("student2")
            .password(passwordEncoder.encode("Password123"))
            .email("student2@example.com")
            .identity(AccountIdentity.STUDENT)
            .student(newStudent)
            .isActive(true)
            .build());

        Result<StudentWorkspaceResponse> result = studentWorkspaceService.getStudentWorkspace(
            newAccount.getAccountId());

        assertThat(result.getData().activeProjects()).isEmpty();
    }
}
