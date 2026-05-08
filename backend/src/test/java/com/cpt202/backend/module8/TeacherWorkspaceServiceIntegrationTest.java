package com.cpt202.backend.module8;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.TeacherWorkspaceResponse;
import com.cpt202.backend.dto.flow.TeacherWorkspaceProjectResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.module8.service.TeacherWorkspaceService;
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
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
@DisplayName("TeacherWorkspaceService Integration Tests")
class TeacherWorkspaceServiceIntegrationTest {

    @Autowired
    private TeacherWorkspaceService teacherWorkspaceService;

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

    private Account teacherAccount;
    private Teacher teacher;
    private Project project;
    private Student student;

    @BeforeEach
    void setUp() {
        teacher = teacherRepository.save(Teacher.builder()
            .name("Dr. Test Teacher")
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

        student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("CS")
            .resumeMetadata(List.of(Map.of("url", "https://example.com/resume.pdf")))
            .build());

        project = projectRepository.save(Project.builder()
            .projectCode("PROJ-001")
            .title("Teacher Workspace Project")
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
    @DisplayName("应该成功获取教师工作区")
    void shouldGetTeacherWorkspaceSuccessfully() {
        Result<TeacherWorkspaceResponse> result = teacherWorkspaceService.getTeacherWorkspace(
            teacherAccount.getAccountId());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
        assertThat(result.getData().summary()).isNotNull();
    }

    @Test
    @DisplayName("教师工作区应显示项目统计信息")
    void shouldDisplayProjectStatistics() {
        Result<TeacherWorkspaceResponse> result = teacherWorkspaceService.getTeacherWorkspace(
            teacherAccount.getAccountId());

        assertThat(result.getData().summary().projectCount()).isGreaterThan(0);
        assertThat(result.getData().summary().activeMemberCount()).isGreaterThan(0);
    }

    @Test
    @DisplayName("应该返回教师的项目列表")
    void shouldReturnTeacherProjects() {
        Result<TeacherWorkspaceResponse> result = teacherWorkspaceService.getTeacherWorkspace(
            teacherAccount.getAccountId());

        assertThat(result.getData().projects()).isNotEmpty();
    }

    @Test
    @DisplayName("应该统计待终止成员数量")
    void shouldCountPendingTerminationMembers() {
        Student student2 = studentRepository.save(Student.builder()
            .name("Another Student")
            .department("CS")
            .resumeMetadata(List.of())
            .build());

        projectMemberRepository.save(ProjectMember.builder()
            .project(project)
            .student(student2)
            .status(ProjectMemberStatus.PENDING_TERMINATION)
            .joinTime(LocalDateTime.now())
            .build());

        Result<TeacherWorkspaceResponse> result = teacherWorkspaceService.getTeacherWorkspace(
            teacherAccount.getAccountId());

        assertThat(result.getData().summary().pendingTerminationCount()).isGreaterThan(0);
    }

    @Test
    @DisplayName("应该成功获取单个项目的工作区详情")
    void shouldGetTeacherWorkspaceProjectSuccessfully() {
        Result<TeacherWorkspaceProjectResponse> result = teacherWorkspaceService.getTeacherWorkspaceProject(
            teacherAccount.getAccountId(), project.getProjectCode());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
    }

    @Test
    @DisplayName("应该拒绝非所有者访问项目工作区")
    void shouldRejectNonOwnerAccessToProject() {
        Teacher otherTeacher = teacherRepository.save(Teacher.builder()
            .name("Other Teacher")
            .department("Science")
            .build());

        Account otherAccount = accountRepository.save(Account.builder()
            .username("teacher2")
            .password(passwordEncoder.encode("Password123"))
            .email("teacher2@example.com")
            .identity(AccountIdentity.TEACHER)
            .teacher(otherTeacher)
            .isActive(true)
            .build());

        assertThrows(IllegalArgumentException.class, () ->
            teacherWorkspaceService.getTeacherWorkspaceProject(
                otherAccount.getAccountId(), project.getProjectCode())
        );
    }

    @Test
    @DisplayName("教师没有项目时应返回空列表")
    void shouldReturnEmptyListWhenTeacherHasNoProjects() {
        Teacher newTeacher = teacherRepository.save(Teacher.builder()
            .name("New Teacher")
            .department("Science")
            .build());

        Account newAccount = accountRepository.save(Account.builder()
            .username("teacher2")
            .password(passwordEncoder.encode("Password123"))
            .email("teacher2@example.com")
            .identity(AccountIdentity.TEACHER)
            .teacher(newTeacher)
            .isActive(true)
            .build());

        Result<TeacherWorkspaceResponse> result = teacherWorkspaceService.getTeacherWorkspace(
            newAccount.getAccountId());

        assertThat(result.getData().projects()).isEmpty();
    }
}
