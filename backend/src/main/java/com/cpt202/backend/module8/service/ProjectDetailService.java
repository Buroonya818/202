package com.cpt202.backend.module8.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.AnswerProjectQuestionRequest;
import com.cpt202.backend.dto.flow.ProjectDetailResponse;
import com.cpt202.backend.dto.flow.ProjectQuestionResponse;
import com.cpt202.backend.dto.flow.SubmitProjectQuestionRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectClosure;
import com.cpt202.backend.entity.ProjectQuestion;
import com.cpt202.backend.entity.ProjectShowcaseProfile;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.PosterPublicationState;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectClosureRepository;
import com.cpt202.backend.repository.ProjectQuestionRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.ProjectShowcaseProfileRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectDetailService {

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ProjectClosureRepository projectClosureRepository;
    private final ProjectQuestionRepository projectQuestionRepository;
    private final ProjectShowcaseProfileRepository projectShowcaseProfileRepository;

    public ProjectDetailService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ProjectClosureRepository projectClosureRepository,
        ProjectQuestionRepository projectQuestionRepository,
        ProjectShowcaseProfileRepository projectShowcaseProfileRepository
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.projectClosureRepository = projectClosureRepository;
        this.projectQuestionRepository = projectQuestionRepository;
        this.projectShowcaseProfileRepository = projectShowcaseProfileRepository;
    }

    @Transactional(readOnly = true)
    public Result<ProjectDetailResponse> getProjectDetail(String projectCode) {
        Project project = projectRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalArgumentException("Project not found: " + projectCode));

        boolean contactVisible = canStudentSeeTeacherContact(project.getTeacher(), false);
        Account teacherAccount = contactVisible ? findTeacherAccount(project.getTeacher()) : null;
        ProjectClosure closure = findProjectClosure(projectCode).orElse(null);
        boolean outcomePublished = closure != null
            && isPosterPublished(closure)
            && !isBlank(closure.getPosterUrl());
        ProjectShowcaseProfile profile = projectShowcaseProfileRepository.findById(projectCode).orElse(null);
        String profilePosterUrl = profile == null ? null : profile.getPosterUrl();
        boolean outcomeExplicitlyPrivate = isOutcomeExplicitlyPrivate(closure);
        String outcomePosterUrl = outcomePublished ? closure.getPosterUrl() : (outcomeExplicitlyPrivate ? null : profilePosterUrl);
        String outcomeSummary = outcomePublished ? closure.getProjectSummary() : null;

        ProjectDetailResponse response = ProjectDetailResponse.builder()
            .projectCode(project.getProjectCode())
            .title(project.getTitle())
            .description(project.getDescription())
            .capacity(project.getCapacity())
            .currentMembers(project.getCurrentMembers())
            .raPositions(project.getRaPositions())
            .requiredSkills(project.getRequiredSkills())
            .tags(project.getTags())
            .posterUrl(outcomePosterUrl)
            .outcomePosterUrl(outcomePosterUrl)
            .outcomeSummary(outcomeSummary)
            .outcomePublished(outcomePublished || (!outcomeExplicitlyPrivate && !isBlank(profilePosterUrl)))
            .teacher(
                ProjectDetailResponse.TeacherDetail.builder()
                    .teacherId(project.getTeacher().getTeacherId())
                    .name(project.getTeacher().getName())
                    .department(project.getTeacher().getDepartment())
                    .email(contactVisible ? contactEmail(teacherAccount) : "Hidden until formal acceptance")
                    .profileSummary(project.getTeacher().getProfileSummary())
                    .avatarUrl(project.getTeacher().getAvatarUrl())
                    .build()
            )
            .build();

        return Result.success("Project detail fetched", response);
    }

    @Transactional(readOnly = true)
    public Result<List<ProjectQuestionResponse>> getProjectQuestions(String projectCode) {
        List<ProjectQuestionResponse> responses = projectQuestionRepository.findVisibleByProjectCodeOrderByCreatedAtDesc(projectCode).stream()
            .map(q -> ProjectQuestionResponse.builder()
                .id(q.getQuestionId())
                .question(q.getQuestion())
                .answer(q.getAnswer())
                .studentName(q.getStudentName())
                .teacherName(q.getTeacherName())
                .createdAt(q.getCreatedAt())
                .answeredAt(q.getAnsweredAt())
                .build())
            .toList();
        return Result.success("Project questions fetched", responses);
    }

    @Transactional
    public Result<Void> submitProjectQuestion(
        Long accountId,
        String projectCode,
        SubmitProjectQuestionRequest request
    ) {
        Student student = getStudentByAccount(accountId);
        if (!projectRepository.existsById(projectCode)) {
            return Result.failure(404, "Project not found");
        }

        ProjectQuestion question = ProjectQuestion.builder()
            .projectCode(projectCode)
            .studentAccountId(accountId)
            .studentName(student.getName())
            .question(request.question())
            .build();

        projectQuestionRepository.save(question);
        return Result.success("Question submitted successfully", null);
    }

    @Transactional
    public Result<Void> answerProjectQuestion(
        Long accountId,
        String projectCode,
        Long questionId,
        AnswerProjectQuestionRequest request
    ) {
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = projectRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));

        if (!Objects.equals(project.getTeacher().getTeacherId(), teacher.getTeacherId())) {
            return Result.failure(403, "You can only answer questions for your own projects");
        }

        ProjectQuestion question = projectQuestionRepository.findById(questionId)
            .filter(item -> Objects.equals(item.getProjectCode(), projectCode))
            .orElseThrow(() -> new IllegalArgumentException("Question not found"));

        String answer = normalizeNullableText(request.answer());
        if (answer == null) {
            return Result.failure(400, "Answer cannot be blank");
        }

        question.setAnswer(answer);
        question.setTeacherName(teacher.getName());
        question.setAnsweredAt(LocalDateTime.now());
        projectQuestionRepository.save(question);
        return Result.success("Answer submitted successfully", null);
    }

    private Optional<ProjectClosure> findProjectClosure(String projectCode) {
        if (isBlank(projectCode)) {
            return Optional.empty();
        }
        return projectClosureRepository.findById(projectCode);
    }

    private boolean canStudentSeeTeacherContact(Teacher teacher, boolean joined) {
        Object visible = teacher.getPrivacySettings() == null ? null : teacher.getPrivacySettings().get("showContactsBeforeAcceptance");
        if (visible instanceof Boolean boolValue) {
            return boolValue || joined;
        }
        return joined;
    }

    private Account findTeacherAccount(Teacher teacher) {
        if (teacher == null || teacher.getTeacherId() == null) {
            return null;
        }
        return accountRepository.findByTeacherTeacherId(teacher.getTeacherId()).orElse(null);
    }

    private String contactEmail(Account teacherAccount) {
        return teacherAccount == null ? null : teacherAccount.getEmail();
    }

    private String normalizeNullableText(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private boolean isOutcomeExplicitlyPrivate(ProjectClosure closure) {
        return posterPublicationState(closure) == PosterPublicationState.PRIVATE;
    }

    private PosterPublicationState posterPublicationState(ProjectClosure closure) {
        if (closure == null || closure.getPosterPublicationState() == null) {
            return PosterPublicationState.UNDECIDED;
        }
        return closure.getPosterPublicationState();
    }

    private boolean isPosterPublished(ProjectClosure closure) {
        return posterPublicationState(closure) == PosterPublicationState.PUBLISHED;
    }

    private Account getAccount(Long accountId) {
        return accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }

    private Student getStudentByAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getStudent() == null) {
            throw new IllegalArgumentException("Student account required");
        }
        return account.getStudent();
    }

    private Teacher getTeacherByAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getTeacher() == null) {
            throw new IllegalArgumentException("Teacher account required");
        }
        return account.getTeacher();
    }
}
