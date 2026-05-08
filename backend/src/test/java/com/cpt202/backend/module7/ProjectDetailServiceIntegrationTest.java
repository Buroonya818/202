package com.cpt202.backend.module7;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.AnswerProjectQuestionRequest;
import com.cpt202.backend.dto.flow.ProjectDetailResponse;
import com.cpt202.backend.dto.flow.ProjectQuestionResponse;
import com.cpt202.backend.dto.flow.SubmitProjectQuestionRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectQuestion;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.module7.service.ProjectDetailService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectQuestionRepository;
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
@DisplayName("ProjectDetailService Integration Tests")
class ProjectDetailServiceIntegrationTest {

    @Autowired
    private ProjectDetailService projectDetailService;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectQuestionRepository projectQuestionRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private Account teacherAccount;
    private Account studentAccount;
    private Teacher teacher;
    private Student student;
    private Project project;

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

        studentAccount = accountRepository.save(Account.builder()
            .username("student1")
            .password(passwordEncoder.encode("Password123"))
            .email("student@example.com")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        project = projectRepository.save(Project.builder()
            .projectCode("TEST-001")
            .title("Test Project")
            .description("A test project")
            .teacher(teacher)
            .capacity(5)
            .currentMembers(0)
            .status(ProjectStatus.AVAILABLE)
            .requiredSkills(List.of("Java", "Spring"))
            .tags(List.of("Backend"))
            .build());
    }

    @Test
    @DisplayName("应该成功获取项目详情")
    void shouldGetProjectDetailSuccessfully() {
        Result<ProjectDetailResponse> result = projectDetailService.getProjectDetail(project.getProjectCode());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
        assertThat(result.getData().title()).isEqualTo("Test Project");
        assertThat(result.getData().capacity()).isEqualTo(5);
        assertThat(result.getData().currentMembers()).isZero();
    }

    @Test
    @DisplayName("应该拒绝不存在的项目")
    void shouldRejectNonexistentProject() {
        assertThrows(IllegalArgumentException.class, () ->
            projectDetailService.getProjectDetail("INVALID-PROJECT")
        );
    }

    @Test
    @DisplayName("应该返回项目的教师详情")
    void shouldReturnTeacherDetail() {
        Result<ProjectDetailResponse> result = projectDetailService.getProjectDetail(project.getProjectCode());

        assertThat(result.getData().teacher()).isNotNull();
        assertThat(result.getData().teacher().name()).isEqualTo("Dr. Test Teacher");
        assertThat(result.getData().teacher().department()).isEqualTo("Engineering");
    }

    @Test
    @DisplayName("应该返回项目的所需技能和标签")
    void shouldReturnSkillsAndTags() {
        Result<ProjectDetailResponse> result = projectDetailService.getProjectDetail(project.getProjectCode());

        assertThat(result.getData().requiredSkills()).contains("Java", "Spring");
        assertThat(result.getData().tags()).contains("Backend");
    }

    @Test
    @DisplayName("应该成功获取项目问题列表")
    void shouldGetProjectQuestionsSuccessfully() {
        projectQuestionRepository.save(ProjectQuestion.builder()
            .projectCode(project.getProjectCode())
            .studentAccountId(studentAccount.getAccountId())
            .studentName("Student One")
            .question("What is the tech stack?")
            .hidden(false)
            .build());

        Result<List<ProjectQuestionResponse>> result = projectDetailService.getProjectQuestions(project.getProjectCode());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).hasSize(1);
        assertThat(result.getData().get(0).question()).isEqualTo("What is the tech stack?");
    }

    @Test
    @DisplayName("应该成功提交项目问题")
    void shouldSubmitProjectQuestionSuccessfully() {
        SubmitProjectQuestionRequest request = new SubmitProjectQuestionRequest("How long is the project?");

        Result<Void> result = projectDetailService.submitProjectQuestion(
            studentAccount.getAccountId(),
            project.getProjectCode(),
            request
        );

        assertThat(result.getCode()).isEqualTo(200);
        List<ProjectQuestion> questions = projectQuestionRepository.findByProjectCodeOrderByCreatedAtDesc(project.getProjectCode());
        assertThat(questions).hasSize(1);
        assertThat(questions.get(0).getQuestion()).isEqualTo("How long is the project?");
    }

    @Test
    @DisplayName("应该拒绝提交问题到不存在的项目")
    void shouldRejectQuestionForNonexistentProject() {
        SubmitProjectQuestionRequest request = new SubmitProjectQuestionRequest("Test question");

        Result<Void> result = projectDetailService.submitProjectQuestion(
            studentAccount.getAccountId(),
            "INVALID-PROJECT",
            request
        );

        assertThat(result.getCode()).isNotEqualTo(200);
    }

    @Test
    @DisplayName("应该成功回答项目问题")
    void shouldAnswerProjectQuestionSuccessfully() {
        ProjectQuestion question = projectQuestionRepository.save(ProjectQuestion.builder()
            .projectCode(project.getProjectCode())
            .studentAccountId(studentAccount.getAccountId())
            .studentName("Student")
            .question("Test question?")
            .hidden(false)
            .build());

        AnswerProjectQuestionRequest request = new AnswerProjectQuestionRequest("Test answer");
        Result<Void> result = projectDetailService.answerProjectQuestion(
            teacherAccount.getAccountId(),
            project.getProjectCode(),
            question.getQuestionId(),
            request
        );

        assertThat(result.getCode()).isEqualTo(200);
        ProjectQuestion updated = projectQuestionRepository.findById(question.getQuestionId()).orElse(null);
        assertThat(updated).isNotNull();
        assertThat(updated.getAnswer()).isEqualTo("Test answer");
        assertThat(updated.getTeacherName()).isEqualTo("Dr. Test Teacher");
        assertThat(updated.getAnsweredAt()).isNotNull();
    }

    @Test
    @DisplayName("应该拒绝非项目所有者回答问题")
    void shouldRejectNonOwnerAnswering() {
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

        ProjectQuestion question = projectQuestionRepository.save(ProjectQuestion.builder()
            .projectCode(project.getProjectCode())
            .studentAccountId(studentAccount.getAccountId())
            .studentName("Student")
            .question("Test?")
            .hidden(false)
            .build());

        AnswerProjectQuestionRequest request = new AnswerProjectQuestionRequest("Answer");
        Result<Void> result = projectDetailService.answerProjectQuestion(
            otherAccount.getAccountId(),
            project.getProjectCode(),
            question.getQuestionId(),
            request
        );

        assertThat(result.getCode()).isNotEqualTo(200);
    }

    @Test
    @DisplayName("应该拒绝空白的回答")
    void shouldRejectBlankAnswer() {
        ProjectQuestion question = projectQuestionRepository.save(ProjectQuestion.builder()
            .projectCode(project.getProjectCode())
            .studentAccountId(studentAccount.getAccountId())
            .studentName("Student")
            .question("Test?")
            .hidden(false)
            .build());

        AnswerProjectQuestionRequest request = new AnswerProjectQuestionRequest("   ");
        Result<Void> result = projectDetailService.answerProjectQuestion(
            teacherAccount.getAccountId(),
            project.getProjectCode(),
            question.getQuestionId(),
            request
        );

        assertThat(result.getCode()).isNotEqualTo(200);
    }
}
