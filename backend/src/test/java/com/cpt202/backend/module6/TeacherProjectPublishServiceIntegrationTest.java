package com.cpt202.backend.module6;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.PublishProjectRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectApplicationQuestion;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.module6.service.TeacherProjectPublishService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectApplicationQuestionRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@DisplayName("TeacherProjectPublishService Integration Tests")
class TeacherProjectPublishServiceIntegrationTest {

    @Autowired
    private TeacherProjectPublishService teacherProjectPublishService;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectApplicationQuestionRepository projectApplicationQuestionRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private Account teacherAccount;
    private Teacher teacher;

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
    }

    @Test
    @DisplayName("应该成功发布项目")
    void shouldPublishProjectSuccessfully() {
        PublishProjectRequest request = new PublishProjectRequest(
            "New Test Project",
            "NEW-PROJECT",
            5,
            6,
            "Engineering",
            null,
            "Project description",
            List.of("Tell us about your experience", "Why do you want to join?")
        );

        Result<Void> result = teacherProjectPublishService.publishProject(teacherAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(200);
        Project saved = projectRepository.findById("NEW-PROJECT").orElse(null);
        assertThat(saved).isNotNull();
        assertThat(saved.getTitle()).isEqualTo("New Test Project");
        assertThat(saved.getCapacity()).isEqualTo(5);
        assertThat(saved.getRaPositions()).isEqualTo(6);
        assertThat(saved.getStatus()).isEqualTo(ProjectStatus.AVAILABLE);
        assertThat(saved.getTeacher()).isEqualTo(teacher);
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("应该拒绝重复的项目代码")
    void shouldRejectDuplicateProjectCode() {
        projectRepository.save(Project.builder()
            .projectCode("EXIST-001")
            .title("Existing Project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .build());

        PublishProjectRequest request = new PublishProjectRequest(
            "Another Project",
            "EXIST-001",
            5,
            null,
            "Engineering",
            null,
            "Description",
            List.of()
        );

        Result<Void> result = teacherProjectPublishService.publishProject(teacherAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("Project code already exists");
    }

    @Test
    @DisplayName("应该使用offerLimit（当指定时）")
    void shouldUseOfferLimitWhenSpecified() {
        PublishProjectRequest request = new PublishProjectRequest(
            "Limited Project",
            "LIMIT-01",
            5,
            8,
            "Engineering",
            null,
            "Description",
            List.of()
        );

        Result<Void> result = teacherProjectPublishService.publishProject(teacherAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(200);
        Project saved = projectRepository.findById("LIMIT-01").orElse(null);
        assertThat(saved).isNotNull();
        assertThat(saved.getRaPositions()).isEqualTo(8);
    }

    @Test
    @DisplayName("应该使用capacity作为默认offerLimit")
    void shouldUseCapacityAsDefaultOfferLimit() {
        PublishProjectRequest request = new PublishProjectRequest(
            "Default Project",
            "DEFLT-001",
            5,
            null,
            "Engineering",
            null,
            "Description",
            List.of()
        );

        Result<Void> result = teacherProjectPublishService.publishProject(teacherAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(200);
        Project saved = projectRepository.findById("DEFLT-001").orElse(null);
        assertThat(saved).isNotNull();
        assertThat(saved.getRaPositions()).isEqualTo(5);
    }

    @Test
    @DisplayName("应该保存应用题目")
    void shouldSaveApplicationQuestions() {
        List<String> questions = List.of(
            "Tell us about your experience",
            "Why do you want to join?",
            "What are your strengths?"
        );
        PublishProjectRequest request = new PublishProjectRequest(
            "Question Project",
            "QUEST-01",
            5,
            null,
            "Engineering",
            null,
            "Description",
            questions
        );

        Result<Void> result = teacherProjectPublishService.publishProject(teacherAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(200);
        List<ProjectApplicationQuestion> saved = projectApplicationQuestionRepository.findByProjectProjectCodeOrderBySortOrderAsc("QUEST-01");
        assertThat(saved).hasSize(3);
        assertThat(saved.get(0).getQuestionText()).isEqualTo("Tell us about your experience");
        assertThat(saved.get(1).getQuestionText()).isEqualTo("Why do you want to join?");
        assertThat(saved.get(2).getQuestionText()).isEqualTo("What are your strengths?");
    }

    @Test
    @DisplayName("应该截断超过500字符的题目")
    void shouldTruncateQuestionsOver500Chars() {
        String longQuestion = "a".repeat(600);
        PublishProjectRequest request = new PublishProjectRequest(
            "Long Question Project",
            "LONG-QST",
            5,
            null,
            "Engineering",
            null,
            "Description",
            List.of(longQuestion)
        );

        Result<Void> result = teacherProjectPublishService.publishProject(teacherAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(200);
        ProjectApplicationQuestion saved = projectApplicationQuestionRepository.findByProjectProjectCodeOrderBySortOrderAsc("LONG-QST").get(0);
        assertThat(saved.getQuestionText()).hasSize(500);
    }

    @Test
    @DisplayName("应该设置题目的排序顺序")
    void shouldSetQuestionSortOrder() {
        PublishProjectRequest request = new PublishProjectRequest(
            "Sort Project",
            "SORT-01",
            5,
            null,
            "Engineering",
            null,
            "Description",
            List.of("First", "Second", "Third")
        );

        Result<Void> result = teacherProjectPublishService.publishProject(teacherAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(200);
        List<ProjectApplicationQuestion> saved = projectApplicationQuestionRepository.findByProjectProjectCodeOrderBySortOrderAsc("SORT-01");
        assertThat(saved.get(0).getSortOrder()).isZero();
        assertThat(saved.get(1).getSortOrder()).isEqualTo(1);
        assertThat(saved.get(2).getSortOrder()).isEqualTo(2);
    }

    @Test
    @DisplayName("应该忽略null和空白的题目")
    void shouldIgnoreNullAndBlankQuestions() {
        List<String> questions = new ArrayList<>();
        questions.add("Valid question");
        questions.add(null);
        questions.add("  ");
        questions.add("Another valid");

        PublishProjectRequest request = new PublishProjectRequest(
            "Blank Project",
            "BLANK-01",
            5,
            null,
            "Engineering",
            null,
            "Description",
            questions
        );

        Result<Void> result = teacherProjectPublishService.publishProject(teacherAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(200);
        List<ProjectApplicationQuestion> saved = projectApplicationQuestionRepository.findByProjectProjectCodeOrderBySortOrderAsc("BLANK-01");
        assertThat(saved).hasSize(2);
        assertThat(saved.get(0).getQuestionText()).isEqualTo("Valid question");
        assertThat(saved.get(1).getQuestionText()).isEqualTo("Another valid");
    }

    @Test
    @DisplayName("应该设置department作为tags")
    void shouldSetDepartmentAsTags() {
        PublishProjectRequest request = new PublishProjectRequest(
            "Tag Project",
            "TAG-0001",
            5,
            null,
            "Computer Science",
            null,
            "Description",
            List.of()
        );

        Result<Void> result = teacherProjectPublishService.publishProject(teacherAccount.getAccountId(), request);

        assertThat(result.getCode()).isEqualTo(200);
        Project saved = projectRepository.findById("TAG-0001").orElse(null);
        assertThat(saved).isNotNull();
        assertThat(saved.getTags()).contains("Computer Science");
    }

    @Test
    @DisplayName("应该拒绝非教师账户发布项目")
    void shouldRejectNonTeacherAccount() {
        Student student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("CS")
            .resumeMetadata(List.of())
            .build());

        Account studentAccount = accountRepository.save(Account.builder()
            .username("student1")
            .password(passwordEncoder.encode("Password123"))
            .email("student@example.com")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        PublishProjectRequest request = new PublishProjectRequest(
            "Student Project",
            "STUD-001",
            5,
            null,
            "Engineering",
            null,
            "Description",
            List.of()
        );

        assertThrows(IllegalArgumentException.class, () ->
            teacherProjectPublishService.publishProject(studentAccount.getAccountId(), request)
        );
    }
}
